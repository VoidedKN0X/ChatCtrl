package com.vknxworks.chatctrl.ui.settings

import com.vknxworks.chatctrl.ui.pulseBackground
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import com.vknxworks.chatctrl.ui.CtrlColors
import com.vknxworks.chatctrl.ui.CtrlType
import com.vknxworks.chatctrl.ui.components.CtrlButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.chatctrl.BuildConfig
import com.vknxworks.chatctrl.ChatCtrlApp
import com.vknxworks.chatctrl.R
import com.vknxworks.chatctrl.matrix.AccountService
import com.vknxworks.chatctrl.matrix.MatrixSession
import com.vknxworks.chatctrl.matrix.userMessage
import com.vknxworks.chatctrl.ui.Avatar
import com.vknxworks.chatctrl.ui.ProfileAvatar
import com.vknxworks.chatctrl.ui.ConfirmDialog
import com.vknxworks.chatctrl.ui.Group
import com.vknxworks.chatctrl.ui.GroupRow
import com.vknxworks.chatctrl.ui.Gutter
import com.vknxworks.chatctrl.ui.NotEncryptedBadge
import com.vknxworks.chatctrl.ui.ScreenTopBar
import com.vknxworks.chatctrl.ui.TextInputDialog
import com.vknxworks.chatctrl.ui.copyText
import com.vknxworks.chatctrl.ui.isCleartext
import com.vknxworks.chatctrl.ui.openUrl
import kotlinx.coroutines.launch
import org.matrix.rustcomponents.sdk.RecoveryState
import com.vknxworks.chatctrl.Strings

private const val SPONSOR_URL = "https://github.com/sponsors/VoidedKN0X"
private const val REPO_URL = "https://github.com/VoidedKN0X/ChatCtrl"
private const val ISSUES_URL = "https://github.com/VoidedKN0X/ChatCtrl/issues"
private const val LICENCE_URL = "https://www.gnu.org/licenses/gpl-3.0.html"

/**
 * The You page, opened from your profile picture at the top right of the main screens (the only way into
 * settings, as in the other Ctrl apps): who you're signed in as, your account, Settings, Sign out and About.
 */
@Composable
fun YouScreen(
    session: MatrixSession,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onSecurity: () -> Unit,
    onDevices: () -> Unit,
    onOpenUser: (String) -> Unit,
) {
    val graph = ChatCtrlApp.graph
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val account = remember { AccountService(session) }
    val profile by session.profile.collectAsStateWithLifecycle()
    val recovery by session.recovery.collectAsStateWithLifecycle()
    var accountUrl by remember { mutableStateOf<String?>(null) }
    var editName by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    var signingOut by remember { mutableStateOf(false) }
    val copied = stringResource(R.string.account_homeserver_copied)

    LaunchedEffect(Unit) { accountUrl = runCatching { account.accountManagementUrl() }.getOrNull() }

    val pickAvatar = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { scope.launch { runCatching { account.setAvatar(context, it) }.onFailure { e -> snackbar.showSnackbar(e.userMessage()) } } }
    }
    fun changePicture() {
        com.vknxworks.chatctrl.ui.lock.AppLock.expectReturn()
        pickAvatar.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val name = profile.displayName?.takeIf { it.isNotBlank() } ?: session.userId
    val server = remember(session.homeserver) {
        runCatching { android.net.Uri.parse(session.homeserver).host }.getOrNull() ?: session.homeserver
    }

    Scaffold(
        modifier = Modifier.pulseBackground(),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { ScreenTopBar(stringResource(R.string.you_title), onBack = onBack) },
        containerColor = androidx.compose.ui.graphics.Color.Transparent, contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
            // The Ctrl profile header: a 68 dp accent tile with your picture or initial, your name and, in mono,
            // your Matrix ID and server.
            Row(
                Modifier.fillMaxWidth().padding(start = Gutter, end = Gutter, top = 8.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val pictureLabel = stringResource(R.string.you_change_picture)
                Box(Modifier.clip(RoundedCornerShape(22.dp)).clickable(onClickLabel = pictureLabel) { changePicture() }) {
                    ProfileAvatar(name, profile.avatarUrl, 68.dp, MaterialTheme.typography.headlineSmall, shape = RoundedCornerShape(22.dp))
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(24.dp).clip(RoundedCornerShape(8.dp))
                            .background(CtrlColors.Surface).border(1.dp, CtrlColors.ControlBorder, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, pictureLabel, Modifier.size(14.dp), tint = CtrlColors.Text)
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(name, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOf(session.userId, server).distinct().joinToString(stringResource(R.string.list_separator_wide)),
                        style = CtrlType.Meta,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Group(stringResource(R.string.group_account)) {
                GroupRow(
                    stringResource(R.string.account_display_name),
                    profile.displayName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.account_display_name_empty),
                    icon = Icons.Outlined.Edit,
                    showChevron = true,
                    onClick = { editName = true },
                )
                GroupRow(
                    stringResource(R.string.account_profile),
                    stringResource(R.string.account_profile_subtitle),
                    icon = Icons.Outlined.Person,
                    showChevron = true,
                    onClick = { onOpenUser(session.userId) },
                )
                GroupRow(
                    stringResource(R.string.account_security),
                    stringResource(
                        when (recovery) {
                            RecoveryState.ENABLED -> R.string.account_security_on
                            RecoveryState.DISABLED -> R.string.account_security_off
                            RecoveryState.INCOMPLETE -> R.string.account_security_incomplete
                            RecoveryState.UNKNOWN -> R.string.account_security_unknown
                        },
                    ),
                    icon = Icons.Outlined.Security,
                    showChevron = true,
                    onClick = onSecurity,
                )
                GroupRow(
                    stringResource(R.string.account_devices),
                    stringResource(R.string.account_devices_subtitle),
                    icon = Icons.Outlined.Devices,
                    showChevron = true,
                    onClick = onDevices,
                )
                accountUrl?.let { url ->
                    GroupRow(
                        stringResource(R.string.account_manage),
                        stringResource(R.string.account_manage_subtitle),
                        icon = Icons.AutoMirrored.Outlined.OpenInNew,
                        showChevron = true,
                        onClick = { openUrl(context, url) },
                    )
                }
                val largeText = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f
                GroupRow(
                    stringResource(R.string.account_homeserver),
                    session.homeserver,
                    icon = Icons.Outlined.Dns,
                    onClick = {
                        copyText(context, Strings.str(R.string.account_homeserver), session.homeserver)
                        scope.launch { snackbar.showSnackbar(copied) }
                    },
                    // Beside the address when there's room; with large text under it, so the address isn't broken into pieces.
                    trailing = { if (isCleartext(session.homeserver) && !largeText) NotEncryptedBadge() },
                )
                if (isCleartext(session.homeserver) && largeText) NotEncryptedBadge(Modifier.padding(start = 56.dp, bottom = 12.dp))
            }

            EarlierGroup(snackbar)

            Group {
                GroupRow(
                    stringResource(R.string.settings),
                    stringResource(R.string.settings_subtitle),
                    icon = Icons.Outlined.Settings,
                    showChevron = true,
                    onClick = onSettings,
                )
                GroupRow(
                    stringResource(if (signingOut) R.string.signing_out else R.string.sign_out),
                    icon = Icons.AutoMirrored.Outlined.Logout,
                    iconTint = MaterialTheme.colorScheme.error,
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = { if (!signingOut) confirmSignOut = true },
                )
            }

            Group(stringResource(R.string.group_about)) {
                GroupRow(stringResource(R.string.bugs_title), stringResource(R.string.bugs_subtitle), icon = Icons.Outlined.BugReport, showChevron = true, onClick = { openUrl(context, ISSUES_URL) })
                GroupRow(stringResource(R.string.source_title), stringResource(R.string.source_subtitle), icon = Icons.Outlined.Code, showChevron = true, onClick = { openUrl(context, REPO_URL) })
                GroupRow(stringResource(R.string.licence_title), stringResource(R.string.licence_subtitle), icon = Icons.Outlined.Gavel, showChevron = true, onClick = { openUrl(context, LICENCE_URL) })
            }
            // Support VKNXWorks: the accent button at the bottom, as in every Ctrl app.
            CtrlButton(
                onClick = { openUrl(context, SPONSOR_URL) },
                modifier = Modifier.fillMaxWidth().padding(start = Gutter, end = Gutter, top = 16.dp).height(56.dp),
            ) {
                Icon(Icons.Outlined.FavoriteBorder, null, Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.support_title), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                stringResource(R.string.support_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 8.dp),
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.ctrl_footer),
                style = CtrlType.Label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, start = 16.dp, end = 16.dp),
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.about_footer, BuildConfig.VERSION_NAME),
                style = CtrlType.Meta,
                color = CtrlColors.Disabled,
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                textAlign = TextAlign.Center,
            )
        }
    }

    if (editName) {
        TextInputDialog(
            stringResource(R.string.account_display_name),
            initial = profile.displayName.orEmpty(),
            confirm = stringResource(R.string.save),
            onDismiss = { editName = false },
        ) { newName ->
            scope.launch { runCatching { account.setDisplayName(newName.trim()) }.onFailure { snackbar.showSnackbar(it.userMessage()) } }
        }
    }

    if (confirmSignOut) {
        val keepsUnread by graph.keepsUnread.collectAsStateWithLifecycle()
        var withUnread by remember { mutableStateOf(false) }
        ConfirmDialog(
            stringResource(R.string.sign_out_title),
            listOfNotNull(
                stringResource(if (recovery == RecoveryState.ENABLED) R.string.sign_out_body_backed_up else R.string.sign_out_body_no_backup),
                if (session.hold.on || com.vknxworks.chatctrl.matrix.UnsentVoice.any()) stringResource(R.string.sign_out_unsent) else null,
                if (keepsUnread) stringResource(R.string.unread_kept) else null,
            ).joinToString("\n\n"),
            stringResource(R.string.sign_out),
            destructive = true,
            more = if (!keepsUnread) null else ({
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp).toggleable(withUnread, role = Role.Checkbox) { withUnread = it },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = withUnread, onCheckedChange = null, Modifier.padding(vertical = 12.dp).padding(end = 12.dp))
                    Text(stringResource(R.string.unread_delete_too))
                }
            }),
            onDismiss = { confirmSignOut = false },
            onConfirm = {
                signingOut = true
                confirmSignOut = false
                scope.launch {
                    if (!graph.signOut(withUnread)) {
                        signingOut = false
                        android.widget.Toast.makeText(context, R.string.sign_out_not_saved, android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            },
        )
    }
}
