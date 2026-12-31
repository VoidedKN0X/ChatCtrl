package com.vknxworks.chatctrl.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.vknxworks.chatctrl.matrix.mxcAvatar
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import androidx.compose.ui.res.stringResource
import com.vknxworks.chatctrl.Strings
import com.vknxworks.chatctrl.R

/** Ctrl avatar shape: a rounded square, about a third of its size for the corners (14 dp at 44 dp). */
fun avatarShape(size: Dp) = androidx.compose.foundation.shape.RoundedCornerShape(size * 0.32f)

/** Rounded-square avatar from an mxc:// URL, or coloured initials when there's no picture. */
@Composable
fun Avatar(name: String, url: String?, id: String, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    val px = with(androidx.compose.ui.platform.LocalDensity.current) { size.roundToPx() }
    val model = remember(url, px) { mxcAvatar(url, (px * 2).coerceAtMost(512)) }
    val fallback: @Composable () -> Unit = {
        Box(
            Modifier.size(size).clip(avatarShape(size)).background(senderColor(id)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                initials(name),
                color = CtrlColors.OnAccent,
                fontWeight = FontWeight.SemiBold,
                fontSize = (size.value * 0.42f).sp,
                maxLines = 1,
            )
        }
    }
    if (model == null) {
        Box(modifier) { fallback() }
    } else {
        SubcomposeAsyncImage(
            model = model,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(avatarShape(size)),
            loading = { fallback() },
            error = { fallback() },
        )
    }
}

fun initials(name: String): String {
    val clean = name.trim().removePrefix("@").removePrefix("#").removePrefix("!")
    return clean.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "#"
}

/** "14:05" today, "Mon" this week, "12 Mar" otherwise. */
fun shortTime(ts: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = ts }
    return when {
        DateUtils.isToday(ts) -> DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ts))
        now.timeInMillis - ts < 6 * DateUtils.DAY_IN_MILLIS -> android.text.format.DateFormat.format("EEE", then).toString()
        now.get(Calendar.YEAR) == then.get(Calendar.YEAR) -> android.text.format.DateFormat.format("d MMM", then).toString()
        else -> DateFormat.getDateInstance(DateFormat.SHORT).format(Date(ts))
    }
}

fun timeOfDay(ts: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ts))

fun dayLabel(ts: Long): String = when {
    DateUtils.isToday(ts) -> Strings.str(R.string.today)
    DateUtils.isToday(ts + DateUtils.DAY_IN_MILLIS) -> Strings.str(R.string.yesterday)
    else -> DateFormat.getDateInstance(DateFormat.FULL).format(Date(ts))
}

fun formatSize(bytes: Long): String = when {
    bytes <= 0 -> ""
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> "%.1f MB".format(bytes / 1024.0 / 1024.0)
    else -> "%.1f GB".format(bytes / 1024.0 / 1024.0 / 1024.0)
}

fun formatDuration(ms: Long): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

fun openUrl(context: Context, url: String) {
    com.vknxworks.chatctrl.ui.lock.AppLock.expectReturn()
    runCatching { CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, Uri.parse(url)) }
        .onFailure { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
}

/**
 * Copies text to the clipboard. With [sensitive] (recovery keys, message text, locations) the clip is flagged so Android
 * hides it from the clipboard preview and keyboards don't keep it in their clipboard history.
 */
fun copyText(context: Context, label: String, text: String, sensitive: Boolean = false) {
    val clip = ClipData.newPlainText(label, text)
    if (sensitive) {
        clip.description.extras = android.os.PersistableBundle().apply {
            putBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}

/** How long a copied secret (the recovery key) stays on the clipboard. */
const val SECRET_CLIP_MS = 60_000L

private val secretClipHandler = android.os.Handler(android.os.Looper.getMainLooper())
private var secretClipClear: Runnable? = null

/**
 * Copies a secret (the recovery key): flagged as sensitive like [copyText], and taken off the clipboard again after
 * [SECRET_CLIP_MS] unless something else was copied since. When ChatCtrl isn't on screen then, Android doesn't let it
 * look at the clipboard; it is cleared all the same (the key is the likeliest thing on it). The timer doesn't survive
 * the app being ended.
 */
fun copySecret(context: Context, label: String, text: String) {
    copyText(context, label, text, sensitive = true)
    val cm = context.applicationContext.getSystemService(ClipboardManager::class.java)
    secretClipClear?.let(secretClipHandler::removeCallbacks)
    val task = Runnable {
        secretClipClear = null
        runCatching {
            val desc = cm.primaryClipDescription
            if (desc == null || desc.label == label) cm.clearPrimaryClip()
        }
    }
    secretClipClear = task
    secretClipHandler.postDelayed(task, SECRET_CLIP_MS)
}

/**
 * Decides whether the window gets FLAG_SECURE (blank screenshots, screen recordings and screen sharing) on top of
 * the app-lock setting: screens that show or take secrets (recovery key, password sign-in) force it while shown.
 */
object ScreenPrivacy {
    var forced by androidx.compose.runtime.mutableIntStateOf(0)
        private set

    internal fun acquire() { forced++ }
    internal fun release() { forced = (forced - 1).coerceAtLeast(0) }
}

/** Keeps FLAG_SECURE on for as long as the calling screen is shown, whatever the app-lock setting says. */
@Composable
fun SecureScreen() {
    androidx.compose.runtime.DisposableEffect(Unit) {
        ScreenPrivacy.acquire()
        onDispose { ScreenPrivacy.release() }
    }
}

/** Dialog properties for dialogs that show or take a secret: never captured in screenshots or recordings. */
val SecureDialog = androidx.compose.ui.window.DialogProperties(securePolicy = androidx.compose.ui.window.SecureFlagPolicy.SecureOn)

fun shareText(context: Context, text: String) {
    com.vknxworks.chatctrl.ui.lock.AppLock.expectReturn(); context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
}

@Composable
fun CenteredLoading(modifier: Modifier = Modifier.fillMaxSize()) {
    Box(modifier, contentAlignment = Alignment.Center) { CircularProgressIndicator(color = CtrlColors.AccentText, trackColor = CtrlColors.ProgressTrack) }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, body: String? = null, modifier: Modifier = Modifier) {
    // The Ctrl series empty state: the icon in a bordered square tile, a title and a short explanation.
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        com.vknxworks.chatctrl.ui.components.CtrlIconTile(icon)
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        body?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    com.vknxworks.chatctrl.ui.components.CtrlLabel(
        text,
        modifier.padding(start = Gutter, end = Gutter, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
fun SettingRow(
    icon: ImageVector?,
    title: String,
    subtitle: String? = null,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 52.dp)
            .padding(horizontal = Gutter, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 10, overflow = TextOverflow.Ellipsis)
            }
        }
        trailing?.let { Spacer(Modifier.width(12.dp)); it() }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    destructive: Boolean = false,
    /** Below the text, such as a choice. */
    more: (@Composable () -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    com.vknxworks.chatctrl.ui.components.CtrlDialog(
        onDismissRequest = onDismiss,
        shielded = destructive,
        title = { Text(title) },
        text = {
            if (more == null) Text(text)
            else Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(text)
                more()
            }
        },
        confirmButton = {
            TextButton(onClick = { onDismiss(); onConfirm() }) {
                Text(confirm, color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.lock_cancel)) } },
    )
}

@Composable
fun TextInputDialog(
    title: String,
    initial: String = "",
    label: String = "",
    confirm: String = stringResource(R.string.save),
    singleLine: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    TextInputDialog(title, value, { value = it }, label, confirm, singleLine, onDismiss, onConfirm)
}

/** The same, for a text that is kept outside, so that it outlives this page. */
@Composable
fun TextInputDialog(
    title: String,
    value: String,
    onValue: (String) -> Unit,
    label: String = "",
    confirm: String = stringResource(R.string.save),
    singleLine: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    com.vknxworks.chatctrl.ui.components.CtrlDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            com.vknxworks.chatctrl.ui.components.CtrlTextField(
                value = value,
                onValueChange = onValue,
                label = { if (label.isNotEmpty()) Text(label) },
                singleLine = singleLine,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onDismiss(); onConfirm(value) }) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.lock_cancel)) } },
    )
}

/** Small unread counter or dot used in the room list. */
@Composable
fun UnreadBadge(count: Long, highlight: Boolean, muted: Boolean) {
    val bg = when {
        muted -> CtrlColors.Disabled
        highlight -> MaterialTheme.colorScheme.error
        else -> CtrlColors.Accent
    }
    val fg = when {
        highlight -> MaterialTheme.colorScheme.onError
        muted -> CtrlColors.Background
        else -> CtrlColors.OnAccent
    }
    if (count <= 0) {
        com.vknxworks.chatctrl.ui.components.CtrlStatusDot(bg)
    } else {
        Box(
            Modifier.heightIn(min = 20.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(7.dp)).background(bg).padding(horizontal = 6.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (count > 99) "99+" else count.toString(), color = fg, style = CtrlType.Meta.copy(fontSize = 11.sp), fontWeight = FontWeight.SemiBold)
        }
    }
}

/** True for a plain-http address, where credentials and messages would travel unencrypted. */
fun isCleartext(url: String): Boolean = url.trim().startsWith("http://", ignoreCase = true)

/** Small red "Not encrypted (HTTP)" label shown next to an http homeserver. */
@Composable
fun NotEncryptedBadge(modifier: Modifier = Modifier) {
    androidx.compose.material3.Surface(
        modifier = modifier,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(9.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Text(
            stringResource(R.string.not_encrypted_http),
            style = CtrlType.Status,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

/** What can stop pushes from turning into notifications, re-checked whenever the screen comes back (e.g. from Settings). */
data class PushHealth(
    /** ChatCtrl is exempt from battery optimisation. */
    val appUnrestricted: Boolean,
    /** ChatCtrl's battery usage is set to "Restricted". */
    val appBackgroundRestricted: Boolean,
    val ntfyInstalled: Boolean,
    /** ntfy is exempt from battery optimisation (only meaningful when installed). */
    val ntfyUnrestricted: Boolean,
    /** Android lets ChatCtrl show notifications (permission granted, app and Messages channel not turned off). */
    val notificationsAllowed: Boolean = true,
)

private fun readPushHealth(context: android.content.Context) = PushHealth(
    appUnrestricted = com.vknxworks.chatctrl.notify.Battery.isUnrestricted(context),
    appBackgroundRestricted = com.vknxworks.chatctrl.notify.Battery.isBackgroundRestricted(context),
    ntfyInstalled = com.vknxworks.chatctrl.notify.UnifiedPush.isPushAppInstalled(context),
    ntfyUnrestricted = com.vknxworks.chatctrl.notify.Battery.isNtfyUnrestricted(context),
    notificationsAllowed = com.vknxworks.chatctrl.notify.NotificationAccess.allowed(context),
)

@Composable
fun rememberPushHealth(): PushHealth {
    val context = androidx.compose.ui.platform.LocalContext.current
    var health by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(readPushHealth(context)) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                health = readPushHealth(context)
                com.vknxworks.chatctrl.notify.Push.recheck(context)
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    return health
}

/**
 * Applies "Hide in screenshots" ([secure]: FLAG_SECURE, which also blanks the recent-apps preview) and
 * "Hide in recent apps" ([hideRecents]: a blank card in Recents, screenshots still work) to [activity]'s
 * window, and again whenever they change, so a switch works at once in every open screen. Callers pass the
 * app lock being on as part of [hideRecents]: Android takes the Recents snapshot when you leave, before the
 * app locks, so a preview would otherwise show what's behind the PIN.
 */
@Composable
fun WindowPrivacy(activity: android.app.Activity, secure: Boolean, hideRecents: Boolean) {
    androidx.compose.runtime.LaunchedEffect(secure) {
        if (secure) activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        else activity.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
    }
    androidx.compose.runtime.LaunchedEffect(hideRecents) { activity.setRecentsScreenshotEnabled(!hideRecents) }
}

// ---------- Window shield ----------

/**
 * Shields a window while a PIN, lock, secret or confirmation screen shows on it: other apps' floating windows
 * (overlays such as chat heads) are hidden over it, so they can't cover or imitate it. [on] = false lifts it
 * again, so overlays keep working everywhere else in the app.
 *
 * [sensitiveData] also hides the content from apps that misuse accessibility access (Android 14+; real
 * accessibility tools such as TalkBack keep working). Only the app-lock windows (lock screen, PIN screens,
 * "Forgot PIN?") set it: anywhere else it would stop password managers that fill through accessibility.
 */
fun android.view.Window.shield(on: Boolean, sensitiveData: Boolean = false) {
    runCatching { setHideOverlayWindows(on) }
    runCatching {
        decorView.setAccessibilityDataSensitive(
            if (on && sensitiveData) android.view.View.ACCESSIBILITY_DATA_SENSITIVE_YES else android.view.View.ACCESSIBILITY_DATA_SENSITIVE_AUTO,
        )
    }
}

/**
 * Shields the dialog it's called from (a destructive or security confirmation) for as long as it shows.
 * [sensitiveData] only for the app lock's own dialogs; see [shield].
 */
@Composable
fun ShieldDialogWindow(sensitiveData: Boolean = false) {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(view, sensitiveData) {
        val window = (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        window?.shield(true, sensitiveData)
        onDispose { window?.shield(false) }
    }
}
