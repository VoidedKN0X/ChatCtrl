package com.vknxworks.chatctrl.matrix

import android.content.Context
import com.vknxworks.chatctrl.R
import com.vknxworks.chatctrl.data.Prefs
import com.vknxworks.chatctrl.data.SessionStore
import com.vknxworks.chatctrl.data.StoredSession
import com.vknxworks.chatctrl.data.lock.LockReset
import com.vknxworks.chatctrl.data.lock.LockVault
import com.vknxworks.chatctrl.ui.lock.AppLock
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.vknxworks.chatctrl.Strings

sealed interface AppState {
    data object Loading : AppState
    /** The saved session is sealed by the app lock: it opens again after unlocking. */
    data object Locked : AppState
    data class SignedOut(val message: String? = null) : AppState
    data class SignedIn(val session: MatrixSession) : AppState
}

/** App-wide singletons: settings, the stored session, the sign-in flow and the live Matrix session. */
class AppGraph(val context: Context) {
    val prefs = Prefs(context)
    val drafts = com.vknxworks.chatctrl.data.Drafts(context)

    /** The app lock's PIN, fingerprint key and the key that seals the saved sign-in while locked. */
    val vault = LockVault(context, "chatctrl")
    val lock = com.vknxworks.chatctrl.data.LockSettings(context) { vault.enabled }

    /**
     * The saved sign-in is sealed with the app PIN: the lock is on and notifications are off. With
     * notifications on, the background check and push open the account while the app is locked, so
     * the sign-in then stays encrypted with the Keystore only (as without the app lock).
     */
    fun sealing(): Boolean = vault.enabled && !prefs.notifications.value

    val store = SessionStore(context, vault, ::sealing)
    val factory = ClientFactory(context, store) { prefs.verifiedDevicesOnly.value }
    val auth = AuthService(this)
    val redirectScheme: String = context.getString(R.string.login_redirect_scheme)
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main + com.vknxworks.chatctrl.matrix.IgnoreAndContinue)

    private val _state = MutableStateFlow<AppState>(AppState.Loading)
    val state: StateFlow<AppState> = _state.asStateFlow()

    val session: MatrixSession? get() = (_state.value as? AppState.SignedIn)?.session

    private val mutex = Mutex()

    /** Opens the saved account, if any. Runs once at app start. */
    fun boot() {
        scope.launch {
            // "Forgot PIN?" was cut off: it is finished first, and the account isn't opened again.
            vault.unfinishedReset?.let {
                runReset(it)
                if (_state.value != AppState.Loading) return@launch
            }
            val stored = withContext(Dispatchers.IO) { store.load() }
            // Databases left behind by a sign-in that never finished (or an older account) are removed.
            // (Skipped when a saved session exists but couldn't be read, so a passing Keystore hiccup loses nothing.)
            withContext(Dispatchers.IO) {
                runCatching {
                    if (stored != null) removeOrphanSessions(stored.directory)
                    else if (!store.hasSaved()) {
                        // Signed out: finish a sign-out wipe that was cut short (e.g. the app was closed halfway),
                        // so no drafts, decrypted attachments or notification state outlive the account.
                        removeOrphanSessions(null)
                        wipeLocalLeftovers()
                    }
                    Unit
                }
            }
            if (stored == null && store.isSealedNow()) {
                // Sealed by the app lock: it's opened after unlocking (onUnlocked).
                _state.value = AppState.Locked
            } else if (stored == null) {
                _state.value = AppState.SignedOut()
            } else if (restore(stored) == null) {
                _state.value = AppState.SignedOut(Strings.str(R.string.couldn_t_open_your_saved_session))
            }
        }
    }

    // ---------------------------------------------------------------- app lock

    /** Read once at start, so the app never shows unlocked for a moment. */
    val lockAtStart: Boolean = vault.enabled || lock.legacyPinSet

    /** The app lock is on, either with the app PIN or still the old PIN waiting for a new one. */
    val lockEnabled: Boolean get() = vault.enabled || lock.legacyPinSet

    /** Turns the app lock on with [pin] (also the last step of updating from the old PIN lock). */
    suspend fun enableLock(pin: String) {
        // Unlocked first, so the lock screen doesn't flash up while the PIN is being saved.
        AppLock.markUnlocked()
        withContext(Dispatchers.Default) { vault.setUp(pin) }
        lock.clearLegacyPin()
        withContext(Dispatchers.IO) { runCatching { store.reseal() } }
    }

    /** Turns the app lock off (after the PIN was confirmed): the sign-in goes back to Keystore-only encryption. */
    suspend fun disableLock() {
        withContext(Dispatchers.IO) { runCatching { store.reseal(seal = false) } }
        vault.disable()
    }

    /**
     * "Forgot PIN?": the sealed sign-in can't be opened any more, so this phone's copy of the account goes.
     * If the session is running (notifications were on), it signs out on the server too; when that doesn't work,
     * the copy goes all the same and the sign-in screen says the session may still be listed there.
     * Written down first and finished at the next start when it is cut off ([LockReset]); the lock goes last.
     */
    fun resetLock() {
        scope.launch { runReset(LockReset.KEEP) }
    }

    private suspend fun runReset(from: String) {
        var signedOut = from == SIGNED_OUT
        val ok = LockReset.run(vault, from, eraseAll = { false }) {
            val s = session
            if (!signedOut && s != null) {
                signedOut = withTimeoutOrNull(SIGN_OUT_MS) {
                    runCatching { com.vknxworks.chatctrl.notify.Push.disable(context, s) }
                    s.logout()
                } == true
                // Known from here on, also when the app is closed before the rest is done.
                if (signedOut) vault.startReset(SIGNED_OUT) else runCatching { s.shutdown() }
            }
            runCatching { com.vknxworks.chatctrl.notify.Push.disable(context, null) }
            wipe(s)
            if (hasSessionFiles()) {
                // Something was still being written while it was deleted.
                removeOrphanSessions(keep = null)
                if (hasSessionFiles()) error("not everything could be deleted")
            }
            lock.clearLegacyPin()
            _state.value = AppState.SignedOut(if (signedOut) null else Strings.str(R.string.reset_still_listed))
        }
        if (ok) {
            AppLock.markUnlocked()
        } else {
            // The lock stays; an account whose sign-in is already gone isn't shown any more.
            if (!store.hasSaved()) _state.value = AppState.SignedOut()
            LockReset.tellFailed(context)
        }
    }

    /**
     * Locked: wipe the key from memory. With the sign-in sealed (notifications off), the client is shut
     * down too, so the tokens and database key aren't kept in memory; unlocking opens it again.
     */
    fun onLocked() {
        vault.close()
        // Decrypted attachments opened or shared earlier don't stay readable on disk while the app is locked.
        // (Opening a file in another app doesn't lock ChatCtrl, so the file is still there for that app.)
        scope.launch(Dispatchers.IO) { runCatching { MediaFiles.wipeDecrypted(context) } }
        if (!sealing()) return
        // A call keeps running while the app locks: the session is shut down when the call ends.
        if (com.vknxworks.chatctrl.call.CallManager.inCall) {
            com.vknxworks.chatctrl.call.CallManager.sealWhenCallEnds = true
            return
        }
        scope.launch {
            mutex.withLock {
                val s = session ?: return@withLock
                if (vault.isOpen) return@withLock // unlocked again meanwhile
                _state.value = AppState.Locked
                withContext(Dispatchers.Main) { runCatching { com.vknxworks.chatctrl.ui.room.AudioPlayer.stop() } }
                s.shutdown()
                withContext(Dispatchers.Main) { runCatching { coil3.SingletonImageLoader.get(context).memoryCache?.clear() } }
            }
        }
    }

    fun onUnlocked() {
        AppLock.markUnlocked()
        scope.launch {
            // Notifications may have been turned on or off since the sign-in was last sealed.
            withContext(Dispatchers.IO) { runCatching { store.reseal() } }
            if (_state.value != AppState.Locked) return@launch
            val stored = withContext(Dispatchers.IO) { store.load() }
            if (stored == null || restore(stored) == null) {
                _state.value = AppState.SignedOut(Strings.str(R.string.couldn_t_open_your_saved_session))
            }
        }
    }

    init {
        AppLock.onLocked = { onLocked() }
        // Turning notifications on unseals the saved sign-in (the background check needs it while locked),
        // turning them off seals it again. Only possible while unlocked.
        scope.launch {
            prefs.notifications.drop(1).distinctUntilChanged().collect {
                if (vault.isOpen) withContext(Dispatchers.IO) { runCatching { store.reseal() } }
            }
        }
    }

    /** Builds a client for a stored session and starts syncing. */
    suspend fun restore(stored: StoredSession): MatrixSession? = mutex.withLock {
        if (vault.unfinishedReset != null) return null
        session?.let { if (it.userId == stored.userId) return it }
        withContext(Dispatchers.IO) {
            runCatching {
                val paths = factory.pathsFor(stored.directory, stored.databaseKey)
                val client = factory.builder(paths, StoringSessionDelegate(store))
                    .homeserverUrl(stored.homeserverUrl)
                    .build()
                client.restoreSession(factory.toSession(stored))
                val sync = client.syncService().withOfflineMode().withSharePos(true).finish()
                MatrixSession(client, sync, paths).also { it.start() }
            }.getOrNull()
        }?.also { s ->
            s.onStuck = { scope.launch { onSessionStuck(s) } }
            _state.value = AppState.SignedIn(s)
            com.vknxworks.chatctrl.notify.Push.refresh(context)
            scope.launch {
                // The app may have come on screen while the client was being built.
                val visible = androidx.lifecycle.ProcessLifecycleOwner.get().lifecycle.currentState
                    .isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)
                if (visible && !s.inForeground) s.inForeground = true
            }
            scope.launch {
                s.authError.collect { soft ->
                    if (!soft) forgetSession(Strings.str(R.string.you_were_signed_out_this_session_was))
                }
            }
        }
    }

    /**
     * The sync couldn't be brought back by restarting it. If the homeserver answers and the app is on screen,
     * reload the app (what a force stop does), at most once every 10 minutes so a server problem can't cause a loop.
     * Otherwise the chat list's banner offers a manual Reconnect.
     */
    private suspend fun onSessionStuck(s: MatrixSession) {
        if (!s.inForeground) return
        val reachable = withContext(Dispatchers.IO) { serverAnswers(s.homeserver) }
        if (!reachable) return
        val p = context.getSharedPreferences("connection", Context.MODE_PRIVATE)
        val last = p.getLong("auto_reload_at", 0)
        if (System.currentTimeMillis() - last < 10 * 60_000) return
        p.edit().putLong("auto_reload_at", System.currentTimeMillis()).commit()
        com.vknxworks.chatctrl.AppRestart.restart(context, com.vknxworks.chatctrl.notify.OpenRoom.id)
    }

    private fun serverAnswers(homeserver: String): Boolean = runCatching {
        val conn = (java.net.URL(homeserver.trimEnd('/') + "/_matrix/client/versions").openConnection() as java.net.HttpURLConnection).apply {
            instanceFollowRedirects = false
            useCaches = false
            connectTimeout = 8_000
            readTimeout = 8_000
        }
        try { conn.responseCode in 200..299 } finally { conn.disconnect() }
    }.getOrDefault(false)

    /** Signs out on the server, then wipes this device's copy of the account. */
    suspend fun signOut() {
        val s = session ?: return
        com.vknxworks.chatctrl.notify.Push.disable(context, s)
        s.logout()
        wipe(s)
        _state.value = AppState.SignedOut()
    }

    private suspend fun forgetSession(message: String?) {
        val s = session ?: return
        // The token is already dead, so the pusher can't be removed on the server; drop the local registration.
        runCatching { com.vknxworks.chatctrl.notify.Push.disable(context, null) }
        // Stop syncing first, so nothing writes new files into the folders that are about to be deleted.
        s.shutdown()
        wipe(s)
        _state.value = AppState.SignedOut(message)
    }

    /**
     * Removes everything this device knew about the account: the saved session and keys, the SDK's databases
     * (messages, crypto store, search index, media cache), decrypted attachments and voice messages, the draft index,
     * notification state, and pictures held in memory.
     */
    private suspend fun wipe(s: MatrixSession?) = withContext(Dispatchers.IO) {
        // The saved session goes first, so the account can never be reopened from a half-wiped device. Anything
        // after it that is cut short (app closed mid-wipe) is finished at the next start (see boot()).
        store.clear()
        runCatching { s?.paths?.deleteAll() }
        runCatching { removeOrphanSessions(keep = null) }
        wipeLocalLeftovers()
        runCatching { com.vknxworks.chatctrl.notify.Notifier.schedule(context, false) }
        runCatching { LinkPreviews.clear() }
        withContext(Dispatchers.Main) {
            runCatching { com.vknxworks.chatctrl.ui.room.AudioPlayer.stop() }
            runCatching { coil3.SingletonImageLoader.get(context).memoryCache?.clear() }
            // What Element Call kept in the call WebView (its local storage) goes too.
            runCatching { android.webkit.WebStorage.getInstance().deleteAllData() }
            runCatching { android.webkit.CookieManager.getInstance().removeAllCookies(null) }
        }
        com.vknxworks.chatctrl.call.CallSupport.forget()
    }

    /** Account data kept outside the SDK's folders: drafts, decrypted/outgoing files and notification state. */
    private fun wipeLocalLeftovers() {
        runCatching { drafts.clearAll() }
        runCatching { MediaFiles.wipeAll(context) }
        runCatching { com.vknxworks.chatctrl.notify.Notifier.forgetAll(context) }
        runCatching { com.vknxworks.chatctrl.notify.PushNotifications.clearAll(context) }
        runCatching { com.vknxworks.chatctrl.notify.PushQueue.clear(context) }
        // Cached map tiles show which places were looked at on a location map.
        runCatching { java.io.File(context.cacheDir, "osmdroid").deleteRecursively() }
    }

    private fun sessionRoots() = listOf(java.io.File(context.filesDir, "sessions"), java.io.File(context.cacheDir, "sessions"))

    private fun hasSessionFiles(): Boolean = store.hasSaved() || sessionRoots().any { !it.listFiles().isNullOrEmpty() }

    /** Deletes every account folder under files/sessions and cache/sessions except [keep]. */
    private fun removeOrphanSessions(keep: String?) {
        sessionRoots().forEach { root ->
            root.listFiles()?.forEach { dir -> if (dir.name != keep) dir.deleteRecursively() }
        }
    }

    private companion object {
        /** In the reset's note: the server was told, only this phone's copy is left. */
        const val SIGNED_OUT = "signed out at the server"
        const val SIGN_OUT_MS = 15_000L
    }
}
