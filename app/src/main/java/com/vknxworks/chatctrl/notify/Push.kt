package com.vknxworks.chatctrl.notify

import android.content.Context
import com.vknxworks.chatctrl.ChatCtrlApp
import com.vknxworks.chatctrl.matrix.MatrixSession
import com.vknxworks.chatctrl.matrix.userMessage
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.matrix.rustcomponents.sdk.HttpPusherData
import org.matrix.rustcomponents.sdk.PushFormat
import org.matrix.rustcomponents.sdk.PusherIdentifiers
import org.matrix.rustcomponents.sdk.PusherKind
import com.vknxworks.chatctrl.Strings
import com.vknxworks.chatctrl.R

sealed interface PushStatus {
    data object Off : PushStatus
    data object Registering : PushStatus
    data class Active(val gateway: String) : PushStatus
    /** ntfy's server is down for now; the endpoint is kept and ntfy says when it's back. */
    data object Unavailable : PushStatus
    /** Instant push is on, but ntfy isn't installed (any more). */
    data object NoNtfy : PushStatus
    data class Failed(val message: String) : PushStatus
}

/**
 * Instant notifications through ntfy: ntfy gives us an endpoint URL on your ntfy server, we register it as a Matrix
 * pusher with the homeserver, and the homeserver sends each new event's ID to the Matrix push gateway built into
 * that same ntfy server (/_matrix/push/v1/notify), which passes it to ntfy on the phone. Nothing goes through any
 * other server. The 15-minute background check keeps running alongside, as a safety net.
 */
object Push {
    const val APP_ID = "com.vknxworks.chatctrl"
    private const val DESCRIPTION = "ChatCtrl"
    private const val GATEWAY_PATH = "/_matrix/push/v1/notify"
    /** The public gateway earlier versions fell back to. Only used to clean up a pusher that still points there. */
    private const val OLD_PUBLIC_GATEWAY = "https://matrix.gateway.unifiedpush.org/_matrix/push/v1/notify"

    private val _status = MutableStateFlow<PushStatus>(PushStatus.Off)
    val status: StateFlow<PushStatus> = _status.asStateFlow()

    private fun prefs(context: Context) = context.getSharedPreferences("push", Context.MODE_PRIVATE)

    fun isEnabled(context: Context) = prefs(context).getBoolean("enabled", false)
    fun storedEndpoint(context: Context): String? = prefs(context).getString("endpoint", null)
    private fun storedGateway(context: Context): String? = prefs(context).getString("gateway", null)

    /** The chosen push app's name, for messages. */
    private fun app(context: Context) = UnifiedPush.label(context)

    /**
     * Moves instant push to another UnifiedPush app: the registration with the old one and the homeserver's pusher
     * for it are removed first, then the new app is asked for an endpoint.
     */
    suspend fun switchApp(context: Context, session: MatrixSession?, pkg: String): Boolean {
        if (isEnabled(context) || UnifiedPush.token(context) != null) disable(context, session)
        UnifiedPush.setDistributor(context, pkg)
        return enable(context)
    }

    /** Turns instant push on. Returns false (and changes nothing) when the push app isn't installed. */
    fun enable(context: Context): Boolean {
        if (!UnifiedPush.isPushAppInstalled(context)) {
            _status.value = PushStatus.NoNtfy
            return false
        }
        prefs(context).edit().putBoolean("enabled", true).remove("distributor").apply()
        register(context)
        return true
    }

    private fun register(context: Context) {
        if (_status.value !is PushStatus.Active) _status.value = PushStatus.Registering
        if (!UnifiedPush.register(context, DESCRIPTION)) {
            _status.value = PushStatus.NoNtfy
            return
        }
        // ntfy answers within a second or two. If it doesn't, say so instead of "Setting up…" forever.
        ChatCtrlApp.graph.scope.launch {
            delay(30_000)
            if (_status.value == PushStatus.Registering) {
                _status.value = PushStatus.Failed(Strings.str(R.string.ntfy_didn_t_answer_open_ntfy_once_so, app(context)))
            }
        }
    }

    /**
     * Called at start-up once signed in, so a lost registration (ntfy reinstalled, server changed) is renewed. Also
     * takes over a registration from an earlier version: kept as it is with ntfy, removed with any other push app.
     */
    fun refresh(context: Context) {
        val previous = UnifiedPush.migrateFromLibrary(context)
        val p = prefs(context)
        if (!isEnabled(context)) return
        if (previous != null && previous != UnifiedPush.NTFY) {
            // Earlier versions let you pick another push app. Only ntfy is used now.
            if (!UnifiedPush.isPushAppInstalled(context)) {
                ChatCtrlApp.graph.scope.launch { disable(context, waitForSession()) }
                return
            }
        }
        p.edit().remove("distributor").apply()
        if (!UnifiedPush.isPushAppInstalled(context)) {
            _status.value = PushStatus.NoNtfy
        } else {
            val endpoint = storedEndpoint(context)
            val gateway = storedGateway(context)
            val sameApp = previous == null || previous == UnifiedPush.NTFY
            if (sameApp && endpoint != null && gateway != null && gateway != OLD_PUBLIC_GATEWAY) _status.value = PushStatus.Active(gateway)
            register(context)
        }
        // Make sure the homeserver still has our pusher, now and twice a day.
        PusherCheckWorker.schedule(context)
        // Anything that arrived while the app couldn't fetch it.
        if (PushQueue.pending(context).isNotEmpty()) FetchPushWorker.enqueue(context)
    }

    /** Re-checks whether ntfy is (still) installed, e.g. when the Notifications settings come back on screen. */
    fun recheck(context: Context) {
        if (!isEnabled(context)) return
        val installed = UnifiedPush.isPushAppInstalled(context)
        when {
            !installed -> _status.value = PushStatus.NoNtfy
            _status.value == PushStatus.NoNtfy -> register(context)
        }
    }

    /** Asks ntfy for an endpoint again, e.g. after it lost our registration. */
    fun reregister(context: Context) {
        if (!isEnabled(context)) return
        register(context)
    }

    suspend fun disable(context: Context, session: MatrixSession?) {
        val endpoint = prefs(context).getString("endpoint", null)
        prefs(context).edit().clear().apply()
        UnifiedPush.unregister(context)
        PusherCheckWorker.cancel(context)
        FetchPushWorker.cancel(context)
        PushQueue.clear(context)
        if (endpoint != null && session != null) {
            withContext(Dispatchers.IO) { runCatching { session.client.deletePusher(PusherIdentifiers(endpoint, APP_ID)) } }
        }
        _status.value = PushStatus.Off
    }

    /**
     * For a sign-out: push stops on this phone at once. What comes back tells the server, whose push address is forgotten
     * here by then; null when it has none.
     */
    suspend fun disableHere(context: Context, session: MatrixSession): (suspend () -> Unit)? {
        val endpoint = prefs(context).getString("endpoint", null)
        disable(context, null)
        return endpoint?.let { e -> { runCatching { session.client.deletePusher(PusherIdentifiers(e, APP_ID)) } } }
    }

    suspend fun onNewEndpoint(context: Context, endpoint: String) {
        if (!isEnabled(context)) return
        val session = waitForSession() ?: run {
            _status.value = PushStatus.Failed(Strings.str(R.string.not_signed_in))
            return
        }
        val old = storedEndpoint(context)
        val oldGateway = storedGateway(context)
        val gateway = when (val g = discoverGateway(context, endpoint)) {
            is Gateway.Found -> g.url
            is Gateway.Problem -> {
                if (old == endpoint && oldGateway != null && oldGateway != OLD_PUBLIC_GATEWAY) {
                    // Couldn't check right now (no network?), but this endpoint already works through its gateway.
                    _status.value = PushStatus.Active(oldGateway)
                    return
                }
                // Nothing may go through any other gateway: remove a pusher left over from the public one.
                if (old != null) {
                    withContext(Dispatchers.IO) { runCatching { session.client.deletePusher(PusherIdentifiers(old, APP_ID)) } }
                }
                prefs(context).edit().remove("endpoint").remove("gateway").apply()
                _status.value = PushStatus.Failed(g.message)
                return
            }
        }
        runCatching {
            if (old != null && old != endpoint) runCatching { session.client.deletePusher(PusherIdentifiers(old, APP_ID)) }
            session.client.setPusher(
                identifiers = PusherIdentifiers(pushkey = endpoint, appId = APP_ID),
                kind = PusherKind.Http(HttpPusherData(url = gateway, format = PushFormat.EVENT_ID_ONLY, defaultPayload = null)),
                appDisplayName = "ChatCtrl",
                deviceDisplayName = ChatCtrlApp.graph.factory.deviceName,
                profileTag = null,
                lang = java.util.Locale.getDefault().toLanguageTag(),
                append = false,
            )
        }.onSuccess {
            prefs(context).edit().putString("endpoint", endpoint).putString("gateway", gateway).apply()
            _status.value = PushStatus.Active(gateway)
            PusherCheckWorker.schedule(context)
        }.onFailure {
            _status.value = PushStatus.Failed(it.userMessage().ifBlank { Strings.str(R.string.the_homeserver_refused_the_pusher) })
        }
    }

    fun onRegistrationFailed(context: Context, reason: String?) {
        // The next registration has to use a new token.
        UnifiedPush.dropToken(context)
        _status.value = PushStatus.Failed(
            when (reason) {
                "NETWORK" -> Strings.str(R.string.ntfy_couldn_t_reach_its_server, app(context))
                "ACTION_REQUIRED" -> Strings.str(R.string.ntfy_needs_your_attention_open_ntfy, app(context))
                "VAPID_REQUIRED" -> Strings.str(R.string.your_ntfy_server_requires_a_vapid, app(context))
                else -> Strings.str(R.string.ntfy_couldn_t_register_chatctrl, reason?.let { " ($it)" } ?: "", app(context))
            },
        )
    }

    fun onUnregistered(context: Context) {
        UnifiedPush.dropToken(context)
        prefs(context).edit().remove("endpoint").apply()
        _status.value = PushStatus.Failed(Strings.str(R.string.ntfy_removed_chatctrl_s, app(context)))
    }

    fun onTempUnavailable() {
        _status.value = PushStatus.Unavailable
    }

    /** A push came through, so ntfy's server is reachable again. */
    fun onMessageReceived(context: Context) {
        if (_status.value == PushStatus.Unavailable) {
            _status.value = storedGateway(context)?.let { PushStatus.Active(it) } ?: PushStatus.Registering
        }
    }

    private sealed interface Gateway {
        data class Found(val url: String) : Gateway
        data class Problem(val message: String) : Gateway
    }

    /**
     * ntfy servers (and other push servers with a built-in Matrix gateway) answer on the same host as the
     * endpoint, as the UnifiedPush gateway discovery describes. Only that one is ever used.
     */
    private suspend fun discoverGateway(context: Context, endpoint: String): Gateway = withContext(Dispatchers.IO) {
        val isNtfy = UnifiedPush.distributor(context) == UnifiedPush.NTFY
        val url = runCatching { URL(endpoint) }.getOrNull()?.takeIf { it.protocol == "https" || it.protocol == "http" }
            ?: return@withContext Gateway.Problem(Strings.str(R.string.ntfy_gave_an_endpoint_that_isn_t_a, app(context)))
        val port = if (url.port != -1) ":${url.port}" else ""
        val server = "${url.protocol}://${url.host}$port"
        val candidate = "$server$GATEWAY_PATH"
        runCatching {
            val conn = (URL(candidate).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                useCaches = false
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            try {
                if (conn.responseCode == 200) {
                    val body = conn.inputStream.use { com.vknxworks.chatctrl.matrix.MatrixHttp.readCapped(it, 64 * 1024) }
                    if (JSONObject(body).optJSONObject("unifiedpush")?.optString("gateway") == "matrix") Gateway.Found(candidate) else null
                } else null
            } finally {
                conn.disconnect()
            }
        }.fold(
            onSuccess = {
                it ?: Gateway.Problem(
                    if (isNtfy) Strings.str(R.string.ntfy_no_gateway, server, GATEWAY_PATH)
                    else Strings.str(R.string.push_no_gateway, app(context), server, GATEWAY_PATH),
                )
            },
            onFailure = { Gateway.Problem(Strings.str(R.string.couldn_t_reach_your_ntfy_server_to, server, app(context))) },
        )
    }

    suspend fun waitForSession(timeoutMs: Long = 30_000): MatrixSession? {
        val graph = ChatCtrlApp.graph
        return kotlinx.coroutines.withTimeoutOrNull(timeoutMs) {
            graph.state.first { it !is com.vknxworks.chatctrl.matrix.AppState.Loading }
        }.let { (it as? com.vknxworks.chatctrl.matrix.AppState.SignedIn)?.session }
    }
}
