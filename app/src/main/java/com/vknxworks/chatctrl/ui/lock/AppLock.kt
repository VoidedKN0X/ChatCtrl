package com.vknxworks.chatctrl.ui.lock

import com.vknxworks.chatctrl.ui.pulseBackground
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.widget.Toast
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.vknxworks.chatctrl.ui.CtrlColors
import com.vknxworks.chatctrl.ui.CtrlType
import com.vknxworks.chatctrl.ui.components.CtrlDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.vknxworks.chatctrl.R
import com.vknxworks.chatctrl.ui.CenteredLoading
import com.vknxworks.chatctrl.container
import com.vknxworks.chatctrl.data.lock.LockVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.crypto.Cipher
import kotlin.math.roundToInt

/**
 * App lock state: whether the app is unlocked, and when it locks again. The secrets live in [LockVault].
 * Locking wipes the vault key from memory, so the saved sign-in can't be read until the next unlock.
 * The shared Ctrl series lock (same behaviour as MemoCtrl, ProxCtrl and TrueCtrl).
 */
object AppLock {
    var unlocked by mutableStateOf(false)
        private set

    /** Opened with the fingerprint because the PIN's key is lost: a PIN has to be chosen before the app shows anything. */
    var renewing by mutableStateOf(false)

    /** The PIN's key is lost and the phone's owner is choosing a new PIN; until it's saved nothing changes. */
    var resetting by mutableStateOf(false)

    /** Goes up every time the app locks, so the lock screen offers the fingerprint once per lock. */
    var lockCount by mutableIntStateOf(0)
        private set

    /** A PIN screen shown on top of the app: turning the lock on or off, or changing the PIN. */
    var request by mutableStateOf<PinRequest?>(null)

    /** Set by the app: wipes the vault key and closes the connection. */
    var onLocked: () -> Unit = {}

    /**
     * Goes up every time you come back to the app after really leaving it (not for the fingerprint prompt
     * itself), so the lock screen offers the fingerprint again on every return, not just once per lock.
     */
    var returns by mutableIntStateOf(0)
        private set

    /** The fingerprint prompt that is open right now, if any. */
    private var promptSignal: CancellationSignal? = null
    private var promptStartedAt = 0L
    private var promptGeneration = 0

    /**
     * A fingerprint prompt is open. Some phones drop a prompt without ever answering (for example one asked
     * for while the app was still coming back on screen); such a prompt stops counting after a minute, and
     * asking again always replaces it, so it can never block fingerprint unlock until the app is closed.
     */
    private val authenticating: Boolean
        get() = promptSignal != null && SystemClock.elapsedRealtime() - promptStartedAt < PROMPT_STALE_MS

    private const val PROMPT_STALE_MS = 60_000L

    private var backgroundAt = 0L
    private var expectReturnAt = 0L

    /**
     * The app itself is opening another app (file picker, share sheet, browser, Android settings). That
     * trip doesn't count as leaving, so you don't have to unlock again when you come back.
     */
    fun expectReturn() {
        expectReturnAt = SystemClock.elapsedRealtime()
    }

    /** The current trip away was started by the app itself (picker, share sheet, browser …). */
    private var exemptTrip = false

    fun onBackground(enabled: Boolean, timeoutMillis: Long) {
        if (authenticating) return
        // Left without choosing a PIN: closed again, and it can be done the same way next time.
        if (renewing || resetting) lock()
        // Already away (a call went to picture-in-picture before the app left the screen): the time away
        // counts from then.
        if (backgroundAt > 0L) return
        backgroundAt = SystemClock.elapsedRealtime()
        // Only right after the app opened something itself; leaving later still counts.
        exemptTrip = expectReturnAt > 0 && backgroundAt - expectReturnAt < 5_000
        expectReturnAt = 0L
        // "As soon as you leave" locks right away, so the key is gone while the app is in the background.
        if (enabled && unlocked && timeoutMillis == 0L && !exemptTrip) lock()
    }

    fun onForeground(enabled: Boolean, timeoutMillis: Long) {
        val since = backgroundAt
        val exempt = exemptTrip
        backgroundAt = 0L
        expectReturnAt = 0L
        exemptTrip = false
        if (since > 0) returns++
        if (!enabled || !unlocked || since <= 0 || timeoutMillis < 0) return
        // A trip the app started still locks if you stay away long: after 5 minutes, or the chosen time if longer.
        val limit = if (exempt) maxOf(timeoutMillis, EXEMPT_TRIP_MAX) else timeoutMillis
        if (SystemClock.elapsedRealtime() - since >= limit) lock()
    }

    private const val EXEMPT_TRIP_MAX = 5 * 60_000L

    fun lock() {
        unlocked = false
        renewing = false
        resetting = false
        lockCount++
        request = null
        onLocked()
    }

    fun markUnlocked() {
        backgroundAt = 0L
        renewing = false
        resetting = false
        unlocked = true
    }

    /** Only class 3 ("strong") biometrics: camera-only face unlock can be fooled by a photo. */
    fun biometricAvailable(context: Context): Boolean = runCatching {
        context.getSystemService(BiometricManager::class.java)
            ?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    }.getOrDefault(false)

    /** The phone has a screen lock (PIN, pattern or password) that can confirm it's the owner. */
    fun screenLockSet(context: Context): Boolean = runCatching {
        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
    }.getOrDefault(true)

    /**
     * The phone's own screen lock (or a strong fingerprint). Used when it isn't known whether the old PIN lock was on
     * ([UnsureLockScreen]), and for "Forgot PIN?", so that resetting the
     * app lock isn't open to anyone who picks up the unlocked phone. [onResult] gets null when confirmed, or an
     * error message; cancelling calls [onCancel] instead.
     */
    fun screenLockAuthenticate(
        activity: Activity,
        onCancel: () -> Unit,
        title: Int = R.string.lock_reset_prompt_title,
        onResult: (String?) -> Unit,
    ) {
        // Replaces a prompt that is still marked as open; its late answer (if any) is ignored below.
        promptSignal?.let { runCatching { it.cancel() } }
        val generation = ++promptGeneration
        val signal = CancellationSignal()
        promptSignal = signal
        promptStartedAt = SystemClock.elapsedRealtime()
        fun finish(): Boolean {
            if (generation != promptGeneration || promptSignal !== signal) return false
            promptSignal = null
            return true
        }
        try {
            val prompt = BiometricPrompt.Builder(activity)
                .setTitle(activity.getString(title))
                .setSubtitle(activity.getString(R.string.lock_reset_prompt_subtitle))
                .setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                )
                .build()
            prompt.authenticate(signal, activity.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    if (finish()) onResult(null)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (!finish()) return
                    val cancelled = errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                    if (cancelled) onCancel() else onResult(errString.toString())
                }
            })
        } catch (e: Exception) {
            if (finish()) onResult(activity.getString(R.string.lock_reset_prompt_failed))
        }
    }

    /**
     * "Forgot PIN?" confirmed in the dialog. With a screen lock on the phone, [reset] runs only after the
     * phone's own screen lock (or a strong fingerprint) confirms it's the owner; [onError] gets the reason
     * when that fails. Without a screen lock there's nothing to confirm with, so it resets as before.
     */
    fun confirmReset(context: Context, activity: Activity?, onError: (String) -> Unit, reset: () -> Unit) {
        when (resetGate(screenLockSet(context), activity != null && !activity.isFinishing && !activity.isDestroyed)) {
            ResetGate.RESET_NOW -> reset()
            ResetGate.ASK_SCREEN_LOCK -> screenLockAuthenticate(activity!!, onCancel = {}) { error ->
                if (error == null) reset() else onError(error)
            }
            ResetGate.WAIT -> Unit
        }
    }

    /**
     * Shows the fingerprint prompt for [cipher], a Keystore key that only works after a strong match.
     * [onSuccess] gets the unlocked cipher; [onError] gets a message, or null when cancelled.
     */
    fun biometricPrompt(
        activity: Activity,
        title: String,
        subtitle: String,
        cipher: Cipher,
        onError: (String?) -> Unit = {},
        onSuccess: (Cipher) -> Unit,
    ) {
        // Replaces a prompt that is still marked as open; its late answer (if any) is ignored below.
        promptSignal?.let { runCatching { it.cancel() } }
        val generation = ++promptGeneration
        val signal = CancellationSignal()
        promptSignal = signal
        promptStartedAt = SystemClock.elapsedRealtime()
        // True once, and only for the newest prompt.
        fun finish(): Boolean {
            if (generation != promptGeneration || promptSignal !== signal) return false
            promptSignal = null
            return true
        }
        // No prompt for an activity that is closing: the system would refuse it (or crash showing it).
        if (activity.isFinishing || activity.isDestroyed) {
            if (finish()) onError(null)
            return
        }
        try {
            val prompt = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setNegativeButton(activity.getString(R.string.lock_use_pin), activity.mainExecutor) { _, _ ->
                    if (finish()) onError(null)
                }
                .build()
            prompt.authenticate(
                BiometricPrompt.CryptoObject(cipher),
                signal,
                activity.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        if (!finish()) return
                        val c = result.cryptoObject?.cipher
                        if (c != null) onSuccess(c) else onError(activity.getString(R.string.lock_fingerprint_failed))
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (!finish()) return
                        val cancelled = errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                            errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                        onError(if (cancelled) null else errString.toString())
                    }
                },
            )
        } catch (e: Exception) {
            if (finish()) onError(e.message ?: activity.getString(R.string.lock_fingerprint_failed))
        }
    }
}

/**
 * Waits until the app is really back on screen: resumed, with its window focused. A fingerprint prompt asked
 * for earlier (while the app is still coming back from the background) is dropped by the system, on some
 * phones without any answer, which used to leave fingerprint unlock not working until the app was closed.
 */
suspend fun awaitOnScreen(lifecycle: Lifecycle, windowInfo: WindowInfo) {
    lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
    snapshotFlow { windowInfo.isWindowFocused }.first { it }
}

/** What a PIN screen on top of the app is for. */
enum class PinRequest { ENABLE, CHANGE, DISABLE, FINGERPRINT }

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Whether the app is covered by a lock or PIN screen right now. */
fun lockCovering(lockSetting: Boolean, vault: LockVault): Boolean =
    vault.unfinishedReset != null || (lockSetting && !vault.enabled) || (vault.enabled && !AppLock.unlocked) || AppLock.request != null

/**
 * The lock and PIN screens shown on top of the app. The app underneath stays where it was, so
 * nothing you were typing is lost, but it can't be seen or touched.
 */
@Composable
fun AppLockOverlay(lockSetting: Boolean) {
    val context = LocalContext.current
    val texts = LocalResources.current
    val activity = context.findActivity()
    // Leaving the app (Back on the first screen, swiped from Recents) can lock it while the activity is already
    // finishing; the lock screen (and its fingerprint prompt or dialogs) then has no window to open in. The app is
    // locked either way and the next start opens on the lock screen.
    val host = context.findActivity()
    if (host != null && (host.isFinishing || host.isDestroyed)) return
    val c = context.container
    val vault = c.vault
    // "Forgot PIN?" is erasing, or was cut off and goes on first: nothing to see until it's done.
    if (vault.unfinishedReset != null) {
        CenteredLoading()
        return
    }
    when {
        c.lock.unsure -> UnsureLockScreen()
        // Updated from the old app lock (the phone's screen lock): confirm once, then choose a PIN.
        lockSetting && !vault.enabled -> {
            if (!AppLock.unlocked) LegacyPinScreen()
            else PinSetupScreen(
                vault = vault,
                title = stringResource(R.string.lock_choose_pin),
                intro = stringResource(R.string.lock_migrate_intro),
                verifyCurrent = false,
                cancellable = false,
                onDone = { pin -> c.enableLock(pin) },
                onCancel = {},
            )
        }
        vault.enabled && !AppLock.unlocked && AppLock.renewing -> PinSetupScreen(
            vault = vault,
            title = stringResource(R.string.lock_renew_title),
            intro = stringResource(R.string.lock_renew_intro, LockVault.PIN_MIN),
            verifyCurrent = false,
            cancellable = false,
            onDone = { pin ->
                check(withContext(Dispatchers.Default) { vault.changePin(pin) }) { "locked" }
                // Locked while the PIN was being saved: the new PIN counts, and it is asked for now.
                if (vault.isOpen) c.onUnlocked() else AppLock.lock()
            },
            onCancel = {},
        )
        vault.enabled && !AppLock.unlocked && AppLock.resetting -> PinSetupScreen(
            vault = vault,
            title = stringResource(R.string.lock_choose_pin),
            intro = stringResource(R.string.lock_change_intro, LockVault.PIN_MIN),
            verifyCurrent = false,
            cancellable = true,
            onDone = { pin -> c.resetLostLock(pin) },
            onCancel = { AppLock.resetting = false },
        )
        vault.enabled && !AppLock.unlocked -> PinLockScreen()
        else -> when (AppLock.request) {
            PinRequest.ENABLE -> PinSetupScreen(
                vault = vault,
                title = stringResource(R.string.lock_choose_pin),
                intro = stringResource(R.string.lock_enable_intro, LockVault.PIN_MIN),
                verifyCurrent = false,
                cancellable = true,
                onDone = { pin -> c.enableLock(pin); AppLock.request = null },
                onCancel = { AppLock.request = null },
            )
            PinRequest.CHANGE -> PinSetupScreen(
                vault = vault,
                title = stringResource(R.string.lock_change_pin),
                intro = stringResource(R.string.lock_change_intro, LockVault.PIN_MIN),
                verifyCurrent = true,
                cancellable = true,
                onDone = { pin ->
                    // Locked meanwhile: the old PIN stays, and saying nothing would look as if the new one counts.
                    check(withContext(Dispatchers.Default) { vault.changePin(pin) }) { "locked" }
                    AppLock.request = null
                },
                onCancel = { AppLock.request = null },
            )
            PinRequest.DISABLE -> PinSetupScreen(
                vault = vault,
                title = stringResource(R.string.lock_turn_off),
                intro = stringResource(R.string.lock_turn_off_intro),
                verifyCurrent = true,
                verifyOnly = true,
                cancellable = true,
                onDone = { withContext(Dispatchers.Default) { c.disableLock() }; AppLock.request = null },
                onCancel = { AppLock.request = null },
            )
            // With the PIN first: an app left open must not let somebody else's finger in for good.
            PinRequest.FINGERPRINT -> PinSetupScreen(
                vault = vault,
                title = stringResource(R.string.lock_fingerprint_enable_title),
                intro = "",
                verifyCurrent = true,
                verifyOnly = true,
                cancellable = true,
                checkPin = vault::allowFingerprint,
                failed = R.string.lock_fingerprint_setup_failed,
                onDone = {
                    // A fresh key each time, bound to the fingerprints the phone knows now.
                    val cipher = checkNotNull(withContext(Dispatchers.Default) { vault.biometricEnrolCipher() })
                    AppLock.biometricPrompt(
                        checkNotNull(activity), texts.getString(R.string.lock_fingerprint_enable_title), texts.getString(R.string.lock_fingerprint_enable_subtitle), cipher,
                        onError = { if (it != null) Toast.makeText(context, it, Toast.LENGTH_LONG).show() },
                    ) { unlocked ->
                        if (!vault.finishBiometricEnrol(unlocked)) Toast.makeText(context, R.string.lock_fingerprint_setup_failed, Toast.LENGTH_SHORT).show()
                    }
                    AppLock.request = null
                },
                onCancel = { AppLock.request = null },
            )
            null -> Unit
        }
    }
}

/** Swallows every touch, so nothing underneath a lock screen can be used. */
@Composable
private fun Modifier.blockTouches(): Modifier =
    clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }

/**
 * Updated from ChatCtrl's own older PIN lock: unlock once more with the old PIN (or the fingerprint
 * it used), then choose the new app PIN. The old PIN's hash is deleted as soon as the new one is set.
 */
@Composable
private fun LegacyPinScreen() {
    val context = LocalContext.current
    val texts = LocalResources.current
    val c = context.container
    val legacy = c.lock
    val activity = context.findActivity()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val shake = remember { Animatable(0f) }
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    var lockout by remember { mutableLongStateOf(legacy.lockoutRemaining()) }
    // "Forgot PIN?": 0 = not asked, 1 = what goes, 2 = for good?
    var forgetting by remember { mutableIntStateOf(0) }
    val bioAvailable = remember { legacy.legacyBiometric && AppLock.biometricAvailable(context) }

    LaunchedEffect(lockout > 0) {
        while (lockout > 0) {
            delay(500)
            lockout = legacy.lockoutRemaining()
        }
    }

    fun askFingerprint() {
        val a = activity ?: return
        val cipher = LegacyBiometric.cipher() ?: return
        AppLock.biometricPrompt(
            a,
            texts.getString(R.string.lock_prompt_title),
            texts.getString(R.string.lock_legacy_prompt_subtitle),
            cipher,
            onError = { message = it },
        ) { unlocked ->
            if (LegacyBiometric.verify(unlocked)) {
                legacy.failedAttempts = 0
                AppLock.markUnlocked()
            } else {
                message = texts.getString(R.string.lock_fingerprint_failed)
            }
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val windowInfo = LocalWindowInfo.current
    LaunchedEffect(AppLock.returns) {
        if (!bioAvailable) return@LaunchedEffect
        awaitOnScreen(lifecycle, windowInfo)
        askFingerprint()
    }

    fun submit() {
        if (checking || lockout > 0 || pin.length < LEGACY_PIN_MIN) return
        val entered = pin
        checking = true
        scope.launch {
            val ok = withContext(Dispatchers.Default) { legacy.checkLegacyPin(entered) }
            checking = false
            pin = ""
            if (ok) {
                legacy.failedAttempts = 0
                AppLock.markUnlocked()
            } else {
                val fails = legacy.failedAttempts + 1
                legacy.failedAttempts = fails
                if (fails >= 5) legacy.startLockout((30_000L shl ((fails - 5) / 5).coerceAtMost(5)).coerceAtMost(900_000L))
                lockout = legacy.lockoutRemaining()
                message = texts.getString(R.string.lock_wrong_pin)
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                for (x in listOf(18f, -14f, 10f, -6f, 0f)) shake.animateTo(x, tween(45))
            }
        }
    }

    BackHandler { activity?.moveTaskToBack(true) }
    PinPadScreen(
        title = stringResource(R.string.lock_title),
        message = when {
            lockout > 0 -> stringResource(R.string.lock_too_many, ((lockout + 999) / 1000).toInt())
            message != null -> message!!
            else -> stringResource(R.string.lock_legacy_pin_body)
        },
        isError = lockout > 0 || message != null,
        pin = pin,
        shake = shake.value,
        checking = checking,
        enabled = lockout == 0L && !checking,
        onDigit = { d ->
            if (pin.length < LEGACY_PIN_MAX) {
                message = null
                pin += d
                if (pin.length == legacy.legacyPinLength) submit()
            }
        },
        onBackspace = { pin = pin.dropLast(1) },
        onConfirm = ::submit,
        showConfirm = pin.length >= LEGACY_PIN_MIN && pin.length != legacy.legacyPinLength,
        confirmLabel = stringResource(R.string.lock_ok),
        onBiometric = if (bioAvailable) ({ askFingerprint() }) else null,
        bottom = {
            TextButton(onClick = { forgetting = 1 }) { Text(stringResource(R.string.lock_forgot), color = CtrlColors.Muted) }
        },
    )
    if (forgetting > 0) {
        CtrlDialog(
            onDismissRequest = { forgetting = 0 },
            shielded = true,
            lockDialog = true,
            title = { Text(stringResource(if (forgetting == 1) R.string.lock_forgot_title else R.string.lock_erase_sure_title)) },
            text = { Text(stringResource(if (forgetting == 1) R.string.lock_forgot_body else R.string.lock_erase_sure_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (forgetting == 1) {
                            forgetting = 2
                            return@TextButton
                        }
                        forgetting = 0
                        AppLock.confirmReset(context, activity, onError = { message = it }) { c.resetLock() }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(if (forgetting == 1) R.string.lock_erase_continue else R.string.lock_forgot_confirm)) }
            },
            dismissButton = { TextButton(onClick = { forgetting = 0 }) { Text(stringResource(R.string.lock_cancel)) } },
        )
    }
}

/** The settings can't be read, so it isn't known whether the old PIN lock was on: the phone's screen lock opens ChatCtrl. */
@Composable
private fun UnsureLockScreen() {
    val context = LocalContext.current
    val lock = context.container.lock
    val activity = context.findActivity()
    var error by remember { mutableStateOf<String?>(null) }

    fun open() {
        lock.opened()
        AppLock.markUnlocked()
    }

    fun ask() {
        val a = activity ?: return
        error = null
        // Nothing to confirm with, and whoever holds the phone could open it anyway.
        if (!AppLock.screenLockSet(context)) return open()
        AppLock.screenLockAuthenticate(a, onCancel = {}, title = R.string.lock_prompt_title) { if (it == null) open() else error = it }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val windowInfo = LocalWindowInfo.current
    LaunchedEffect(AppLock.returns) {
        awaitOnScreen(lifecycle, windowInfo)
        ask()
    }
    BackHandler { activity?.moveTaskToBack(true) }
    LostKeyFrame(stringResource(R.string.lock_title), stringResource(R.string.lock_unsure_body), error) {
        Button(onClick = ::ask) { Text(stringResource(R.string.lock_unsure_open)) }
    }
}

/** The old PIN lock accepted 4 to 8 digits. */
private const val LEGACY_PIN_MIN = 4
private const val LEGACY_PIN_MAX = 8

/**
 * The fingerprint key of the old PIN lock (before 1.4.0). Only used to unlock once while updating; it
 * is deleted with the old PIN when the new app PIN is set.
 */
internal object LegacyBiometric {
    private const val ALIAS = "chatctrl_biometric_unlock"

    private fun keyStore() = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    /** A cipher the prompt unlocks, or null when the key is gone or was invalidated by a new fingerprint. */
    fun cipher(): Cipher? = runCatching {
        val key = keyStore().getKey(ALIAS, null) as? javax.crypto.SecretKey ?: return null
        Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key) }
    }.getOrNull()

    /** The key really works after the match, so a faked "success" can't open the app. */
    fun verify(cipher: Cipher): Boolean =
        runCatching { cipher.doFinal(ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }) }.isSuccess

    fun delete() { runCatching { keyStore().deleteEntry(ALIAS) } }
}

/** The Ctrl lock mark: a 72 dp accent square (24 dp corners) with the lock icon. */
@Composable
private fun LockBadge() {
    Box(
        Modifier.size(72.dp).clip(RoundedCornerShape(24.dp)).background(CtrlColors.Accent),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Outlined.Lock, null, Modifier.size(30.dp), tint = CtrlColors.OnAccent) }
}

@Composable
private fun FingerprintButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = KeyShape,
        border = BorderStroke(1.dp, CtrlColors.AccentText),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = CtrlColors.AccentText),
        modifier = Modifier.heightIn(min = 56.dp),
    ) {
        Icon(Icons.Outlined.Fingerprint, null, Modifier.size(24.dp))
        Spacer(Modifier.size(10.dp))
        Text(stringResource(R.string.lock_use_fingerprint))
    }
}

/** The lock screen when the PIN's key is lost: what happened, and the ways in. */
@Composable
private fun LostKeyFrame(title: String, message: String, error: String?, actions: @Composable () -> Unit) {
    Surface(Modifier.fillMaxSize().blockTouches().pulseBackground(), color = androidx.compose.ui.graphics.Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) {
        // Scrolls when it doesn't fit (the phone on its side, large text): the way back in may not be below the edge.
        Box(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(32.dp), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 360.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LockBadge()
                Spacer(Modifier.height(12.dp))
                Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                if (error != null) Text(error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                actions()
            }
        }
    }
}

/** The lock screen: PIN pad, fingerprint, and "Forgot PIN?". */
@Composable
private fun PinLockScreen() {
    val context = LocalContext.current
    val texts = LocalResources.current
    val c = context.container
    val vault = c.vault
    val activity = context.findActivity()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val shake = remember { Animatable(0f) }
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    var lockout by remember { mutableLongStateOf(vault.lockoutRemaining()) }
    // "Forgot PIN?": 0 = not asked, 1 = what goes, 2 = for good?
    var forgetting by remember { mutableIntStateOf(0) }
    // The key behind the PIN can't be used, so no PIN opens this lock; the sign-in itself is still there.
    var keyLost by remember { mutableStateOf(vault.pinKeyLost) }
    var tryPin by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }
    // The fingerprint was asked for and can't open it either.
    var fingerprintFailed by remember { mutableStateOf(false) }
    var resetting by remember { mutableStateOf(false) }
    val bioAvailable = remember(AppLock.lockCount, AppLock.returns) {
        vault.biometricEnabled && AppLock.biometricAvailable(context) && !vault.pinRequired()
    }

    LaunchedEffect(lockout > 0) {
        while (lockout > 0) {
            delay(500)
            lockout = vault.lockoutRemaining()
        }
    }

    fun askFingerprint() {
        val a = activity ?: return
        val cipher = runCatching { vault.biometricUnlockCipher() }.getOrNull() ?: run {
            message = when {
                vault.fingerprintsChanged -> texts.getString(if (vault.pinKeyLost) R.string.lock_lost_fingerprint_changed else R.string.lock_fingerprint_changed)
                vault.pinKeyLost -> texts.getString(R.string.lock_lost_fingerprint_failed)
                else -> null
            }
            if (vault.pinKeyLost) fingerprintFailed = true
            return
        }
        AppLock.biometricPrompt(
            a,
            texts.getString(R.string.lock_prompt_title),
            texts.getString(R.string.lock_prompt_subtitle),
            cipher,
            onError = { message = it },
        ) { unlocked ->
            when {
                !vault.unlockWithBiometric(unlocked) -> {
                    message = texts.getString(if (vault.pinKeyLost) R.string.lock_lost_fingerprint_failed else R.string.lock_fingerprint_failed)
                    if (vault.pinKeyLost) fingerprintFailed = true
                }
                vault.pinKeyLost -> AppLock.renewing = true
                else -> c.onUnlocked()
            }
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val windowInfo = LocalWindowInfo.current
    // Offered on every lock and every time you come back to the lock screen, once the app is really on screen.
    LaunchedEffect(AppLock.lockCount, AppLock.returns) {
        // Asked of the secure hardware itself, before any PIN: a phone update can make the key behind it useless.
        keyLost = withContext(Dispatchers.Default) { vault.checkPinKey() } == LockVault.PinKey.Lost
        if (keyLost || !bioAvailable) return@LaunchedEffect
        awaitOnScreen(lifecycle, windowInfo)
        askFingerprint()
    }

    fun submit() {
        if (checking || lockout > 0 || pin.length < LockVault.PIN_MIN) return
        val entered = pin
        checking = true
        scope.launch {
            // Slow on purpose (it makes guessing slow too), so off the main thread.
            val result = withContext(Dispatchers.Default) { vault.unlockWithPin(entered) }
            checking = false
            pin = ""
            when (result) {
                LockVault.PinResult.Ok -> c.onUnlocked()
                LockVault.PinResult.NotTried -> {
                    keyLost = withContext(Dispatchers.Default) { vault.checkPinKey() } == LockVault.PinKey.Lost
                    tryPin = false
                    message = if (keyLost) null else texts.getString(R.string.lock_no_answer)
                }
                LockVault.PinResult.Wrong, LockVault.PinResult.LockedOut -> {
                    keyLost = withContext(Dispatchers.Default) { vault.checkPinKey() } == LockVault.PinKey.Lost
                    if (keyLost) tryPin = false
                    lockout = vault.lockoutRemaining()
                    message = if (keyLost) null else texts.getString(R.string.lock_wrong_pin)
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    for (x in listOf(18f, -14f, 10f, -6f, 0f)) shake.animateTo(x, tween(45))
                }
            }
        }
    }

    BackHandler { activity?.moveTaskToBack(true) }
    if (keyLost && !tryPin) {
        val fingerprint = vault.biometricEnabled && AppLock.biometricAvailable(context)
        val ownerKnown = remember(AppLock.returns) { AppLock.screenLockSet(context) }
        LostKeyFrame(
            title = stringResource(R.string.lock_title),
            message = stringResource(R.string.lock_key_lost) + " " + stringResource(
                when {
                    fingerprint && !fingerprintFailed -> R.string.lock_key_lost_fingerprint
                    ownerKnown -> R.string.lock_key_lost_reset
                    else -> R.string.lock_key_lost_forgot
                },
            ),
            error = message,
        ) {
            if (fingerprint) FingerprintButton { message = null; askFingerprint() }
            TextButton(
                enabled = !asking,
                onClick = {
                    asking = true
                    message = null
                    scope.launch {
                        keyLost = withContext(Dispatchers.Default) { vault.checkPinKey() } == LockVault.PinKey.Lost
                        asking = false
                        if (keyLost) message = texts.getString(R.string.lock_key_still_lost)
                    }
                },
            ) { Text(stringResource(R.string.lock_try_again), color = CtrlColors.AccentText) }
            TextButton(onClick = { message = null; tryPin = true }) { Text(stringResource(R.string.lock_try_pin), color = CtrlColors.AccentText) }
            // Only when the fingerprint doesn't do: these two lose something.
            if (!fingerprint || fingerprintFailed) {
                if (ownerKnown) TextButton(onClick = { resetting = true }) { Text(stringResource(R.string.lock_reset_keep), color = CtrlColors.Muted) }
                else TextButton(onClick = { forgetting = 1 }) { Text(stringResource(R.string.lock_forgot), color = CtrlColors.Muted) }
            }
        }
    } else PinPadScreen(
        title = stringResource(R.string.lock_title),
        message = when {
            lockout > 0 -> stringResource(R.string.lock_too_many, ((lockout + 999) / 1000).toInt())
            message != null -> message!!
            vault.biometricEnabled && vault.pinRequired() -> stringResource(R.string.lock_pin_required)
            else -> stringResource(R.string.lock_enter_pin)
        },
        isError = lockout > 0 || message != null,
        pin = pin,
        shake = shake.value,
        checking = checking,
        enabled = lockout == 0L && !checking,
        onDigit = { d ->
            if (pin.length < LockVault.PIN_MAX) {
                message = null
                pin += d
                if (pin.length == vault.pinLength) submit()
            }
        },
        onBackspace = { pin = pin.dropLast(1) },
        onConfirm = ::submit,
        showConfirm = pin.length >= LockVault.PIN_MIN && pin.length != vault.pinLength,
        confirmLabel = stringResource(R.string.lock_ok),
        onBiometric = if (bioAvailable) ({ askFingerprint() }) else null,
        bottom = {
            // With the PIN's key lost, this would delete what can still be saved.
            if (keyLost) TextButton(onClick = { message = null; tryPin = false }) { Text(stringResource(R.string.lock_cancel), color = CtrlColors.Muted) }
            else TextButton(onClick = { forgetting = 1 }) { Text(stringResource(R.string.lock_forgot), color = CtrlColors.Muted) }
        },
    )
    if (resetting) {
        CtrlDialog(
            shielded = true,
            lockDialog = true,
            onDismissRequest = { resetting = false },
            title = { Text(stringResource(R.string.lock_reset_keep)) },
            text = { Text(stringResource(R.string.lock_reset_keep_body), Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = {
                TextButton(onClick = {
                    resetting = false
                    val a = activity
                    // Only the phone's owner may do this. The screen lock may have been taken off meanwhile; then nobody confirms it.
                    if (AppLock.screenLockSet(context) && a != null && !a.isFinishing && !a.isDestroyed) {
                        AppLock.screenLockAuthenticate(a, onCancel = {}) { error ->
                            if (error == null) AppLock.resetting = true else message = error
                        }
                    }
                }) { Text(stringResource(R.string.lock_reset_keep_confirm)) }
            },
            dismissButton = { TextButton(onClick = { resetting = false }) { Text(stringResource(R.string.lock_cancel)) } },
        )
    }
    if (forgetting > 0) {
        CtrlDialog(
            onDismissRequest = { forgetting = 0 },
            shielded = true,
            lockDialog = true,
            title = { Text(stringResource(if (forgetting == 1) R.string.lock_forgot_title else R.string.lock_erase_sure_title)) },
            text = { Text(stringResource(if (forgetting == 1) R.string.lock_forgot_body else R.string.lock_erase_sure_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (forgetting == 1) {
                            forgetting = 2
                            return@TextButton
                        }
                        forgetting = 0
                        AppLock.confirmReset(context, activity, onError = { message = it }) { c.resetLock() }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(if (forgetting == 1) R.string.lock_erase_continue else R.string.lock_forgot_confirm)) }
            },
            dismissButton = { TextButton(onClick = { forgetting = 0 }) { Text(stringResource(R.string.lock_cancel)) } },
        )
    }
}

/**
 * Choosing a PIN (twice), changing it (current, then new twice) or confirming it, to turn the lock off or the fingerprint
 * on. [onDone] runs in a coroutine; when it fails, the page stays and says [failed]. While a PIN is checked or saved, Back
 * and Cancel do nothing: it would go on underneath, and count.
 */
@Composable
private fun PinSetupScreen(
    vault: LockVault,
    title: String,
    intro: String,
    verifyCurrent: Boolean,
    cancellable: Boolean,
    onDone: suspend (String) -> Unit,
    onCancel: () -> Unit,
    verifyOnly: Boolean = false,
    checkPin: (String) -> LockVault.PinResult = vault::unlockWithPin,
    failed: Int = if (verifyOnly) R.string.lock_off_failed else R.string.lock_save_failed,
) {
    val activity = LocalContext.current.findActivity()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val shake = remember { Animatable(0f) }
    // 0 = current PIN, 1 = new PIN, 2 = repeat new PIN
    var step by remember { mutableIntStateOf(if (verifyCurrent) 0 else 1) }
    var pin by remember { mutableStateOf("") }
    var first by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    // Only checking the current PIN waits; choosing a new one after the fingerprint opened the lock does not.
    var lockout by remember { mutableLongStateOf(if (verifyCurrent) vault.lockoutRemaining() else 0L) }

    LaunchedEffect(lockout > 0) {
        while (lockout > 0) {
            delay(500)
            lockout = vault.lockoutRemaining()
        }
    }

    BackHandler {
        if (busy) return@BackHandler
        if (cancellable) onCancel() else activity?.moveTaskToBack(true)
    }

    fun wrong(text: Int) {
        message = text
        pin = ""
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch { for (x in listOf(18f, -14f, 10f, -6f, 0f)) shake.animateTo(x, tween(45)) }
    }

    fun finish(newPin: String) {
        busy = true
        saving = true
        scope.launch {
            runCatching { onDone(newPin) }.onFailure {
                busy = false
                saving = false
                wrong(failed)
            }
        }
    }

    fun next() {
        if (busy || lockout > 0) return
        when (step) {
            0 -> {
                if (pin.length < LockVault.PIN_MIN) return
                val entered = pin
                busy = true
                scope.launch {
                    val result = withContext(Dispatchers.Default) { checkPin(entered) }
                    busy = false
                    if (result == LockVault.PinResult.Ok) {
                        pin = ""
                        message = null
                        if (verifyOnly) finish(entered) else step = 1
                    } else {
                        lockout = vault.lockoutRemaining()
                        wrong(if (result == LockVault.PinResult.NotTried) R.string.lock_no_answer else R.string.lock_wrong_pin)
                    }
                }
            }
            1 -> {
                if (pin.length < LockVault.PIN_MIN) return
                if (pin.toSet().size == 1 || "0123456789012".contains(pin) || "9876543210987".contains(pin)) {
                    wrong(R.string.lock_pin_too_easy)
                    return
                }
                first = pin
                pin = ""
                message = null
                step = 2
            }
            else -> {
                if (pin != first) {
                    first = ""
                    step = 1
                    wrong(R.string.lock_pin_mismatch)
                    return
                }
                finish(pin)
            }
        }
    }

    PinPadScreen(
        title = title,
        message = when {
            saving -> stringResource(R.string.lock_saving)
            lockout > 0 -> stringResource(R.string.lock_too_many, ((lockout + 999) / 1000).toInt())
            message != null -> stringResource(message!!)
            step == 0 -> stringResource(R.string.lock_enter_current_pin)
            step == 1 -> intro
            else -> stringResource(R.string.lock_repeat_pin)
        },
        isError = !saving && (lockout > 0 || message != null),
        pin = pin,
        shake = shake.value,
        checking = busy,
        enabled = !busy && lockout == 0L,
        onDigit = { d -> if (pin.length < LockVault.PIN_MAX) { message = null; pin += d } },
        onBackspace = { pin = pin.dropLast(1) },
        onConfirm = ::next,
        showConfirm = pin.length >= LockVault.PIN_MIN,
        confirmLabel = stringResource(if (step == 2 || (step == 0 && verifyOnly)) R.string.lock_done else R.string.lock_next),
        bottom = { if (cancellable) TextButton(onClick = onCancel, enabled = !busy) { Text(stringResource(R.string.lock_cancel), color = CtrlColors.Muted) } },
    )
}

@Composable
private fun PinPadScreen(
    title: String,
    message: String,
    isError: Boolean,
    pin: String,
    shake: Float,
    checking: Boolean,
    enabled: Boolean,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onConfirm: () -> Unit,
    showConfirm: Boolean,
    confirmLabel: String,
    onBiometric: (() -> Unit)? = null,
    bottom: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    Surface(Modifier.fillMaxSize().blockTouches().pulseBackground(), color = androidx.compose.ui.graphics.Color.Transparent, contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground) {
        BoxWithConstraints(Modifier.fillMaxSize().systemBarsPadding()) {
            // Low and wide (the phone on its side): the digits next to the dots, or they would be below the edge.
            val low = maxHeight < 480.dp && maxWidth > maxHeight
            val gap = if (low) 8.dp else 12.dp
            val head: @Composable () -> Unit = {
                if (!low) {
                    LockBadge()
                    Spacer(Modifier.height(28.dp))
                }
                Text("VKNXWORKS · CTRL", style = CtrlType.Label.copy(letterSpacing = 0.18.em), color = CtrlColors.Muted)
                Spacer(Modifier.height(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp, letterSpacing = (-0.035).em),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isError) cs.error else CtrlColors.Muted,
                    textAlign = TextAlign.Center,
                    minLines = 2,
                    modifier = Modifier.widthIn(max = 340.dp).keepsHeight(),
                )
                Spacer(Modifier.height(28.dp))
                // PIN cells: 14 dp squares, filled in the accent, empty ones outlined.
                Box(Modifier.height(20.dp).offset { IntOffset(shake.roundToInt(), 0) }, contentAlignment = Alignment.Center) {
                    if (checking) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = CtrlColors.AccentText)
                    else Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        repeat(maxOf(pin.length, LockVault.PIN_MIN)) { i ->
                            val cell = RoundedCornerShape(5.dp)
                            Box(
                                Modifier.size(14.dp).clip(cell).then(
                                    if (i < pin.length) Modifier.background(CtrlColors.Accent)
                                    else Modifier.border(2.dp, CtrlColors.PinEmpty, cell)
                                ),
                            )
                        }
                    }
                }
            }
            val keys: @Composable () -> Unit = {
                Column(
                    Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    listOf("123", "456", "789").forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            row.forEach { d ->
                                DigitKey(d.toString(), enabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDigit(d)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        // Bottom left: OK/Next while a PIN can be confirmed, otherwise the fingerprint key.
                        val keyMod = Modifier.weight(1f).height(LocalKeyHeight.current)
                        val biometric = onBiometric
                        if (biometric != null && !showConfirm) {
                            val label = stringResource(R.string.lock_use_fingerprint)
                            Box(
                                keyMod.clip(KeyShape).border(1.dp, CtrlColors.AccentText, KeyShape)
                                    .clickable(role = Role.Button, onClickLabel = label, onClick = biometric)
                                    .semantics { contentDescription = label },
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Outlined.Fingerprint, null, Modifier.size(26.dp), tint = CtrlColors.AccentText) }
                        } else {
                            Box(
                                keyMod.clip(KeyShape).border(1.dp, if (enabled && showConfirm) CtrlColors.AccentText else CtrlColors.Border, KeyShape)
                                    .clickable(enabled = enabled && showConfirm, role = Role.Button, onClick = onConfirm),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    confirmLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (enabled && showConfirm) CtrlColors.AccentText else CtrlColors.Disabled,
                                )
                            }
                        }
                        DigitKey("0", enabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDigit('0')
                        }
                        val deleteLabel = stringResource(R.string.lock_delete_digit)
                        Box(
                            keyMod.clip(KeyShape)
                                .clickable(enabled = enabled && pin.isNotEmpty(), role = Role.Button, onClick = onBackspace)
                                .semantics { contentDescription = deleteLabel },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Backspace, null, Modifier.size(24.dp),
                                tint = if (enabled && pin.isNotEmpty()) CtrlColors.Muted else CtrlColors.Muted.copy(alpha = 0.4f),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(if (low) 4.dp else 16.dp))
                bottom()
            }
            if (low) {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) { head() }
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) { CompositionLocalProvider(LocalKeyHeight provides 56.dp) { keys() } }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    head()
                    Spacer(Modifier.height(36.dp))
                    keys()
                }
            }
        }
    }
}

/** As tall as the tallest it was at this width: a long message that goes away at the first digit doesn't move the keys under your finger. */
@Composable
internal fun Modifier.keepsHeight(): Modifier {
    val was = remember { TallestAtWidth() }
    return layout { content, room ->
        val p = content.measure(room)
        layout(p.width, was.with(room.maxWidth, p.height)) { p.place(0, 0) }
    }
}

internal class TallestAtWidth {
    private var width = -1
    private var height = 0

    fun with(atWidth: Int, tall: Int): Int {
        height = if (atWidth == width) maxOf(height, tall) else tall
        width = atWidth
        return height
    }
}

/** How tall the keys are: lower when the phone is on its side. */
private val LocalKeyHeight = compositionLocalOf { 68.dp }

private val KeyShape = RoundedCornerShape(22.dp)

/** A keypad key: 68 dp tall, 22 dp corners, surface fill with a 1 dp border, JetBrains Mono 26 sp. */
@Composable
private fun RowScope.DigitKey(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .weight(1f)
            .height(LocalKeyHeight.current)
            .background(CtrlColors.Surface, KeyShape)
            .border(1.dp, CtrlColors.Border, KeyShape)
            // After the background: drawn inside the clip, it was gone once a pressed key had been disabled and enabled again.
            .clip(KeyShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = CtrlType.Key, color = if (enabled) CtrlColors.Text else CtrlColors.Disabled)
    }
}

/** What "Forgot PIN?" does once confirmed in the dialog. */
enum class ResetGate { RESET_NOW, ASK_SCREEN_LOCK, WAIT }

/**
 * Pure decision for "Forgot PIN?": no screen lock on the phone resets right away (as before); with one,
 * the phone's screen lock is asked first, which needs a usable activity (otherwise nothing happens).
 */
fun resetGate(screenLockSet: Boolean, activityUsable: Boolean): ResetGate = when {
    !screenLockSet -> ResetGate.RESET_NOW
    activityUsable -> ResetGate.ASK_SCREEN_LOCK
    else -> ResetGate.WAIT
}
