package com.vknxworks.chatctrl.ui.settings

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.vknxworks.chatctrl.ui.pulseBackground
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.vknxworks.chatctrl.matrix.DeleteResult
import com.vknxworks.chatctrl.matrix.DeviceInfo
import com.vknxworks.chatctrl.matrix.DeviceService
import com.vknxworks.chatctrl.matrix.MatrixSession
import com.vknxworks.chatctrl.matrix.userMessage
import com.vknxworks.chatctrl.ui.ConfirmDialog
import com.vknxworks.chatctrl.ui.Group
import androidx.compose.foundation.layout.PaddingValues
import com.vknxworks.chatctrl.ui.GroupRow
import com.vknxworks.chatctrl.ui.SettingRow
import com.vknxworks.chatctrl.ui.TextInputDialog
import com.vknxworks.chatctrl.ui.openUrl
import com.vknxworks.chatctrl.ui.shortTime
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.vknxworks.chatctrl.Strings
import com.vknxworks.chatctrl.R
import com.vknxworks.chatctrl.ui.ScreenTopBar

/** Every session signed in to your account: rename them or sign them out. */
@Composable
fun DevicesScreen(session: MatrixSession, onBack: () -> Unit, onLinkDevice: () -> Unit = {}) {
    val service = remember { DeviceService(session) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var devices by remember { mutableStateOf<List<DeviceInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<DeviceInfo?>(null) }
    var renaming by remember { mutableStateOf<DeviceInfo?>(null) }
    var confirmOut by remember { mutableStateOf<List<String>?>(null) }
    var pickingOld by remember { mutableStateOf(false) }
    var passwordFor by remember { mutableStateOf<Pair<List<String>, String>?>(null) }

    fun reload() {
        loading = true
        scope.launch {
            runCatching { service.list() }
                .onSuccess { devices = it }
                .onFailure { snackbar.showSnackbar(it.userMessage().ifBlank { Strings.str(R.string.couldn_t_load_devices) }) }
            loading = false
        }
    }
    LaunchedEffect(Unit) { reload() }

    fun signOut(ids: List<String>, password: String? = null, authSession: String? = null) {
        scope.launch {
            runCatching { service.delete(ids, password, authSession) }
                .onSuccess { r ->
                    when (r) {
                        DeleteResult.Done -> { snackbar.showSnackbar(if (ids.size == 1) Strings.str(R.string.signed_out) else Strings.plural(R.plurals.signed_out_devices, ids.size, ids.size)); reload() }
                        is DeleteResult.NeedsPassword -> passwordFor = ids to r.session
                        is DeleteResult.OpenWebPage -> openUrl(context, r.url)
                    }
                }
                .onFailure { snackbar.showSnackbar(it.userMessage().ifBlank { Strings.str(R.string.couldn_t_sign_out) }) }
        }
    }

    val others = devices.filter { !it.isCurrent }
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent, contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.pulseBackground(),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.account_devices),
                onBack = onBack,
                actions = { IconButton(onClick = { reload() }) { Icon(Icons.Outlined.Refresh, stringResource(R.string.refresh)) } },
            )
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = com.vknxworks.chatctrl.ui.Gutter).height(6.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp)), color = MaterialTheme.colorScheme.primary, trackColor = com.vknxworks.chatctrl.ui.CtrlColors.ProgressTrack)
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                item {
                    Group {
                        GroupRow(
                            stringResource(R.string.link_device_title),
                            stringResource(R.string.link_device_row_subtitle),
                            icon = Icons.Outlined.QrCode2,
                            showChevron = true,
                            onClick = onLinkDevice,
                        )
                    }
                }
                devices.firstOrNull { it.isCurrent }?.let { me ->
                    item { Group(stringResource(R.string.this_device)) { DeviceRow(me) { selected = me } } }
                }
                if (others.isNotEmpty()) {
                    item {
                        Group(stringResource(R.string.other_devices, others.size)) {
                            others.forEach { d -> DeviceRow(d) { selected = d } }
                        }
                    }
                    item {
                        Group(footer = stringResource(R.string.sign_out_old_devices_footer)) {
                            GroupRow(
                                stringResource(R.string.sign_out_old_devices),
                                icon = Icons.Outlined.History,
                                showChevron = true,
                                onClick = { pickingOld = true },
                            )
                            GroupRow(
                                stringResource(R.string.sign_out_all_other_devices),
                                icon = Icons.AutoMirrored.Outlined.Logout,
                                iconTint = MaterialTheme.colorScheme.error,
                                titleColor = MaterialTheme.colorScheme.error,
                                onClick = { confirmOut = others.map { it.deviceId } },
                            )
                        }
                    }
                }
                item {
                    Group(footer = stringResource(R.string.for_accounts_using_an_oauth_sign_in)) {
                        GroupRow(stringResource(R.string.manage_on_your_account_page), icon = Icons.AutoMirrored.Outlined.OpenInNew, onClick = {
                            scope.launch { service.webPage(null)?.let { openUrl(context, it.url) } ?: snackbar.showSnackbar(Strings.str(R.string.your_server_has_no_account_page)) }
                        })
                    }
                }
            }
        }
    }

    if (pickingOld) {
        // Other devices grouped by how long ago they were last active; the count is what would be signed out.
        val now = remember { System.currentTimeMillis() }
        val options = remember(others) {
            val day = 24L * 60 * 60 * 1000
            val out = ArrayList<Pair<List<String>, String>>()
            for (days in listOf(30, 90, 180, 365)) {
                val ids = others.filter { d -> d.lastSeenTs != null && now - d.lastSeenTs > days * day }.map { it.deviceId }
                if (ids.isNotEmpty()) out += ids to Strings.plural(R.plurals.old_devices_days, ids.size, days, ids.size)
            }
            val never = others.filter { it.lastSeenTs == null }.map { it.deviceId }
            if (never.isNotEmpty()) out += never to Strings.plural(R.plurals.old_devices_never, never.size, never.size)
            out
        }
        if (options.isEmpty()) {
            LaunchedEffect(Unit) { pickingOld = false; snackbar.showSnackbar(Strings.str(R.string.no_old_devices)) }
        } else {
            com.vknxworks.chatctrl.ui.ChoiceSheet<List<String>>(
                stringResource(R.string.sign_out_old_devices),
                options,
                selected = null,
                onDismiss = { pickingOld = false },
            ) { ids -> pickingOld = false; confirmOut = ids }
        }
    }

    selected?.let { d ->
        com.vknxworks.chatctrl.ui.components.CtrlSheet(onDismissRequest = { selected = null }) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(d.displayName ?: d.deviceId, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp))
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.session_id, d.deviceId), style = MaterialTheme.typography.bodyMedium)
                    d.lastSeenTs?.let { Text(stringResource(R.string.last_active, shortTime(it)), style = MaterialTheme.typography.bodyMedium) }
                    d.lastSeenIp?.let { Text(stringResource(R.string.ip_address, it), style = MaterialTheme.typography.bodyMedium) }
                }
                SettingRow(Icons.Outlined.Edit, stringResource(R.string.rename)) { renaming = d; selected = null }
                if (!d.isCurrent) {
                    SettingRow(Icons.AutoMirrored.Outlined.Logout, stringResource(R.string.sign_out), tint = MaterialTheme.colorScheme.error, titleColor = MaterialTheme.colorScheme.error) {
                        confirmOut = listOf(d.deviceId); selected = null
                    }
                }
                androidx.compose.foundation.layout.Spacer(Modifier.padding(16.dp))
            }
        }
    }

    renaming?.let { d ->
        TextInputDialog(stringResource(R.string.rename_device), initial = d.displayName.orEmpty(), onDismiss = { renaming = null }) { name ->
            scope.launch {
                runCatching { service.rename(d.deviceId, name.trim()) }.onSuccess { reload() }.onFailure { snackbar.showSnackbar(it.userMessage().ifBlank { Strings.str(R.string.couldn_t_rename) }) }
            }
        }
    }

    confirmOut?.let { ids ->
        ConfirmDialog(
            if (ids.size == 1) stringResource(R.string.sign_out_this_device) else pluralStringResource(R.plurals.sign_out_devices, ids.size, ids.size),
            stringResource(R.string.they_ll_need_to_sign_in_again_make),
            stringResource(R.string.sign_out),
            destructive = true,
            onDismiss = { confirmOut = null },
            onConfirm = { signOut(ids) },
        )
    }

    passwordFor?.let { (ids, authSession) ->
        var password by remember { mutableStateOf("") }
        com.vknxworks.chatctrl.ui.components.CtrlDialog(
            onDismissRequest = { passwordFor = null },
            title = { Text(stringResource(R.string.confirm_with_your_password)) },
            text = {
                com.vknxworks.chatctrl.ui.components.CtrlTextField(
                    password, { password = it }, label = { Text(stringResource(R.string.password)) }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    // Password type: keyboards don't suggest, learn or remember what's typed here.
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Password,
                    ),
                )
            },
            confirmButton = { TextButton(enabled = password.isNotEmpty(), onClick = { passwordFor = null; signOut(ids, password, authSession) }) { Text(stringResource(R.string.sign_out)) } },
            dismissButton = { TextButton(onClick = { passwordFor = null }) { Text(stringResource(R.string.lock_cancel)) } },
        )
    }
}

@Composable
private fun DeviceRow(d: DeviceInfo, onClick: () -> Unit) {
    GroupRow(
        d.displayName ?: d.deviceId,
        d.lastSeenTs?.let { stringResource(R.string.device_id_active, d.deviceId, shortTime(it)) } ?: d.deviceId,
        icon = Icons.Outlined.PhoneAndroid,
        iconTint = if (d.isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        onClick = onClick,
    )
}
