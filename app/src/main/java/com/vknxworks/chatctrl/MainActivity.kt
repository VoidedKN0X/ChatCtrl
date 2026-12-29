package com.vknxworks.chatctrl

import com.vknxworks.chatctrl.ui.PulseStatusBarHost
import com.vknxworks.chatctrl.ui.LocalCtrlColors
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import com.vknxworks.chatctrl.ui.WindowPrivacy
import android.view.WindowManager
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import com.vknxworks.chatctrl.ui.lock.AppLock
import com.vknxworks.chatctrl.ui.lock.AppLockOverlay
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.chatctrl.matrix.AppState
import com.vknxworks.chatctrl.notify.Notifier
import com.vknxworks.chatctrl.ui.CenteredLoading
import com.vknxworks.chatctrl.ui.DeepLinks
import com.vknxworks.chatctrl.ui.ChatCtrlTheme
import com.vknxworks.chatctrl.ui.MainNav
import com.vknxworks.chatctrl.ui.SharedContent
import com.vknxworks.chatctrl.ui.isForeignContentUri
import com.vknxworks.chatctrl.ui.shield
import com.vknxworks.chatctrl.ui.onboarding.OnboardingFlow
import org.matrix.rustcomponents.sdk.MatrixId
import org.matrix.rustcomponents.sdk.parseMatrixEntityFrom

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Bars show the app's background; their icons follow the device theme (light icons in dark, dark in light).
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // Recents shows a blank card until the settings are read (then "Hide in recent apps" decides).
        setRecentsScreenshotEnabled(false)
        // Out of screenshots and screen recordings from the very first frame when the app opens locked or with
        // "Hide in screenshots" on (both are read from settings that are already loaded). WindowPrivacy below
        // keeps the flag up to date after that, with the same rule.
        run {
            val g = ChatCtrlApp.graph
            val lockedNow = g.lock.unsure || (g.lock.legacyPinSet && !g.vault.enabled) || (g.vault.enabled && !AppLock.unlocked)
            if (g.lock.hideScreenshots || lockedNow) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        handledIntents = savedInstanceState?.getStringArrayList(KEY_HANDLED_INTENTS).orEmpty()
        // The intent this activity was started with is still its intent when Android creates it again (dark theme,
        // language or text size changed, or the app's process was ended in the background): what it carried (a
        // share, a matrix.to link, a sign-in redirect) is taken once, not again on every new start of the screen.
        if (savedInstanceState == null || isNewIntent(intent)) {
            markHandled(intent)
            handleIntent(intent)
        } else if (savedInstanceState.getBoolean(KEY_SHARE_PENDING) && DeepLinks.share.value == null &&
            (intent?.action == Intent.ACTION_SEND || intent?.action == Intent.ACTION_SEND_MULTIPLE)
        ) {
            // You were still choosing a chat for something shared when Android ended the app in the background:
            // what was shared lived in memory only, so it is taken from the intent once more.
            handleIntent(intent)
        }
        setContent {
            // Follows the phone's dark theme without starting the page again: what was typed or open stays.
            val dark = isSystemInDarkTheme()
            DisposableEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT) else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose { }
            }
            ChatCtrlTheme {
                PulseStatusBarHost(LocalCtrlColors.current.isDark) {
                    val graph = ChatCtrlApp.graph
                    val lock = graph.lock
                    // The old PIN lock is still set: unlock with it once, then choose the app PIN.
                    val legacyLock = lock.legacyPinSet
                    val locked = graph.vault.unfinishedReset != null || lock.unsure || (legacyLock && !graph.vault.enabled) || (graph.vault.enabled && !AppLock.unlocked)
                    // "Hide in screenshots", screens holding secrets (recovery key, password sign-in) and the lock and
                    // PIN screens keep the window out of screenshots and recordings; "Hide in recent apps" blanks the card.
                    val secure = lock.hideScreenshots || locked || AppLock.request != null || com.vknxworks.chatctrl.ui.ScreenPrivacy.forced > 0
                    // "Hide in recent apps" (off by default). With the app lock on, Recents always shows a blank
                    // card: a preview there would show your chats without the PIN.
                    WindowPrivacy(this@MainActivity, secure, hideRecents = lock.hideRecents || legacyLock || graph.vault.enabled)
                    // The lock and PIN screens and screens holding secrets: no other app's floating window over them. Lifted
                    // again when they close, so overlays keep working in the rest of the app. Only the lock and PIN screens
                    // are also hidden from apps misusing accessibility: sign-in and recovery-key screens stay readable so
                    // password managers can fill them.
                    val lockShown = locked || AppLock.request != null
                    val shielded = lockShown || com.vknxworks.chatctrl.ui.ScreenPrivacy.forced > 0
                    LaunchedEffect(shielded, lockShown) {
                        if (!isFinishing && !isDestroyed) window.shield(shielded, sensitiveData = lockShown)
                    }
                    val state by graph.state.collectAsStateWithLifecycle()
                    Box(Modifier.fillMaxSize()) {
                        Surface(Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                            // While locked the chats aren't composed at all (so nothing is readable through accessibility
                            // services); their saved state, including the navigation back stack, is kept here so
                            // unlocking returns to the same screen.
                            val savedMain = rememberSaveableStateHolder()
                            if (!locked) {
                                when (val s = state) {
                                    AppState.Loading, AppState.Locked -> CenteredLoading()
                                    is AppState.SignedOut -> OnboardingFlow(s.message, s.unreadable)
                                    is AppState.SignedIn -> savedMain.SaveableStateProvider("main:${s.session.userId}") {
                                        // Unverified devices are asked to confirm it's you before the chats appear.
                                        com.vknxworks.chatctrl.ui.onboarding.VerifyGate(s.session) { MainNav(s.session) }
                                    }
                                }
                            }
                        }
                        AppLockOverlay(legacyLock)
                        val settingsLost by graph.settingsLost.collectAsStateWithLifecycle()
                        // Never over a lock or PIN page: starting over turns "Hide in screenshots" off.
                        if (settingsLost && !lockShown) com.vknxworks.chatctrl.ui.SettingsNotice(
                            graph::goOnWithoutSettings, graph::readSettingsAgain,
                            // Also while the sign-in is still being opened: this page can be there before it.
                            waits = graph.prefs.unreadable && state !is AppState.SignedOut, startOver = graph::startSettingsOver,
                        )
                    }
                }
            }
        }
    }

    // Intents already taken, kept across process death: a task whose process Android ended in the background comes
    // back with the intent that reopened it (a notification, a share, a link) as its own, and that one must be taken;
    // one taken before must not be taken twice. Only a short fingerprint is kept, never the shared text itself.
    private var handledIntents: List<String> = emptyList()

    private fun intentKey(i: Intent): String {
        val extras = runCatching { i.extras?.let { b -> b.keySet().sorted().joinToString(",") { k -> "$k=${@Suppress("DEPRECATION") b.get(k)}" } } }.getOrNull()
        val clip = i.clipData?.let { c -> (0 until c.itemCount).joinToString(",") { n -> c.getItemAt(n)?.uri?.toString().orEmpty() } }
        return "${i.action}|" + listOf(i.dataString, i.type, extras, clip).joinToString("|").hashCode()
    }

    private fun isNewIntent(i: Intent?): Boolean = i?.action != null && i.action != Intent.ACTION_MAIN && intentKey(i) !in handledIntents

    private fun markHandled(i: Intent?) {
        if (i?.action != null && i.action != Intent.ACTION_MAIN) handledIntents = (handledIntents - intentKey(i) + intentKey(i)).takeLast(10)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(KEY_HANDLED_INTENTS, ArrayList(handledIntents))
        outState.putBoolean(KEY_SHARE_PENDING, DeepLinks.share.value != null)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        markHandled(intent)
        handleIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        // Coming back while a call is in picture-in-picture: the app never left the screen as a whole, so check
        // the time away here (it counts from when the call went to picture-in-picture).
        val graph = ChatCtrlApp.graph
        AppLock.onForeground(graph.lockEnabled, graph.lock.lockTimeout.millis)
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        // Only ChatCtrl's own notifications may open a room; from any other app the extra is ignored.
        intent.getStringExtra(Notifier.EXTRA_ROOM_ID)?.let {
            if (Notifier.isOwnLink(this, intent)) DeepLinks.openRoom.value = it
            intent.removeExtra(Notifier.EXTRA_ROOM_ID)
            intent.removeExtra(Notifier.EXTRA_LINK_SECRET)
            return
        }
        when (intent.action) {
            Intent.ACTION_VIEW -> intent.data?.let(::handleUri)
            Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                // One file or several, pictures, videos and other files mixed. Only content from other apps:
                // never file: URIs or our own providers (private-file theft).
                val (streams, leftOut) = com.vknxworks.chatctrl.ui.sharedStreams(this, intent)
                if (text != null || streams.isNotEmpty()) {
                    DeepLinks.share.value = SharedContent(text, streams.firstOrNull(), streams.drop(1), leftOut)
                }
            }
        }
    }

    private companion object {
        const val KEY_HANDLED_INTENTS = "handled_intents"
        const val KEY_SHARE_PENDING = "share_pending"
    }

    private fun handleUri(uri: Uri) {
        val scheme = getString(R.string.login_redirect_scheme)
        if (uri.scheme == scheme) {
            DeepLinks.authRedirect.tryEmit(uri.toString())
            return
        }
        val entity = runCatching { parseMatrixEntityFrom(uri.toString()) }.getOrNull() ?: return
        when (val id = entity.id) {
            is MatrixId.User -> DeepLinks.openUser.value = id.id
            is MatrixId.Room -> DeepLinks.joinTarget.value = id.id to entity.via
            is MatrixId.RoomAlias -> DeepLinks.joinTarget.value = id.alias to entity.via
            is MatrixId.EventOnRoomId -> DeepLinks.joinTarget.value = id.roomId to entity.via
            is MatrixId.EventOnRoomAlias -> DeepLinks.joinTarget.value = id.alias to entity.via
        }
    }
}
