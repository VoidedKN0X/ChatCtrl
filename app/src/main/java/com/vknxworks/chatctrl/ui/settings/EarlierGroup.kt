package com.vknxworks.chatctrl.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.chatctrl.ChatCtrlApp
import com.vknxworks.chatctrl.R
import com.vknxworks.chatctrl.Strings
import com.vknxworks.chatctrl.data.Earlier
import com.vknxworks.chatctrl.ui.ConfirmDialog
import com.vknxworks.chatctrl.ui.Group
import com.vknxworks.chatctrl.ui.GroupRow
import kotlinx.coroutines.launch

/** Sign-ins from before the present one that are kept on this phone: back to one, or delete it. Nothing without them. */
@Composable
fun EarlierGroup(snackbar: SnackbarHostState) {
    UnreadGroup(snackbar)
    val graph = ChatCtrlApp.graph
    val earlier by graph.earlier.collectAsStateWithLifecycle()
    var back by remember { mutableStateOf<Earlier?>(null) }
    var delete by remember { mutableStateOf<Earlier?>(null) }
    if (earlier.isEmpty()) return
    Group(stringResource(R.string.earlier_title), footer = stringResource(if (earlier.any { it.session != null }) R.string.earlier_footer else R.string.earlier_footer_closed)) {
        for (e in earlier) {
            val who = e.session?.userId ?: stringResource(R.string.earlier_closed)
            if (e.session != null) {
                GroupRow(stringResource(R.string.earlier_back), who, icon = Icons.Outlined.History, showChevron = true, onClick = { back = e })
            }
            GroupRow(
                stringResource(R.string.earlier_delete),
                who,
                icon = Icons.Outlined.Delete,
                iconTint = MaterialTheme.colorScheme.error,
                titleColor = MaterialTheme.colorScheme.error,
                onClick = { delete = e },
            )
        }
    }
    // On the app's scope: this page closes while it runs.
    back?.let { e ->
        ConfirmDialog(
            stringResource(R.string.earlier_back),
            stringResource(R.string.earlier_back_body, e.session?.userId.orEmpty()),
            stringResource(R.string.earlier_back_confirm),
            onDismiss = { back = null },
            onConfirm = { graph.scope.launch { graph.goBackTo(e.id) } },
        )
    }
    delete?.let { e ->
        ConfirmDialog(
            stringResource(R.string.earlier_delete),
            stringResource(R.string.earlier_delete_body),
            stringResource(R.string.earlier_delete_confirm),
            destructive = true,
            onDismiss = { delete = null },
            onConfirm = { graph.scope.launch { graph.deleteEarlier(e.id) } },
        )
    }
}

/** A sign-in that couldn't be read and is still kept: says so, and lets you delete it. */
@Composable
private fun UnreadGroup(snackbar: SnackbarHostState) {
    val graph = ChatCtrlApp.graph
    val kept by graph.keepsUnread.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var delete by remember { mutableStateOf(false) }
    if (!kept) return
    Group(stringResource(R.string.unread_title), footer = stringResource(R.string.unread_kept)) {
        GroupRow(
            stringResource(R.string.earlier_delete),
            icon = Icons.Outlined.Delete,
            iconTint = MaterialTheme.colorScheme.error,
            titleColor = MaterialTheme.colorScheme.error,
            onClick = { delete = true },
        )
    }
    if (delete) {
        ConfirmDialog(
            stringResource(R.string.earlier_delete),
            stringResource(R.string.earlier_delete_body),
            stringResource(R.string.earlier_delete_confirm),
            destructive = true,
            onDismiss = { delete = false },
            onConfirm = { scope.launch { if (!graph.deleteUnread()) snackbar.showSnackbar(Strings.str(R.string.unread_not_deleted)) } },
        )
    }
}
