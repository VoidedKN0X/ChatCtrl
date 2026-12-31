package com.vknxworks.chatctrl.matrix

import android.content.Context
import com.vknxworks.chatctrl.R
import com.vknxworks.chatctrl.data.KeptSignIns
import com.vknxworks.chatctrl.data.Prefs
import com.vknxworks.chatctrl.data.Earlier
import com.vknxworks.chatctrl.data.Saved
import com.vknxworks.chatctrl.data.SessionStore
import com.vknxworks.chatctrl.data.StoredSession
import com.vknxworks.chatctrl.data.lock.LockReset
import com.vknxworks.chatctrl.data.lock.LockVault
import com.vknxworks.chatctrl.ui.lock.AppLock
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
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
    /** [unreadable]: something is saved that can't be opened now; it can be tried again ([AppGraph.tryAgain]). */
    data class SignedOut(val message: String? = null, val unreadable: Boolean = false) : AppState
    data class SignedIn(val session: MatrixSession) : AppState
}

/** App-wide singletons: settings, the stored session, the sign-in flow and the live Matrix session. */
class AppGraph(val context: Context) {
    val prefs = Prefs(context)
    val drafts = com.vknxworks.chatctrl.data.Drafts(context)
    /** Recordings not known to be sent. Not in the cache, which Android may empty, and not in a phone backup: the keys stay on this phone. */
    private val voices by lazy { com.vknxworks.chatctrl.data.VoiceStore(java.io.File(context.noBackupFilesDir, "voice"), com.vknxworks.chatctrl.data.SecureBox) }

    /** The app lock's PIN, fingerprint key and the key that seals the saved sign-in while locked. */
    val vault = LockVault(context, "chatctrl")
    val lock = com.vknxworks.chatctrl.data.LockSettings(context) { vault.enabled }

    private val _settingsLost = MutableStateFlow(prefs.unreadable || lock.unreadable)
    /** Settings can't be read, neither they nor their copy. True once per start; only say it while the app is unlocked. */
    val settingsLost: StateFlow<Boolean> = _settingsLost.asStateFlow()

    /** "Not now": until the next start the careful settings count. */
    fun goOnWithoutSettings() { _settingsLost.value = false }

    /** Shows it again, from a chat that waits for the settings. */
    fun askAboutSettings() { _settingsLost.value = true }

    /** "Try again". True when all of them are there: ChatCtrl then starts again with them. */
    suspend fun readSettingsAgain(): Boolean = withContext(Dispatchers.IO) { prefs.readAgain() and lock.readAgain() }
        .also { if (it) com.vknxworks.chatctrl.AppRestart.restart(context) }

    /** "Start over", your own choice: what can't be read is put aside. Throws when that isn't possible. */
    suspend fun startSettingsOver() {
        withContext(Dispatchers.IO) { if (!(prefs.startNew() and lock.startNew())) throw java.io.IOException("the old settings can't be put aside") }
        com.vknxworks.chatctrl.AppRestart.restart(context)
    }

    /**
     * The saved sign-in is sealed with the app PIN: the lock is on and notifications are off. With
     * notifications on, the background check and push open the account while the app is locked, so
     * the sign-in then stays encrypted with the Keystore only (as without the app lock).
     */
    fun sealing(): Boolean = vault.enabled && !prefs.notifications.value

    /** What the sign-in is written by: not sealed any more while the lock is being turned off. */
    private val sealNow = com.vknxworks.chatctrl.data.lock.SealNow(::sealing)

    val store = SessionStore(context, vault) { sealNow() }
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
            val saved = readPatiently()
            // Folders that may go and no sign-in: signing out was cut off, or signing in was.
            val cutOff = saved == Saved.None && withContext(Dispatchers.IO) { runCatching { store.discarded().isNotEmpty() }.getOrDefault(false) }
            withContext(Dispatchers.IO) {
                runCatching {
                    // Folders of a sign-in that never finished or an account that was signed out. A folder whose
                    // session can't be opened, or that nothing is known about, stays.
                    removeDiscarded()
                    // Signed out: finish a sign-out wipe that was cut short (e.g. the app was closed halfway),
                    // so no drafts, decrypted attachments or notification state outlive the account.
                    if (saved == Saved.None) wipeLocalLeftovers()
                }
                // Without the lock nothing else moves what is saved to the newest Keystore keys.
                if (!lockEnabled) runCatching { store.reseal() }
            }
            if (cutOff) {
                // The server can't be told any more, but this phone needs no push messages for an account that is gone.
                runCatching { com.vknxworks.chatctrl.notify.Push.disable(context, null) }
                runCatching { com.vknxworks.chatctrl.notify.Notifier.schedule(context, false) }
                forgetCalls()
            }
            open(saved)
        }
    }

    /** What is saved; asked again a few times when the phone's secure storage can't open it. */
    private suspend fun readPatiently(): Saved = withContext(Dispatchers.IO) {
        for (wait in RETRY_WAITS_MS) {
            val saved = store.read()
            if (saved !is Saved.Unreadable) return@withContext saved
            // Longer when the storage says itself that it's busy.
            delay(if (saved.busy) wait * 3 else wait)
        }
        store.read()
    }

    /** Looks again at a saved sign-in that couldn't be opened. */
    fun tryAgain() {
        if ((_state.value as? AppState.SignedOut)?.unreadable != true) return
        _state.value = AppState.Loading
        scope.launch {
            withContext(Dispatchers.IO) { auth.reset() }
            open(readPatiently())
        }
    }

    private suspend fun open(saved: Saved) {
        when (saved) {
            Saved.None -> _state.value = AppState.SignedOut()
            // It's opened after unlocking (onUnlocked).
            Saved.Locked -> _state.value = AppState.Locked
            // Nothing is thrown away: a new sign-in goes beside it, and it is tried again at every start.
            is Saved.Unreadable -> _state.value = AppState.SignedOut(Strings.str(R.string.session_unreadable), unreadable = true)
            is Saved.Open -> if (restore(saved.session) == null) {
                _state.value = AppState.SignedOut(Strings.str(R.string.couldn_t_open_your_saved_session))
            }
        }
        refreshEarlier()
    }

    // ---------------------------------------------------------------- an earlier sign-in

    private val kept = KeptSignIns(store)

    /** Sign-ins from before the present one that are still on this phone, with their message keys. */
    val earlier: StateFlow<List<Earlier>> = kept.earlier

    /** An earlier sign-in that couldn't be read is still on this phone, encrypted. */
    val keepsUnread: StateFlow<Boolean> = kept.unread

    private suspend fun refreshEarlier() = withContext(Dispatchers.IO) { kept.look() }

    /** Back to an earlier sign-in; the present one is kept in its place. The app starts again with it. */
    suspend fun goBackTo(id: String): Boolean = withContext(NonCancellable) {
        mutex.withLock {
            // Shut down first: nothing of the present session may be saved once the other one is in its place.
            val s = session
            if (earlier.value.none { it.id == id && it.session != null }) return@withLock false
            _state.value = AppState.Loading
            s?.let { runCatching { com.vknxworks.chatctrl.notify.Push.disable(context, it) }; it.shutdown() }
            val ok = withContext(Dispatchers.IO) { runCatching { store.goBackTo(id) }.getOrDefault(false) }
            com.vknxworks.chatctrl.AppRestart.restart(context)
            ok
        }
    }

    suspend fun deleteEarlier(id: String) {
        withContext(Dispatchers.IO) {
            runCatching {
                store.deleteEarlier(id, sessionRoots().flatMap { it.list().orEmpty().toList() })
                removeDiscarded()
            }
        }
        refreshEarlier()
    }

    /** False: it is still there. */
    suspend fun deleteUnread(): Boolean = withContext(NonCancellable) {
        val gone = withContext(Dispatchers.IO) {
            runCatching { store.deleteUnread(sessionRoots().flatMap { it.list().orEmpty().toList() }) }.getOrDefault(false)
                .also { if (it) runCatching { removeDiscarded() } }
        }
        refreshEarlier()
        gone
    }

    // ---------------------------------------------------------------- app lock

    /** Read once at start, so the app never shows unlocked for a moment. */
    val lockAtStart: Boolean = vault.enabled || lock.legacyPinSet || lock.unsure

    /** The app lock is on, with the app PIN, still the old PIN waiting for a new one, or because it isn't known whether that one was set. */
    val lockEnabled: Boolean get() = vault.enabled || lock.legacyPinSet || lock.unsure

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
        withContext(Dispatchers.IO) {
            // What the secure storage doesn't open just now may open later, but not without the lock's key: then the lock stays on.
            // The server may renew the sign-in in this very moment: sealed again, it would be lost with the lock's key.
            sealNow.turnOff(
                vault,
                // Still on: sealed again at once. What can't be saved now either is sealed at the next unlock.
                sealAgain = { withContext(NonCancellable) { runCatching { store.reseal() } } },
            ) { store.unseal() }
        }
    }

    /**
     * The PIN's key is lost and the phone's owner chose a new [pin]: it takes the place of the old one in one step.
     * Nothing is deleted. A sign-in that was sealed with the lost lock can't be opened, so ChatCtrl asks to sign in.
     */
    suspend fun resetLostLock(pin: String) {
        withContext(Dispatchers.Default) { vault.setUp(pin) }
        // Locked while the PIN was being saved: the new PIN counts, and it is asked for now.
        if (vault.isOpen) onUnlocked() else AppLock.lock()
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
            // The saved sign-in first: when that fails the lock stays on, and the server isn't told anything.
            store.clearAll()
            if (!signedOut && s != null) {
                signedOut = withTimeoutOrNull(SIGN_OUT_MS) {
                    runCatching { com.vknxworks.chatctrl.notify.Push.disable(context, s) }
                    s.logout()
                } == true
                // Known from here on, also when the app is closed before the rest is done. When that can't be written, the
                // first note still stands, and a reset that is cut off only tries to sign out once more.
                if (signedOut) runCatching { vault.startReset(SIGNED_OUT) } else runCatching { s.shutdown() }
            }
            runCatching { com.vknxworks.chatctrl.notify.Push.disable(context, null) }
            UnsentVoice.signedOut()
            runCatching { voices.clear() }
            wipe(s)
            removeOrphanSessions(keep = null)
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
            if (!store.hasSaved()) {
                val s = session
                _state.value = AppState.SignedOut()
                s?.let { runCatching { it.shutdown() } }
            }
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
            if (_state.value != AppState.Locked) {
                refreshEarlier()
                return@launch
            }
            when (val saved = readPatiently()) {
                // Locked again meanwhile: the next unlock opens it.
                Saved.Locked -> Unit
                else -> open(saved)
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

    /**
     * A new sign-in, just saved: every way of signing in ends here. One from before may have been set aside for it, and
     * You and the sign-out question have to say so. That look can't fail or hold up the sign-in.
     */
    suspend fun open(stored: StoredSession): MatrixSession? = restore(stored).also { scope.launch { refreshEarlier() } }

    /** Builds a client for a stored session and starts syncing. */
    suspend fun restore(stored: StoredSession): MatrixSession? = mutex.withLock {
        if (vault.unfinishedReset != null) return null
        session?.let { if (it.userId == stored.userId) return it }
        withContext(Dispatchers.IO) {
            runCatching {
                val paths = factory.pathsFor(stored.directory, stored.databaseKey)
                val client = factory.builder(paths, StoringSessionDelegate(store, stored))
                    .homeserverUrl(stored.homeserverUrl)
                    .build()
                // Before anything of the account is there, so nothing left from an earlier start slips out.
                val hold = SendHold(prefs.unreadable)
                if (hold.on) client.enableAllSendQueues(false)
                client.restoreSession(factory.toSession(stored))
                val sync = client.syncService().withOfflineMode().withSharePos(true).finish()
                MatrixSession(client, sync, paths, hold).also {
                    runCatching { UnsentVoice.open(voices, it.userId, java.io.File(context.cacheDir, "upload")) }
                    it.start()
                }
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

    /**
     * Signs out; [withUnread]: also [keepsUnread]. The saved sign-in goes first, then this phone's copy, and then you are
     * signed out. Nobody waits for the server: it's told once, in the background, with the token that is still in memory
     * (what it renews meanwhile isn't saved any more). When that doesn't work, the sign-in page says so.
     * False when the sign-in couldn't be deleted here: still signed in then, and the server knows nothing of it.
     */
    suspend fun signOut(withUnread: Boolean = false): Boolean = withContext(NonCancellable) {
        val s = session ?: return@withContext true
        val allGone = withContext(Dispatchers.IO) { runCatching { store.signedOut(s.paths.directory, withUnread) }.getOrNull() } ?: return@withContext false
        UnsentVoice.signedOut()
        s.stopSyncing()
        val removePusher = runCatching { com.vknxworks.chatctrl.notify.Push.disableHere(context, s) }.getOrNull()
        // Its folder is still in use for telling the server, and goes right after that (or at the next start).
        wipeCopy(s, keepFolder = true)
        val said = AppState.SignedOut(if (allGone) null else Strings.str(R.string.unread_not_deleted))
        _state.value = said
        scope.launch {
            val told = withTimeoutOrNull(SIGN_OUT_MS) {
                removePusher?.invoke()
                s.logout()
            } == true
            if (!told) runCatching { s.shutdown() }
            val left = withContext(Dispatchers.IO) {
                runCatching { s.paths.deleteAll() }
                runCatching { removeDiscarded() }
                s.paths.dataDir.exists() || s.paths.cacheDir.exists()
            }
            val more = listOfNotNull(
                said.message,
                if (told) null else Strings.str(R.string.signed_out_still_listed),
                if (left) Strings.str(R.string.signed_out_copy_left) else null,
            ).joinToString("\n\n")
            // Not over what came after: another sign-in that is there by now.
            if (!told || left) _state.compareAndSet(said, AppState.SignedOut(more))
        }
        true
    }

    private suspend fun forgetSession(message: String?) {
        val s = session ?: return
        // The token is already dead, so the pusher can't be removed on the server; drop the local registration.
        runCatching { com.vknxworks.chatctrl.notify.Push.disable(context, null) }
        // Stop syncing first, so nothing writes new files into the folders that are about to be deleted.
        s.shutdown()
        UnsentVoice.sessionEnded()
        val notDeleted = if (wipe(s)) null else Strings.str(R.string.unread_not_deleted)
        _state.value = AppState.SignedOut(listOfNotNull(message, notDeleted).joinToString("\n\n").ifEmpty { null })
    }

    /**
     * Removes everything this device knew about the account: the saved session and keys, the SDK's databases
     * (messages, crypto store, search index, media cache), decrypted attachments and voice messages, the draft index,
     * notification state, and pictures held in memory. False when a damaged file with a sign-in is still there.
     */
    private suspend fun wipe(s: MatrixSession?): Boolean = withContext(Dispatchers.IO) {
        // The saved session goes first, so the account can never be reopened from a half-wiped device. Anything
        // after it that is cut short (app closed mid-wipe) is finished at the next start (see boot()).
        val gone = runCatching { store.signedOut(s?.paths?.directory) }
        wipeCopy(s)
        // Its folder is gone, so a full phone may have room for it now. Otherwise the server refuses it again at the next start.
        gone.getOrNull() ?: runCatching { store.signedOut(s?.paths?.directory) }.getOrDefault(true)
    }

    /** All of [wipe] but the saved sign-in, and with [keepFolder] but the folder the client of [s] still uses. */
    private suspend fun wipeCopy(s: MatrixSession?, keepFolder: Boolean = false) = withContext(Dispatchers.IO) {
        val inUse = s?.paths?.directory?.takeIf { keepFolder }
        if (inUse == null) runCatching { s?.paths?.deleteAll() }
        // Folders nothing is known about go as well, unless one may belong to an earlier sign-in that is kept.
        runCatching { if (store.earlier().isEmpty() && !store.mayMissSome) removeOrphanSessions(keep = inUse) else if (inUse == null) removeDiscarded() }
        refreshEarlier()
        wipeLocalLeftovers()
        runCatching { com.vknxworks.chatctrl.notify.Notifier.schedule(context, false) }
        runCatching { LinkPreviews.clear() }
        withContext(Dispatchers.Main) {
            runCatching { com.vknxworks.chatctrl.ui.room.AudioPlayer.stop() }
            runCatching { com.vknxworks.chatctrl.ui.room.forgetOpenComposers() }
            runCatching { coil3.SingletonImageLoader.get(context).memoryCache?.clear() }
        }
        forgetCalls()
    }

    /** What Element Call kept in the call WebView (its local storage). */
    private suspend fun forgetCalls() {
        withContext(Dispatchers.Main) {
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

    /** Deletes the folders that may go ([SessionStore.discarded]), never that of a session that is saved. */
    private fun removeDiscarded() {
        val go = store.discarded() - setOfNotNull(store.load()?.directory) - store.earlier().mapNotNull { it.session?.directory }.toSet()
        for (dir in go) sessionRoots().forEach { java.io.File(it, dir).deleteRecursively() }
        val gone = go.filter { dir -> sessionRoots().none { java.io.File(it, dir).exists() } }.toSet()
        if (gone.isNotEmpty()) store.discardedGone(gone)
    }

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
        val RETRY_WAITS_MS = longArrayOf(700, 1_300)
    }
}
