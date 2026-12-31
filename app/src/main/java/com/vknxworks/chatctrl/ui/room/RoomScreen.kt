package com.vknxworks.chatctrl.ui.room
import com.vknxworks.chatctrl.ui.lock.findActivity
import com.vknxworks.chatctrl.ui.EggKind
import com.vknxworks.chatctrl.ui.rememberEgg

import com.vknxworks.chatctrl.ui.pulseBackground
import android.content.Intent
import androidx.compose.foundation.layout.fillMaxHeight
import com.vknxworks.chatctrl.ui.formatDuration
import com.vknxworks.chatctrl.ui.location.display
import com.vknxworks.chatctrl.ui.location.toGeoUri
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.DisposableEffect
import com.vknxworks.chatctrl.notify.OpenRoom
import com.vknxworks.chatctrl.notify.PushNotifications
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.vknxworks.chatctrl.ui.glassIsland
import com.vknxworks.chatctrl.ui.CtrlColors
import com.vknxworks.chatctrl.ui.CtrlShapes
import com.vknxworks.chatctrl.ui.CtrlType
import com.vknxworks.chatctrl.ui.components.CtrlButton
import com.vknxworks.chatctrl.ui.components.CtrlCard
import com.vknxworks.chatctrl.ui.components.CtrlDialog
import com.vknxworks.chatctrl.ui.components.CtrlSecondaryButton
import com.vknxworks.chatctrl.ui.components.CtrlSheet
import com.vknxworks.chatctrl.ui.components.CtrlSubBar
import com.vknxworks.chatctrl.ui.components.CtrlTextField
import androidx.compose.foundation.border
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Info
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Forward
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AddReaction
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Gif
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vknxworks.chatctrl.ChatCtrlApp
import com.vknxworks.chatctrl.matrix.MatrixSession
import com.vknxworks.chatctrl.matrix.MediaFiles
import com.vknxworks.chatctrl.matrix.MemberInfo
import com.vknxworks.chatctrl.matrix.SendStatus
import com.vknxworks.chatctrl.matrix.TimelineEntry
import com.vknxworks.chatctrl.matrix.UiContent
import com.vknxworks.chatctrl.matrix.previewText
import com.vknxworks.chatctrl.matrix.userMessage
import com.vknxworks.chatctrl.ui.Avatar
import com.vknxworks.chatctrl.ui.CenteredLoading
import com.vknxworks.chatctrl.ui.ConfirmDialog
import com.vknxworks.chatctrl.ui.DeepLinks
import com.vknxworks.chatctrl.ui.SettingRow
import com.vknxworks.chatctrl.ui.TextInputDialog
import com.vknxworks.chatctrl.ui.copyText
import com.vknxworks.chatctrl.ui.shareText
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.matrix.rustcomponents.sdk.Membership
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.vknxworks.chatctrl.Strings
import com.vknxworks.chatctrl.R
import com.vknxworks.chatctrl.ui.ScreenTopBar

/** "@na" at the end of the text before the cursor. Compiled once, not on every typed letter. */
private val MentionQuery = Regex("(^|\\s)@([^\\s@]*)$")

private val QuickReactions = listOf("👍", "❤️", "😂", "😮", "😢", "🙏", "🎉", "👀")

/** What the composer is doing besides a plain new message. */
private sealed interface ComposerMode {
    data object Normal : ComposerMode
    data class Reply(val item: TimelineEntry.Message) : ComposerMode
    data class Edit(val item: TimelineEntry.Message) : ComposerMode
}

private const val EDIT = "edit "
private const val REPLY = "reply "

/** Which message an edit or a reply is for, as text; empty for a new message. */
private fun ComposerMode.saved(): String = when (this) {
    // Without an id (not sent yet when the edit began) it's still an edit; its message won't be found, so nothing goes out as a new one.
    is ComposerMode.Edit -> EDIT + item.eventId.orEmpty()
    is ComposerMode.Reply -> item.eventId?.let { REPLY + it }.orEmpty()
    ComposerMode.Normal -> ""
}

/** From [saved] or a draft. The message itself may not be loaded yet, or be far back. */
private fun savedMode(saved: String, text: String): ComposerMode = when {
    saved.startsWith(EDIT) -> ComposerMode.Edit(com.vknxworks.chatctrl.matrix.standIn(saved.removePrefix(EDIT), text, own = true))
    saved.startsWith(REPLY) -> ComposerMode.Reply(com.vknxworks.chatctrl.matrix.standIn(saved.removePrefix(REPLY), "", own = false))
    else -> ComposerMode.Normal
}

private class ComposerNow(
    val text: TextFieldValue, val mode: ComposerMode, val mentions: List<String>,
    val staged: List<Uri>, val caption: String, val poll: PollDraft?, val question: TextQuestion?,
)

/** A poll being written. */
private class PollDraft {
    var question by mutableStateOf("")
    val answers = mutableStateListOf("", "")
    var disclosed by mutableStateOf(true)
}

/** A question about [item] with a text to type: the reason of a report, or a new caption. */
private class TextQuestion(val item: TimelineEntry.Message, val caption: Boolean, text: String) {
    var text by mutableStateOf(text)
}

private val openComposers = OpenComposers<ComposerNow>()

/** Signed out: what was being typed goes too. */
fun forgetOpenComposers() = openComposers.clear()

@Composable
fun RoomScreen(
    session: MatrixSession,
    roomId: String,
    threadRootId: String?,
    onBack: () -> Unit,
    onDetails: () -> Unit,
    onOpenThread: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenImage: (MediaRequest) -> Unit,
    onOpenRoom: (String) -> Unit,
    onSecurity: () -> Unit,
    onSearch: () -> Unit = {},
    focusEventId: String? = null,
    onJumpToLatest: () -> Unit = {},
) {
    val vm: RoomViewModel = viewModel(key = "room:$roomId:${threadRootId.orEmpty()}:${focusEventId.orEmpty()}") {
        RoomViewModel(session, roomId, threadRootId, focusEventId = focusEventId)
    }
    val room = vm.room
    val timeline = vm.timeline
    if (room == null || timeline == null) {
        Scaffold(modifier = Modifier.pulseBackground(), topBar = { ScreenTopBar(stringResource(R.string.room_2), onBack = onBack) }, containerColor = androidx.compose.ui.graphics.Color.Transparent, contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground) { pad ->
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.this_room_isn_t_available_yet_it_may), modifier = Modifier.padding(32.dp))
            }
        }
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val header by room.header.collectAsStateWithLifecycle()
    val busyRooms by com.vknxworks.chatctrl.matrix.Joining.busy.collectAsStateWithLifecycle()
    val typing by room.typing.collectAsStateWithLifecycle()
    val permissions by room.permissions.collectAsStateWithLifecycle()
    val members by room.members.collectAsStateWithLifecycle()
    val entries by timeline.entries.collectAsStateWithLifecycle()
    val paginating by timeline.paginating.collectAsStateWithLifecycle()
    val atStart by timeline.atStart.collectAsStateWithLifecycle()
    val timelineError by timeline.error.collectAsStateWithLifecycle()
    val roomError by room.error.collectAsStateWithLifecycle()
    val sendOnEnter by ChatCtrlApp.graph.prefs.sendOnEnter.collectAsStateWithLifecycle()
    val showState by ChatCtrlApp.graph.prefs.showStateEvents.collectAsStateWithLifecycle()
    val verification by session.verification.collectAsStateWithLifecycle()
    val recovery by session.recovery.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    val bubbleStyle by ChatCtrlApp.graph.prefs.bubbleStyle.collectAsStateWithLifecycle()
    val chatAvatars by ChatCtrlApp.graph.prefs.chatAvatars.collectAsStateWithLifecycle()
    val doubleTapReaction by ChatCtrlApp.graph.prefs.doubleTapReaction.collectAsStateWithLifecycle()
    val showReadReceipts by ChatCtrlApp.graph.prefs.showReadReceipts.collectAsStateWithLifecycle()
    var receiptsFor by remember { mutableStateOf<TimelineEntry.Message?>(null) }
    val haze = remember { HazeState() }
    val density = LocalDensity.current
    var islandHeight by remember { mutableStateOf(88.dp) }
    var composer by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    var mode by remember { mutableStateOf<ComposerMode>(ComposerMode.Normal) }
    /** What the text in the box belongs to, for when Android brings that text back: see [ComposerMode.saved]. Null: not known. */
    var belongsTo by rememberSaveable { mutableStateOf<String?>(null) }
    // Replying (by swipe or from the menu) puts the cursor in the message box and opens the keyboard.
    val composerFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(mode) { if (mode is ComposerMode.Reply) runCatching { composerFocus.requestFocus() } }
    val mentions = remember { mutableStateListOf<String>() }
    var sheetFor by remember { mutableStateOf<TimelineEntry.Message?>(null) }
    var deleting by remember { mutableStateOf<TimelineEntry.Message?>(null) }
    var question by remember { mutableStateOf<TextQuestion?>(null) }
    var source by remember { mutableStateOf<String?>(null) }
    var attachMenu by remember { mutableStateOf(false) }
    var newPoll by remember { mutableStateOf<PollDraft?>(null) }
    var pickingLocation by remember { mutableStateOf(false) }
    var viewingLocation by remember { mutableStateOf<UiContent.Location?>(null) }
    /** The timeline row of the location on the map, so a live location's map follows its new positions. */
    var viewingLocationKey by remember { mutableStateOf<String?>(null) }
    /** Files picked or shared in one go, waiting in the staging dialog to be checked and sent (in this order). */
    var staged by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var caption by remember { mutableStateOf("") }
    var pickingSticker by remember { mutableStateOf(false) }
    val stickers = remember { com.vknxworks.chatctrl.matrix.StickerService(session) }
    var suspiciousLink by remember { mutableStateOf<Pair<String, String>?>(null) }
    var highlighted by remember { mutableStateOf<String?>(null) }
    var emojiPickerFor by remember { mutableStateOf<TimelineEntry.Message?>(null) }
    var forwarding by remember { mutableStateOf<TimelineEntry.Message?>(null) }
    var forwardTarget by remember { mutableStateOf<Pair<TimelineEntry.Message, com.vknxworks.chatctrl.matrix.RoomSummary>?>(null) }
    // Quick reactions: what you used recently first, then the defaults.
    var recentEmojis by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(sheetFor != null) { if (sheetFor != null) recentEmojis = timeline.recentEmojis() }
    val quickReactions = remember(recentEmojis) { (recentEmojis + QuickReactions).distinct().take(QuickReactions.size) }
    val recorder = remember { VoiceRecorder(context) }
    var recording by remember { mutableStateOf(false) }
    val levels by recorder.levels.collectAsStateWithLifecycle()
    val elapsed by recorder.elapsed.collectAsStateWithLifecycle()
    DisposableEffect(Unit) { onDispose { recorder.cancel(); AudioPlayer.stop() } }
    // Turning the phone moves the chat to another page, and a recording ends with its page: the screen stays as it is until it's done.
    DisposableEffect(recording) {
        val activity = context.findActivity().takeIf { recording }
        val before = activity?.requestedOrientation
        activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LOCKED
        onDispose { if (before != null) activity.requestedOrientation = before }
    }
    val linkPreviews by ChatCtrlApp.graph.prefs.linkPreviews.collectAsStateWithLifecycle()
    val linkPreviewsE2ee by ChatCtrlApp.graph.prefs.linkPreviewsEncrypted.collectAsStateWithLifecycle()
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) recording = recorder.start()
        else scope.launch { snackbar.showSnackbar(Strings.str(R.string.allow_the_microphone_to_record_voice)) }
    }

    LaunchedEffect(timelineError) { timelineError?.let { snackbar.showSnackbar(it); timeline.clearError() } }
    LaunchedEffect(roomError) { roomError?.let { snackbar.showSnackbar(it); room.clearError() } }
    LaunchedEffect(Unit) { room.loadMembers() }

    // Push notifications for this chat stay quiet while it's on screen.
    DisposableEffect(roomId) {
        OpenRoom.id = roomId
        PushNotifications.forget(roomId)
        onDispose { if (OpenRoom.id == roomId) OpenRoom.id = null }
    }

    // Drafts: restore what was typed last time, keep saving while typing, and save once more on leaving.
    var draftLoaded by remember { mutableStateOf(false) }
    val page = remember { Any() }
    val composerKey = "${session.userId} $roomId ${threadRootId.orEmpty()}"
    LaunchedEffect(Unit) {
        val before = if (focusEventId == null) openComposers.take(composerKey, page) else null
        // Not empty when Android brought it back, after the app lock or a new start. What it belongs to is in belongsTo.
        val kept = composer.text
        if (before != null) {
            if (newPoll == null) newPoll = before.poll
            if (question == null) question = before.question
        }
        if (before != null && (kept.isEmpty() || kept == before.text.text)) {
            composer = before.text
            mode = before.mode
            mentions.clear()
            mentions.addAll(before.mentions)
            staged = before.staged
            caption = before.caption
        } else if (kept.isNotEmpty() && belongsTo != null) {
            mode = savedMode(belongsTo.orEmpty(), kept)
        } else if (focusEventId == null) {
            // Until this is read the box takes no typing and Send does nothing (see draftLoaded): the text could be an edit,
            // which must never go out as a new message. If the draft can't be read (the library fails, or doesn't answer in
            // time), there is nothing to bring back but a text from an older version, and that stays as a new message.
            kotlinx.coroutines.withTimeoutOrNull(3_000) { room.loadDraft(threadRootId) }?.let { d ->
                if (kept.isEmpty()) composer = TextFieldValue(d.plainText, TextRange(d.plainText.length))
                // The message itself may not be loaded yet, or be far back.
                when (val type = d.draftType) {
                    is org.matrix.rustcomponents.sdk.ComposerDraftType.Edit -> mode = savedMode(EDIT + type.eventId, composer.text)
                    is org.matrix.rustcomponents.sdk.ComposerDraftType.Reply -> mode = savedMode(REPLY + type.eventId, "")
                    else -> Unit
                }
            }
        }
        draftLoaded = true
    }
    // A refused edit comes back into the message box, once that is free: what is being typed there now goes first.
    val refusedEdit = timeline.refusedEdits.collectAsStateWithLifecycle().value.firstOrNull()
    // Not on a page around a search result: no draft is saved there, so the text would be lost with the page.
    val boxFree = focusEventId == null && draftLoaded && composer.text.isEmpty() && mode == ComposerMode.Normal && staged.isEmpty()
    LaunchedEffect(refusedEdit, boxFree) {
        val edit = refusedEdit ?: return@LaunchedEffect
        if (!boxFree) return@LaunchedEffect
        if (edit.queued) return@LaunchedEffect timeline.takeBack(edit)
        composer = TextFieldValue(edit.text, TextRange(edit.text.length))
        mentions.clear()
        mentions.addAll(edit.mentions)
        mode = ComposerMode.Edit(edit.item)
        timeline.isBack(edit)
    }
    androidx.compose.runtime.SideEffect {
        if (draftLoaded) belongsTo = mode.saved()
        if (draftLoaded && focusEventId == null) openComposers.shows(composerKey, page, ComposerNow(composer, mode, mentions.toList(), staged, caption, newPoll, question))
    }
    // The message a draft belongs to, once it is loaded.
    LaunchedEffect(mode, entries) {
        val waiting = when (val m = mode) { is ComposerMode.Edit -> m.item; is ComposerMode.Reply -> m.item; ComposerMode.Normal -> null }
        if (waiting == null) return@LaunchedEffect
        // Sent meanwhile: now it has an id.
        if (waiting.eventId == null) {
            (entries.firstOrNull { it.key == waiting.key } as? TimelineEntry.Message)?.takeIf { it.eventId != null }?.let {
                mode = if (mode is ComposerMode.Edit) ComposerMode.Edit(it) else ComposerMode.Reply(it)
            }
        }
        if (!waiting.isStandIn) return@LaunchedEffect
        (entries.firstOrNull { it is TimelineEntry.Message && it.eventId == waiting.eventId } as? TimelineEntry.Message)?.let {
            mode = if (mode is ComposerMode.Edit) ComposerMode.Edit(it) else ComposerMode.Reply(it)
        }
    }
    LaunchedEffect(composer.text, mode) {
        if (!draftLoaded || focusEventId != null) return@LaunchedEffect
        kotlinx.coroutines.delay(800)
        room.saveDraft(composer.text, (mode as? ComposerMode.Reply)?.item?.eventId, (mode as? ComposerMode.Edit)?.item?.eventId, threadRootId)
    }
    val latestComposer by androidx.compose.runtime.rememberUpdatedState(composer.text)
    val latestMode by androidx.compose.runtime.rememberUpdatedState(mode)
    DisposableEffect(Unit) {
        onDispose {
            if (draftLoaded && focusEventId == null && openComposers.left(composerKey, page, com.vknxworks.chatctrl.ui.lock.lockCovering(ChatCtrlApp.graph.lock.legacyPinSet, ChatCtrlApp.graph.vault))) {
                room.saveDraft(latestComposer, (latestMode as? ComposerMode.Reply)?.item?.eventId, (latestMode as? ComposerMode.Edit)?.item?.eventId, threadRootId)
            }
        }
    }

    // Something shared from another app waits here for the user to send it.
    LaunchedEffect(Unit) {
        DeepLinks.takeShare()?.let { shared ->
            val files = shared.uris.filter { com.vknxworks.chatctrl.ui.isForeignContentUri(context, it) }
            if (files.isNotEmpty()) staged = files
            shared.text?.let {
                // Under what was typed here before. An edit isn't mixed with it.
                androidx.compose.runtime.snapshotFlow { draftLoaded }.first { loaded -> loaded }
                val typed = if (mode is ComposerMode.Edit) "" else composer.text
                if (mode is ComposerMode.Edit) mode = ComposerMode.Normal
                val text = if (typed.isBlank()) it else typed.trimEnd() + "\n" + it
                composer = TextFieldValue(text, TextRange(text.length))
            }
            if (shared.leftOut > 0) {
                snackbar.showSnackbar(Strings.plural(R.plurals.staging_left_out, shared.leftOut, shared.leftOut, com.vknxworks.chatctrl.ui.MAX_FILES_AT_ONCE))
            }
        }
    }

    val visible = remember(entries, showState) {
        entries.filter { e -> e !is TimelineEntry.Hidden && (showState || !(e is TimelineEntry.Message && e.isStateLike)) }.asReversed()
    }
    val listState = rememberLazyListState()

    // Mark read when the newest message is on screen.
    val atBottom by remember { derivedStateOf { listState.firstVisibleItemIndex <= 1 } }

    // Follow new messages while the newest one is in view; stop following once the user scrolls up.
    // Only scrolling changes this, so a message arriving (which shifts the list) doesn't count as scrolling away.
    var followLatest by remember { mutableStateOf(true) }
    var unseenBelow by remember { mutableStateOf(0) }
    LaunchedEffect(listState) {
        snapshotFlow { Triple(listState.isScrollInProgress, listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) }
            .collect { (scrolling, index, offset) ->
                if (scrolling) followLatest = index == 0 && offset < 120
                if (index == 0 && offset < 120) unseenBelow = 0
            }
    }
    val newestKey = visible.firstOrNull()?.key
    LaunchedEffect(newestKey) {
        if (newestKey == null) return@LaunchedEffect
        if (followLatest) listState.animateScrollToItem(0) else unseenBelow++
    }
    LaunchedEffect(atBottom, entries.size) {
        timeline.seenLatest = atBottom && entries.isNotEmpty()
        if (atBottom && entries.isNotEmpty()) timeline.markAsRead()
    }
    // Read to the end and leaving the app: move the "new messages" line now (leaving the chat does it too).
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, timeline) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_STOP && timeline.seenLatest) timeline.markFullyRead()
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    // Load older messages when scrolled near the top.
    // In a timeline opened at a search result: load newer messages at the bottom, and start on that message.
    LaunchedEffect(atBottom, entries.size) { if (focusEventId != null && atBottom) timeline.paginateForward() }
    var focusedOnce by remember { mutableStateOf(false) }
    LaunchedEffect(visible.size) {
        if (focusEventId != null && !focusedOnce) {
            val i = visible.indexOfFirst { it is TimelineEntry.Message && it.eventId == focusEventId }
            if (i >= 0) {
                focusedOnce = true
                followLatest = false
                listState.scrollToItem(i)
                highlighted = focusEventId
                kotlinx.coroutines.delay(2000)
                highlighted = null
            }
        }
    }

    val nearTop by remember { derivedStateOf { (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= visible.size - 8 } }
    LaunchedEffect(nearTop, visible.size) { if (nearTop && !atStart) timeline.paginateBack() }

    // Jump to a replied-to message if it's loaded.
    fun jumpTo(eventId: String) {
        val index = visible.indexOfFirst { it is TimelineEntry.Message && it.eventId == eventId }
        if (index >= 0) {
            scope.launch { listState.animateScrollToItem(index); highlighted = eventId; kotlinx.coroutines.delay(1500); highlighted = null }
        } else {
            scope.launch { snackbar.showSnackbar(Strings.str(R.string.that_message_isn_t_loaded_scroll_up)) }
        }
    }

    // Picked files (one or several) go to the staging dialog; several are sent one after the other, in this order.
    fun picked(uris: List<Uri>) {
        val (files, leftOut) = com.vknxworks.chatctrl.matrix.AttachmentPlan.take(uris, com.vknxworks.chatctrl.ui.MAX_FILES_AT_ONCE)
        if (files.isNotEmpty()) staged = files
        if (leftOut > 0) scope.launch {
            snackbar.showSnackbar(Strings.plural(R.plurals.staging_left_out, leftOut, leftOut, com.vknxworks.chatctrl.ui.MAX_FILES_AT_ONCE))
        }
    }
    val maxUploadSize by androidx.compose.runtime.produceState<Long?>(null) { value = timeline.maxUploadSize() }
    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(com.vknxworks.chatctrl.ui.MAX_FILES_AT_ONCE)) { uris -> picked(uris) }
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> picked(uris) }
    // Only GIFs from the phone's pictures; they are sent as they are, so they stay animated.
    val pickGif = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(com.vknxworks.chatctrl.ui.MAX_FILES_AT_ONCE)) { uris -> picked(uris) }

    val egg = rememberEgg()
    var loadingEdited by remember { mutableStateOf(false) }
    var editLoaded by remember { mutableStateOf<TimelineEntry.Message?>(null) }
    fun loadThenSend(eventId: String) {
        if (loadingEdited) return
        loadingEdited = true
        scope.launch {
            launch { snackbar.showSnackbar(Strings.str(R.string.loading)) }
            runCatching { timeline.loadBackTo(eventId) ?: throw com.vknxworks.chatctrl.matrix.EditNotLoadedException() }
                .onSuccess { loadingEdited = false; editLoaded = it }
                .onFailure {
                    if (it is kotlinx.coroutines.CancellationException) throw it
                    loadingEdited = false
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar(it.userMessage())
                }
        }
    }
    fun send() {
        if (!draftLoaded) return
        // Easter eggs, as in Element: /shrug and /tableflip put their face in front of the message.
        val raw = composer.text.trim()
        val text = when {
            raw == "/shrug" || raw.startsWith("/shrug ") -> "¯\\_(ツ)_/¯ " + raw.removePrefix("/shrug").trim()
            raw == "/tableflip" || raw.startsWith("/tableflip ") -> "(╯°□°)╯︵ ┻━┻ " + raw.removePrefix("/tableflip").trim()
            else -> raw
        }.trim()
        if (raw.startsWith("/tableflip")) egg.fire(null, EggKind.Confetti)
        if (text.isEmpty()) return
        // The message of an edit from a draft can be far back. The text stays in the box, as an edit, until it's loaded:
        // so it is still there when the chat is left, the phone turns, or the connection goes away meanwhile.
        (mode as? ComposerMode.Edit)?.item?.takeIf { it.isStandIn }?.let { return loadThenSend(it.eventId.orEmpty()) }
        val usedMentions = mentions.filter { id -> composer.text.contains(id) }
        when (val m = mode) {
            is ComposerMode.Edit -> timeline.edit(m.item, text, usedMentions)
            is ComposerMode.Reply -> timeline.send(text, m.item.eventId, usedMentions)
            ComposerMode.Normal -> if (text.startsWith("/me ")) timeline.send(text.removePrefix("/me "), null, usedMentions, emote = true)
            else timeline.send(text, null, usedMentions)
        }
        composer = TextFieldValue("")
        mentions.clear()
        mode = ComposerMode.Normal
        room.onComposerChanged("")
        followLatest = true
        scope.launch { listState.animateScrollToItem(0) }
    }

    // Loaded: goes out now, if the box still holds that edit.
    LaunchedEffect(editLoaded) {
        val item = editLoaded ?: return@LaunchedEffect
        editLoaded = null
        if ((mode as? ComposerMode.Edit)?.item?.eventId != item.eventId) return@LaunchedEffect
        mode = ComposerMode.Edit(item)
        send()
    }

    val pollsBusy by timeline.pollsBusy.collectAsStateWithLifecycle()
    val actions = run {
        MessageActions(
            onLongPress = { sheetFor = it },
            onReact = { item, key -> timeline.toggleReaction(item, key) },
            onOpenMedia = { item -> openMedia(context, session, item, onOpenImage, scope, snackbar, onOpenLocation = { viewingLocation = it; viewingLocationKey = item.key }) },
            onOpenUser = onOpenUser,
            onOpenThread = { item -> item.eventId?.let(onOpenThread) },
            onJumpToReply = { jumpTo(it) },
            onVote = { item, answer -> item.eventId?.let { timeline.vote(it, answer) } },
            pollsBusy = pollsBusy,
            onRetry = { timeline.retry(it) },
            deviceUnverified = verification == org.matrix.rustcomponents.sdk.VerificationState.UNVERIFIED,
            recoveryIncomplete = recovery == org.matrix.rustcomponents.sdk.RecoveryState.INCOMPLETE,
            onFixDecryption = onSecurity,
            onToggleAudio = { item ->
                (item.content as? UiContent.Audio)?.let { a -> AudioPlayer.toggle(context, session, item.key, a.sourceJson, a.filename, a.mime) }
            },
            loadPreview = if (linkPreviews && (header?.isEncrypted != true || linkPreviewsE2ee)) {
                { url -> com.vknxworks.chatctrl.matrix.LinkPreviews.load(session, url) }
            } else null,
            onOpenLink = { com.vknxworks.chatctrl.ui.openUrl(context, it) },
            onSuspiciousLink = { url, shown -> suspiciousLink = url to shown },
            doubleTapReaction = doubleTapReaction.ifBlank { null },
            showReceipts = showReadReceipts,
            member = { id -> members.firstOrNull { it.userId == id } },
            onShowReceipts = { receiptsFor = it },
            onSwipeReply = if (permissions.canSend && header?.membership == Membership.JOINED) { item -> mode = ComposerMode.Reply(item) } else null,
        )
    }

    val isDm = header?.isDm == true
    val membership = header?.membership
    val startCall = com.vknxworks.chatctrl.call.rememberCallStarter(session)

    Scaffold(
        modifier = Modifier.pulseBackground(),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            // On its side with the keyboard open there is room for the message you type or for the title, not for both.
            if (com.vknxworks.chatctrl.ui.keyboardOnItsSide()) Spacer(Modifier.statusBarsPadding())
            else CtrlSubBar(
                onBack = onBack,
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(enabled = threadRootId == null, onClick = onDetails),
                    ) {
                        Avatar(header?.name ?: "", header?.avatarUrl, header?.dmUserId ?: roomId, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                if (threadRootId != null) stringResource(R.string.thread) else header?.name ?: "",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val subtitle = when {
                                typing.isNotEmpty() -> typing.joinToString(limit = 2, truncated = Strings.str(R.string.typing_others)).let { if (typing.size == 1) Strings.str(R.string.typing_one, it) else Strings.str(R.string.typing_many, it) }
                                threadRootId != null -> header?.name
                                isDm -> if (header?.isEncrypted == true) Strings.str(R.string.encrypted_chat) else null
                                else -> header?.joinedMembers?.let { Strings.plural(R.plurals.members_count, it.toInt(), it) }
                            }
                            subtitle?.let {
                                Text(
                                    it,
                                    style = CtrlType.Meta,
                                    color = if (typing.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (threadRootId == null && membership == org.matrix.rustcomponents.sdk.Membership.JOINED) {
                        com.vknxworks.chatctrl.call.CallButtons(isDm) { audio -> startCall(roomId, audio) }
                    }
                    IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, stringResource(R.string.search_messages), Modifier.size(22.dp)) }
                    if (threadRootId == null) IconButton(onClick = onDetails) { Icon(Icons.Outlined.Info, stringResource(R.string.room_info), Modifier.size(22.dp)) }
                },
            )
        },
        contentWindowInsets = WindowInsets(0),
        containerColor = androidx.compose.ui.graphics.Color.Transparent, contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            if (entries.isEmpty() && !atStart) {
                CenteredLoading()
            }
            CompositionLocalProvider(LocalBubbleStyle provides bubbleStyle, LocalChatAvatars provides chatAvatars) {
                LazyColumn(
                    state = listState,
                    reverseLayout = true,
                    modifier = Modifier.fillMaxSize().hazeSource(haze),
                    // Messages scroll on under the floating composer, so leave room for it at the bottom.
                    contentPadding = PaddingValues(top = 8.dp, bottom = islandHeight + 8.dp),
                ) {
                    itemsIndexed(visible, key = { _, e -> e.key }, contentType = { _, e -> e::class.simpleName }) { index, entry ->
                        when (entry) {
                            is TimelineEntry.Day -> DayDivider(entry.timestamp)
                            is TimelineEntry.ReadMarker -> if (index > 0) ReadMarkerLine()
                            is TimelineEntry.Start -> RoomStart(header?.name, isDm, header?.isEncrypted == true)
                            is TimelineEntry.Hidden -> Unit
                            is TimelineEntry.Message -> {
                                val older = visible.getOrNull(index + 1)
                                val showSender = older !is TimelineEntry.Message || older.sender != entry.sender || older.isStateLike ||
                                    entry.timestamp - older.timestamp > 5 * 60_000
                                // The list is reversed, so the next (newer) message sits at index - 1.
                                val newer = visible.getOrNull(index - 1)
                                val lastInGroup = newer !is TimelineEntry.Message || newer.sender != entry.sender || newer.isStateLike ||
                                    newer.timestamp - entry.timestamp > 5 * 60_000
                                MessageRow(
                                    entry, showSender, isDm, actions,
                                    highlighted = highlighted != null && highlighted == entry.eventId,
                                    lastInGroup = lastInGroup,
                                )
                            }
                        }
                    }
                    if (paginating && !atStart) {
                        item("paginating") {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                            }
                        }
                    }
                }
            }
            if (threadRootId == null && header?.hasCall == true && membership == org.matrix.rustcomponents.sdk.Membership.JOINED) {
                com.vknxworks.chatctrl.call.CallBanner(
                    roomId, header?.callMembers ?: 0, isDm,
                    Modifier.align(Alignment.TopCenter),
                ) { audio -> startCall(roomId, audio) }
            }
            header?.successorRoomId?.let { successor ->
                CtrlCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).align(Alignment.TopCenter),
                    padding = PaddingValues(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.this_room_has_been_upgraded), Modifier.weight(1f))
                        TextButton(onClick = { onOpenRoom(successor) }) { Text(stringResource(R.string.go_to_new_room)) }
                    }
                }
            }
            if (focusEventId != null) {
                CtrlCard(
                    modifier = Modifier.align(Alignment.TopCenter).padding(8.dp),
                    padding = PaddingValues(start = 14.dp, end = 4.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.viewing_earlier_messages), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = onJumpToLatest) { Text(stringResource(R.string.jump_to_latest)) }
                    }
                }
            }
            if (!atBottom || focusEventId != null) {
                BadgedBox(
                    badge = { if (unseenBelow > 0) Badge { Text(if (unseenBelow > 99) "99+" else "$unseenBelow") } },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = islandHeight + 12.dp),
                ) {
                    SmallFloatingActionButton(
                        shape = CtrlShapes.Square,
                        containerColor = CtrlColors.Surface,
                        contentColor = CtrlColors.Text,
                        elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                        modifier = Modifier.border(1.dp, CtrlColors.ControlBorder, CtrlShapes.Square),
                        onClick = {
                        if (focusEventId != null) {
                            onJumpToLatest()
                        } else {
                            followLatest = true
                            unseenBelow = 0
                            scope.launch { listState.animateScrollToItem(0) }
                        }
                    }) { Icon(Icons.Outlined.KeyboardArrowDown, stringResource(R.string.jump_to_latest)) }
                }
            }
            // The composer island floats above the messages, the navigation bar and the keyboard.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { islandHeight = with(density) { it.height.toDp() } }
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp, top = 6.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val held = header?.held == true && membership == Membership.JOINED
                val voiceKey = com.vknxworks.chatctrl.matrix.UnsentVoice.key(roomId, threadRootId)
                val unsentVoice by com.vknxworks.chatctrl.matrix.UnsentVoice.clips.collectAsStateWithLifecycle()
                val unsent = unsentVoice[voiceKey].orEmpty()
                // The message field keeps its place: with large text on a phone on its side these took all of it.
                if (held || unsent.isNotEmpty()) Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (held) HoldCard()
                    unsent.forEach { clip ->
                        CtrlCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) {
                            val words = @Composable { m: Modifier ->
                                Text(stringResource(if (clip.unsure) R.string.voice_unsure else R.string.voice_not_sent, clip.durationMs / 60_000, clip.durationMs / 1000 % 60), m)
                            }
                            val buttons = @Composable {
                                TextButton(onClick = { com.vknxworks.chatctrl.matrix.UnsentVoice.delete(voiceKey, clip) }) { Text(stringResource(R.string.earlier_delete_confirm)) }
                                TextButton(onClick = { timeline.sendVoice(clip) }) { Text(stringResource(R.string.lock_try_again)) }
                            }
                            // With large text the two buttons leave the words no room beside them.
                            if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f) {
                                words(Modifier.fillMaxWidth().padding(top = 8.dp, end = 12.dp))
                                androidx.compose.foundation.layout.FlowRow { buttons() }
                            } else Row(verticalAlignment = Alignment.CenterVertically) { words(Modifier.weight(1f)); buttons() }
                        }
                    }
                }
                when {
                    membership == Membership.INVITED -> InviteBar(header?.inviterName, haze, busy = roomId in busyRooms, onAccept = { room.join() }, onDecline = { room.leave(onBack) })
                    membership == Membership.LEFT || membership == Membership.BANNED -> {
                        IslandNote(if (membership == Membership.BANNED) stringResource(R.string.you_were_banned_from_this_room) else stringResource(R.string.you_left_this_room), haze)
                    }
                    !permissions.canSend -> IslandNote(stringResource(R.string.you_don_t_have_permission_to_post), haze)
                    else -> Composer(
                        haze = haze,
                        focusRequester = composerFocus,
                        value = composer,
                        onValueChange = {
                            if (draftLoaded) {
                                composer = it
                                room.onComposerChanged(it.text)
                            }
                        },
                        mode = mode,
                        onCancelMode = {
                            if (mode is ComposerMode.Edit) composer = TextFieldValue("")
                            mode = ComposerMode.Normal
                        },
                        members = members,
                        onMention = { member ->
                            val text = composer.text
                            val cursor = composer.selection.start
                            val at = text.lastIndexOf('@', (cursor - 1).coerceAtLeast(0))
                            if (at >= 0) {
                                val link = "[${member.name}](https://matrix.to/#/${member.userId}) "
                                val newText = text.substring(0, at) + link + text.substring(cursor)
                                composer = TextFieldValue(newText, TextRange(at + link.length))
                                mentions += member.userId
                            }
                        },
                        sendOnEnter = sendOnEnter,
                        onSend = { send() },
                        onAttach = { attachMenu = true },
                        attachMenu = attachMenu,
                        onDismissAttach = { attachMenu = false },
                        onPickMedia = { attachMenu = false; com.vknxworks.chatctrl.ui.lock.AppLock.expectReturn(); pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                        onPickFile = { attachMenu = false; com.vknxworks.chatctrl.ui.lock.AppLock.expectReturn(); pickFile.launch(arrayOf("*/*")) },
                        onSticker = { attachMenu = false; pickingSticker = true },
                        onGif = {
                            attachMenu = false
                            com.vknxworks.chatctrl.ui.lock.AppLock.expectReturn()
                            pickGif.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.SingleMimeType("image/gif")))
                        },
                        onPoll = { attachMenu = false; newPoll = PollDraft() },
                        onLocation = { attachMenu = false; pickingLocation = true },
                        recording = recording,
                        // Read inside the recording bar only, so a new level sample redraws that bar, not the whole chat.
                        levels = { levels },
                        elapsed = { elapsed },
                        onMic = {
                            if (context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                recording = recorder.start()
                                if (!recording) scope.launch { snackbar.showSnackbar(Strings.str(R.string.couldn_t_start_the_microphone)) }
                            } else { com.vknxworks.chatctrl.ui.lock.AppLock.expectReturn(); micPermission.launch(android.Manifest.permission.RECORD_AUDIO) }
                        },
                        onCancelRecording = { recorder.cancel(); recording = false },
                        onSendRecording = {
                            recording = false
                            val clip = recorder.stop()
                            if (clip == null) scope.launch { snackbar.showSnackbar(Strings.str(R.string.too_short_hold_on_a_little_longer)) }
                            else {
                                timeline.sendVoice(com.vknxworks.chatctrl.matrix.UnsentVoice.Clip(clip.file, clip.durationMs, clip.waveform, (mode as? ComposerMode.Reply)?.item?.eventId))
                                mode = ComposerMode.Normal
                                followLatest = true
                            }
                        },
                    )
                }
            }
            }
        }
    }

    // Long-press actions.
    sheetFor?.let { item ->
        CtrlSheet(onDismissRequest = { sheetFor = null }) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (item.eventId != null && item.content !is UiContent.Redacted) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        items(quickReactions) { emoji ->
                            val mine = item.reactions.any { it.key == emoji && it.mine }
                            Box(
                                Modifier.size(48.dp).clip(CtrlShapes.Control)
                                    .background(if (mine) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                    .clickable { timeline.toggleReaction(item, emoji); sheetFor = null },
                                contentAlignment = Alignment.Center,
                            ) { Text(emoji, fontSize = 26.sp) }
                        }
                        item {
                            Box(
                                Modifier.size(48.dp).clip(CtrlShapes.Control).clickable { emojiPickerFor = item; sheetFor = null },
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Outlined.AddReaction, stringResource(R.string.more_reactions)) }
                        }
                    }
                    HorizontalDivider()
                }
                if (item.status == SendStatus.FAILED) {
                    SettingRow(Icons.Outlined.Refresh, stringResource(R.string.retry_sending)) { timeline.retry(item); sheetFor = null }
                    val failedCount = entries.count { it is TimelineEntry.Message && it.status == SendStatus.FAILED }
                    if (failedCount > 1) {
                        SettingRow(Icons.Outlined.Refresh, stringResource(R.string.retry_all_failed, failedCount)) { timeline.retryAll(); sheetFor = null }
                    }
                    item.sendError?.takeIf { it.isNotBlank() }?.let { reason ->
                        SettingRow(Icons.Outlined.ContentCopy, stringResource(R.string.copy_send_error)) {
                            copyText(context, Strings.str(R.string.send_error_label), reason, sensitive = true)
                            sheetFor = null
                            scope.launch { snackbar.showSnackbar(Strings.str(R.string.send_error_copied)) }
                        }
                    }
                    SettingRow(Icons.Outlined.Close, stringResource(R.string.cancel_sending)) { timeline.cancelSend(item); sheetFor = null }
                }
                if (item.status == SendStatus.SENDING && item.eventId == null && header?.held == true) {
                    SettingRow(Icons.Outlined.Close, stringResource(R.string.cancel_sending)) { timeline.cancelWaiting(item); sheetFor = null }
                }
                if (item.canReply && item.eventId != null) {
                    SettingRow(Icons.AutoMirrored.Outlined.Reply, stringResource(R.string.reply)) { mode = ComposerMode.Reply(item); sheetFor = null }
                    if (threadRootId == null) {
                        SettingRow(Icons.Outlined.Forum, stringResource(R.string.reply_in_thread)) { onOpenThread(item.eventId); sheetFor = null }
                    }
                }
                if (item.isOwn && item.isEditable && item.content is UiContent.Text) {
                    SettingRow(Icons.Outlined.Edit, stringResource(R.string.edit)) {
                        val body = (item.content as UiContent.Text).body
                        composer = TextFieldValue(body, TextRange(body.length))
                        mode = ComposerMode.Edit(item)
                        sheetFor = null
                    }
                }
                if (item.isOwn && item.isEditable && (item.content is UiContent.Image || item.content is UiContent.Video || item.content is UiContent.File)) {
                    SettingRow(Icons.Outlined.Edit, stringResource(R.string.edit_caption)) {
                        val now = when (val c = item.content) { is UiContent.Image -> c.caption; is UiContent.Video -> c.caption; is UiContent.File -> c.caption; else -> null }
                        question = TextQuestion(item, caption = true, now.orEmpty())
                        sheetFor = null
                    }
                }
                val copyable = when (val c = item.content) {
                    is UiContent.Text -> c.body
                    is UiContent.Image -> c.caption
                    is UiContent.File -> c.caption
                    else -> null
                }
                copyable?.takeIf { it.isNotBlank() }?.let { text ->
                    SettingRow(Icons.Outlined.ContentCopy, stringResource(R.string.copy_text)) { copyText(context, Strings.str(R.string.message), text, sensitive = true); sheetFor = null }
                }
                (item.content as? UiContent.Image)?.takeIf { it.isSticker }?.let { sticker ->
                    // Only pictures that sit on the server unencrypted can be pointed at from a pack.
                    val url = remember(sticker.sourceJson) { plainMxcUrl(sticker.sourceJson) }
                    if (url != null) {
                        SettingRow(Icons.Outlined.EmojiEmotions, stringResource(R.string.stickers_add_to_mine)) {
                            sheetFor = null
                            scope.launch {
                                runCatching { stickers.addToMine(url, sticker.filename, sticker.width, sticker.height, sticker.mime) }
                                    .onSuccess { snackbar.showSnackbar(Strings.str(R.string.stickers_added)) }
                                    .onFailure { snackbar.showSnackbar(it.userMessage().ifBlank { Strings.str(R.string.stickers_add_failed) }) }
                            }
                        }
                    }
                }
                if (item.eventId != null && item.status == SendStatus.SENT && item.content.canForward()) {
                    SettingRow(Icons.AutoMirrored.Outlined.Forward, stringResource(R.string.forward)) { forwarding = item; sheetFor = null }
                }
                if (item.content is UiContent.Image || item.content is UiContent.Video || item.content is UiContent.File || item.content is UiContent.Audio) {
                    SettingRow(Icons.Outlined.Download, stringResource(R.string.save_to_downloads)) {
                        sheetFor = null
                        scope.launch { saveMedia(context, session, item, snackbar) }
                    }
                    SettingRow(Icons.Outlined.Share, stringResource(R.string.share)) {
                        sheetFor = null
                        scope.launch { shareMedia(context, session, item, snackbar) }
                    }
                }
                if (item.eventId != null) {
                    SettingRow(Icons.Outlined.Link, stringResource(R.string.copy_link)) {
                        sheetFor = null
                        scope.launch { room.eventPermalink(item.eventId)?.let { copyText(context, Strings.str(R.string.link), it); snackbar.showSnackbar(Strings.str(R.string.link_copied)) } }
                    }
                    if (permissions.canPin) {
                        val pinned = header?.pinnedEventIds?.contains(item.eventId) == true
                        SettingRow(Icons.Outlined.PushPin, if (pinned) stringResource(R.string.unpin) else stringResource(R.string.pin)) { timeline.pin(item.eventId, !pinned); sheetFor = null }
                    }
                    if (item.content is UiContent.Poll && item.isOwn && !(item.content as UiContent.Poll).ended) {
                        SettingRow(Icons.Outlined.Stop, stringResource(R.string.end_poll)) { timeline.endPoll(item.eventId); sheetFor = null }
                    }
                    SettingRow(Icons.Outlined.Code, stringResource(R.string.view_source)) {
                        sheetFor = null
                        scope.launch { source = timeline.source(item.eventId) ?: Strings.str(R.string.source_isn_t_available_for_this) }
                    }
                    if (!item.isOwn) {
                        SettingRow(Icons.Outlined.Flag, stringResource(R.string.report)) { question = TextQuestion(item, caption = false, ""); sheetFor = null }
                    }
                }
                if (item.content !is UiContent.Redacted && item.eventId != null && (item.isOwn || permissions.canRedactOthers)) {
                    SettingRow(Icons.Outlined.Delete, stringResource(R.string.remove), tint = MaterialTheme.colorScheme.error, titleColor = MaterialTheme.colorScheme.error) {
                        deleting = item; sheetFor = null
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    receiptsFor?.let { item ->
        CtrlSheet(onDismissRequest = { receiptsFor = null }) {
            Text(
                stringResource(R.string.read_receipts),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
            )
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                items(item.receipts, key = { it.userId }) { r ->
                    val m = members.firstOrNull { it.userId == r.userId }
                    Row(
                        Modifier.fillMaxWidth().clickable { receiptsFor = null; onOpenUser(r.userId) }.padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(m?.name ?: r.userId, m?.avatarUrl, r.userId, size = 40.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(m?.name ?: r.userId, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(r.userId, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        r.timestamp?.let { ts ->
                            Text(
                                com.vknxworks.chatctrl.ui.dayLabel(ts) + ", " + com.vknxworks.chatctrl.ui.timeOfDay(ts),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (pickingSticker) {
        StickerSheet(
            session, roomId,
            onDismiss = { pickingSticker = false },
        ) { sticker ->
            pickingSticker = false
            val replyTo = (mode as? ComposerMode.Reply)?.item?.eventId
            if (mode !is ComposerMode.Edit) mode = ComposerMode.Normal
            followLatest = true
            // Goes on when the chat is left meanwhile, with a room of its own: the page's is let go then.
            val id = vm.sdkRoom?.id()
            val tell = { text: String -> scope.launch { snackbar.showSnackbar(text) } }
            com.vknxworks.chatctrl.ChatCtrlApp.graph.scope.launch {
                runCatching {
                    val own = id?.let { session.getRoom(it) } ?: error(Strings.str(R.string.stickers_send_failed))
                    own.use { if (session.hold.holds(it)) tell(Strings.str(R.string.hold_sticker)) else stickers.send(it, sticker, replyTo, threadRootId) }
                }.onFailure { tell(it.userMessage().ifBlank { Strings.str(R.string.stickers_send_failed) }) }
            }
        }
    }

    forwarding?.let { item ->
        ChatPickerSheet(session, stringResource(R.string.forward_to), onDismiss = { forwarding = null }) { target ->
            forwarding = null
            forwardTarget = item to target
        }
    }
    forwardTarget?.let { (item, target) ->
        ConfirmDialog(
            stringResource(R.string.forward_confirm_title, target.name),
            stringResource(if (target.isEncrypted) R.string.forward_confirm_body else R.string.forward_confirm_body_plain),
            stringResource(R.string.forward),
            onDismiss = { forwardTarget = null },
            onConfirm = {
                val id = item.eventId
                if (id != null) scope.launch {
                    runCatching { timeline.forward(id, target.roomId) }
                        .onSuccess { waits -> snackbar.showSnackbar(Strings.str(if (waits) R.string.hold_forward else R.string.forwarded_to, target.name)) }
                        .onFailure { snackbar.showSnackbar(it.userMessage().ifBlank { Strings.str(R.string.forward_failed) }) }
                }
            },
        )
    }

    emojiPickerFor?.let { item ->
        EmojiPicker(onDismiss = { emojiPickerFor = null }, onPick = { timeline.toggleReaction(item, it); emojiPickerFor = null })
    }

    deleting?.let { item ->
        ConfirmDialog(
            stringResource(R.string.remove_message),
            stringResource(R.string.it_will_be_removed_for_everyone_in),
            stringResource(R.string.remove),
            destructive = true,
            onDismiss = { deleting = null },
            onConfirm = { timeline.redact(item) },
        )
    }

    question?.let { q ->
        val item = q.item
        if (q.caption) TextInputDialog(
            stringResource(R.string.caption), q.text, { q.text = it },
            onDismiss = { question = null },
            onConfirm = { timeline.editCaption(item, it) },
        ) else TextInputDialog(
            stringResource(R.string.report_message), q.text, { q.text = it },
            label = stringResource(R.string.reason_optional),
            confirm = stringResource(R.string.report),
            onDismiss = { question = null },
            onConfirm = { reason -> item.eventId?.let { room.report(it, reason.ifBlank { null }) }; scope.launch { snackbar.showSnackbar(Strings.str(R.string.reported_to_your_server_s_admins)) } },
        )
    }

    source?.let { json ->
        CtrlDialog(
            onDismissRequest = { source = null },
            title = { Text(stringResource(R.string.event_source)) },
            text = {
                Text(
                    json,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = { TextButton(onClick = { copyText(context, Strings.str(R.string.event_source), json, sensitive = true); source = null }) { Text(stringResource(R.string.copy)) } },
            dismissButton = { TextButton(onClick = { source = null }) { Text(stringResource(R.string.lock_close)) } },
        )
    }

    suspiciousLink?.let { (url, shown) ->
        com.vknxworks.chatctrl.ui.ConfirmDialog(
            title = stringResource(R.string.open_this_link),
            text = stringResource(R.string.the_link_says_but_really_goes_to_n_n, shown, url),
            confirm = stringResource(R.string.open),
            destructive = true,
            onDismiss = { suspiciousLink = null },
            onConfirm = { com.vknxworks.chatctrl.ui.openUrl(context, url) },
        )
    }

    if (staged.isNotEmpty()) {
        AttachmentStagingDialog(
            uris = staged,
            maxUploadSize = maxUploadSize,
            replying = mode is ComposerMode.Reply,
            caption = caption,
            onCaption = { caption = it },
            onRemove = { i ->
                staged = com.vknxworks.chatctrl.matrix.AttachmentPlan.removeAt(staged, i)
                if (staged.isEmpty()) caption = ""
            },
            onCancel = { staged = emptyList(); caption = "" },
            onSend = {
                val files = staged
                val replyTo = (mode as? ComposerMode.Reply)?.item?.eventId
                // One file keeps the single-file path; several go out one per message, in the order shown.
                if (files.size == 1) timeline.sendAttachment(context, files.first(), caption, replyTo)
                else timeline.sendAttachments(context, files, caption, replyTo)
                // An edit goes on: its text is still in the message box.
                if (mode !is ComposerMode.Edit) mode = ComposerMode.Normal
                staged = emptyList()
                caption = ""
                followLatest = true
            },
        )
    }

    if (pickingLocation) {
        com.vknxworks.chatctrl.ui.location.LocationPickerDialog(
            onDismiss = { pickingLocation = false },
            onSend = { loc ->
                pickingLocation = false
                timeline.sendLocation(
                    geoUri = loc.spot.toGeoUri(),
                    coordinates = loc.spot.display(),
                    description = loc.description,
                    zoom = loc.zoom,
                    replyTo = (mode as? ComposerMode.Reply)?.item?.eventId,
                )
                if (mode !is ComposerMode.Edit) mode = ComposerMode.Normal
                followLatest = true
            },
        )
    }

    viewingLocation?.let { opened ->
        // A live location keeps moving: show its newest position while the map is open.
        val loc = viewingLocationKey?.let { k ->
            ((entries.firstOrNull { it.key == k } as? TimelineEntry.Message)?.content as? UiContent.Location)
                ?.takeIf { it.live != null && com.vknxworks.chatctrl.ui.location.parseGeoUri(it.geoUri) != null }
        } ?: opened
        val live = loc.live
        com.vknxworks.chatctrl.ui.location.LocationViewerDialog(
            title = loc.description ?: stringResource(if (live != null) R.string.live_location_2 else R.string.location_3),
            geoUri = loc.geoUri,
            onDismiss = { viewingLocation = null; viewingLocationKey = null },
            note = live?.let { l ->
                if (l.isLiveAt(System.currentTimeMillis())) {
                    l.lastTs?.let { stringResource(R.string.live_location_until_updated, com.vknxworks.chatctrl.ui.timeOfDay(l.endsAt), com.vknxworks.chatctrl.ui.timeOfDay(it)) }
                        ?: stringResource(R.string.live_location_until_waiting, com.vknxworks.chatctrl.ui.timeOfDay(l.endsAt))
                } else {
                    l.lastTs?.let { stringResource(R.string.live_location_ended_last, com.vknxworks.chatctrl.ui.timeOfDay(it)) } ?: stringResource(R.string.live_location_ended)
                }
            },
        )
    }

    newPoll?.let { draft ->
        PollDialog(draft, onDismiss = { newPoll = null }, onCreate = { q, answers, disclosed -> timeline.createPoll(q, answers, disclosed); newPoll = null })
    }
}

/** The mxc:// address of a picture that isn't encrypted (a media source of the form {"url": "mxc://…"}), or null. */
private fun plainMxcUrl(sourceJson: String): String? = runCatching {
    org.json.JSONObject(sourceJson).optString("url").takeIf { it.startsWith("mxc://") }
}.getOrNull()

/** Messages that can be sent on to another chat as they are. Stickers, polls and room events can't. */
private fun UiContent.canForward(): Boolean = when (this) {
    is UiContent.Text, is UiContent.Video, is UiContent.Audio, is UiContent.File -> true
    is UiContent.Image -> !isSticker
    is UiContent.Location -> geoUri.isNotBlank() && live == null
    else -> false
}

@Composable
private fun RoomStart(name: String?, isDm: Boolean, encrypted: Boolean) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (isDm) stringResource(R.string.this_is_the_beginning_of_your_chat) else (name?.let { stringResource(R.string.this_is_the_beginning_of, it) } ?: stringResource(R.string.this_is_the_beginning_of_this_room)), style = MaterialTheme.typography.titleSmall)
        if (encrypted) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Lock, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.messages_are_end_to_end_encrypted), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Why nothing goes out here, and the way out of it. */
@Composable
private fun HoldCard() {
    val graph = com.vknxworks.chatctrl.ChatCtrlApp.graph
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    CtrlCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 4.dp)) {
        Text(stringResource(R.string.hold_chat), Modifier.padding(end = 12.dp))
        TextButton(
            enabled = !busy,
            modifier = Modifier.align(Alignment.End),
            onClick = {
                busy = true
                scope.launch {
                    // Read: ChatCtrl starts again with them. Not read: what else can be done.
                    if (!graph.readSettingsAgain()) graph.askAboutSettings()
                    busy = false
                }
            },
        ) { Text(stringResource(R.string.settings_unreadable_try_again)) }
    }
}

@Composable
private fun IslandNote(text: String, haze: HazeState) {
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().glassIsland(haze, CtrlShapes.Card).padding(16.dp),
    )
}

@Composable
private fun InviteBar(inviter: String?, haze: HazeState, busy: Boolean, onAccept: () -> Unit, onDecline: () -> Unit) {
    Column(
        Modifier.widthIn(max = 560.dp).fillMaxWidth().glassIsland(haze, CtrlShapes.Card).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.invited_you_to_join, inviter ?: stringResource(R.string.invite_someone)), style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CtrlSecondaryButton(onClick = onDecline, enabled = !busy, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.invite_decline)) }
            CtrlButton(onClick = onAccept, enabled = !busy, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.invite_accept)) }
        }
    }
}

@Composable
private fun Composer(
    haze: HazeState,
    focusRequester: androidx.compose.ui.focus.FocusRequester,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    mode: ComposerMode,
    onCancelMode: () -> Unit,
    members: List<MemberInfo>,
    onMention: (MemberInfo) -> Unit,
    sendOnEnter: Boolean,
    onSend: () -> Unit,
    onAttach: () -> Unit,
    attachMenu: Boolean,
    onDismissAttach: () -> Unit,
    onPickMedia: () -> Unit,
    onPickFile: () -> Unit,
    onPoll: () -> Unit,
    onSticker: () -> Unit = {},
    onGif: () -> Unit = {},
    onLocation: () -> Unit = {},
    recording: Boolean = false,
    levels: () -> List<Float> = { emptyList() },
    elapsed: () -> Long = { 0L },
    onMic: () -> Unit = {},
    onCancelRecording: () -> Unit = {},
    onSendRecording: () -> Unit = {},
) {
    // "@na" before the cursor offers matching members.
    val mentionQuery = remember(value) {
        val before = value.text.substring(0, value.selection.start.coerceIn(0, value.text.length))
        MentionQuery.find(before)?.groupValues?.get(2)
    }
    val suggestions = remember(mentionQuery, members) {
        mentionQuery?.let { q ->
            members.filter { it.membership == "join" && (it.name.contains(q, true) || it.userId.contains(q, true)) }.take(5)
        }.orEmpty()
    }
    val cs = MaterialTheme.colorScheme
    val canSend = value.text.isNotBlank()

    Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (suggestions.isNotEmpty() && com.vknxworks.chatctrl.ui.keyboardOnItsSide()) 4.dp else 8.dp)) {
        // Mention suggestions and the reply/edit preview sit in their own small island above the input.
        // On its side the keyboard leaves room for the text only: the bar waits until it closes, its icon stands beside the text.
        val low = com.vknxworks.chatctrl.ui.keyboardOnItsSide()
        val barWaits = mode != ComposerMode.Normal && low
        if (suggestions.isNotEmpty() || (mode != ComposerMode.Normal && !barWaits)) {
            Column(Modifier.fillMaxWidth().glassIsland(haze, CtrlShapes.Card, elevation = 8)) {
                // There the names stand beside each other in one low line.
                if (low && suggestions.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        suggestions.forEach { m ->
                            val name = if (suggestions.count { it.name == m.name } > 1) "${m.name} ${m.userId}" else m.name
                            Text(name, Modifier.clickable { onMention(m) }.padding(horizontal = 14.dp, vertical = 4.dp), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                        }
                    }
                } else suggestions.forEach { m ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onMention(m) }.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(m.name, m.avatarUrl, m.userId, size = 28.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(m.name, style = MaterialTheme.typography.bodyMedium)
                            Text(m.userId, style = CtrlType.Meta.copy(fontSize = 11.sp), color = cs.onSurfaceVariant)
                        }
                    }
                }
                if (suggestions.isNotEmpty() && mode != ComposerMode.Normal && !barWaits) HorizontalDivider(color = CtrlColors.Border)
                if (!barWaits) when (mode) {
                    is ComposerMode.Reply, is ComposerMode.Edit -> {
                        val item = if (mode is ComposerMode.Reply) mode.item else (mode as ComposerMode.Edit).item
                        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (mode is ComposerMode.Reply) Icons.AutoMirrored.Outlined.Reply else Icons.Outlined.Edit, null, tint = cs.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(if (mode is ComposerMode.Reply) stringResource(R.string.replying_to, item.senderName) else stringResource(R.string.editing), style = MaterialTheme.typography.labelMedium, color = cs.primary)
                                Text(previewOf(item), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = onCancelMode) { Icon(Icons.Outlined.Close, stringResource(R.string.lock_cancel)) }
                        }
                    }
                    ComposerMode.Normal -> Unit
                }
            }
        }

        if (recording) {
            RecordingIsland(haze, levels, elapsed, onCancelRecording, onSendRecording)
            return@Column
        }
        // The input island.
        // Every slot is 56 dp tall (the text field's single-line height), so the buttons line up with the text and
        // sit the same distance from the island's edges; with more lines the buttons stay at the bottom.
        Row(
            Modifier.fillMaxWidth().glassIsland(haze, CtrlShapes.Card).padding(4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Box(Modifier.height(56.dp).padding(start = 2.dp), contentAlignment = Alignment.Center) {
                if (barWaits) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            if (mode is ComposerMode.Reply) Icons.AutoMirrored.Outlined.Reply else Icons.Outlined.Edit,
                            if (mode is ComposerMode.Reply) stringResource(R.string.replying_to, mode.item.senderName) else stringResource(R.string.editing),
                            Modifier.size(22.dp),
                            tint = cs.primary,
                        )
                    }
                } else {
                    IconButton(onClick = onAttach) { Icon(Icons.Outlined.Add, stringResource(R.string.attach), Modifier.size(22.dp), tint = cs.onSurfaceVariant) }
                }
                com.vknxworks.chatctrl.ui.components.CtrlDropdownMenu(expanded = attachMenu, onDismissRequest = onDismissAttach) {
                    com.vknxworks.chatctrl.ui.components.CtrlMenuItem(stringResource(R.string.photo_or_video), onPickMedia, Icons.Outlined.Image)
                    com.vknxworks.chatctrl.ui.components.CtrlMenuItem(stringResource(R.string.file_2), onPickFile, Icons.Outlined.AttachFile)
                    com.vknxworks.chatctrl.ui.components.CtrlMenuItem(stringResource(R.string.stickers), onSticker, Icons.Outlined.EmojiEmotions)
                    com.vknxworks.chatctrl.ui.components.CtrlMenuItem(stringResource(R.string.gif), onGif, Icons.Outlined.Gif)
                    com.vknxworks.chatctrl.ui.components.CtrlMenuItem(stringResource(R.string.poll), onPoll, Icons.Outlined.BarChart)
                    com.vknxworks.chatctrl.ui.components.CtrlMenuItem(stringResource(R.string.location_3), onLocation, Icons.Outlined.Place)
                }
            }
            TextField(
                value = value,
                onValueChange = { v ->
                    if (sendOnEnter && v.text.endsWith("\n") && !value.text.endsWith("\n")) {
                        onValueChange(v.copy(text = v.text.dropLast(1)))
                        onSend()
                    } else onValueChange(v)
                },
                placeholder = { Text(stringResource(R.string.message)) },
                maxLines = 6,
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    cursorColor = CtrlColors.AccentText,
                    unfocusedPlaceholderColor = CtrlColors.Muted,
                    focusedPlaceholderColor = CtrlColors.Muted,
                ),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.weight(1f).focusRequester(focusRequester),
            )
            // With nothing typed the button records a voice message instead.
            val voiceMode = !canSend && mode !is ComposerMode.Edit
            val sendColor by animateColorAsState(if (canSend || voiceMode) CtrlColors.Accent else cs.surfaceContainerHighest, label = "send")
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CtrlShapes.Control)
                        .background(sendColor)
                        .clickable(enabled = canSend || voiceMode, onClick = if (voiceMode) onMic else onSend),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (voiceMode) Icons.Outlined.Mic else Icons.AutoMirrored.Outlined.Send,
                        if (voiceMode) stringResource(R.string.record_voice_message) else stringResource(R.string.send),
                        tint = CtrlColors.OnAccent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/** Shown in place of the input while recording: live level bars, the timer, cancel and send. */
@Composable
private fun RecordingIsland(haze: HazeState, levelsNow: () -> List<Float>, elapsedNow: () -> Long, onCancel: () -> Unit, onSend: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val levels = levelsNow()
    val elapsed = elapsedNow()
    Row(
        Modifier.fillMaxWidth().glassIsland(haze, CtrlShapes.Card).padding(4.dp).height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            IconButton(onClick = onCancel) { Icon(Icons.Outlined.Delete, stringResource(R.string.discard_recording), tint = cs.error) }
        }
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(cs.error))
        Spacer(Modifier.width(8.dp))
        Text(formatDuration(elapsed), style = CtrlType.Meta.copy(fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
        Spacer(Modifier.width(10.dp))
        Row(Modifier.weight(1f).height(28.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            val bars = levels.takeLast(32)
            repeat(32 - bars.size) { Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(cs.onSurfaceVariant.copy(alpha = 0.3f))) }
            bars.forEach { v ->
                Box(Modifier.weight(1f).fillMaxHeight((0.12f + 0.88f * v).coerceIn(0.12f, 1f)).clip(RoundedCornerShape(2.dp)).background(cs.primary))
            }
        }
        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(48.dp).clip(CtrlShapes.Control).background(CtrlColors.Accent).clickable(onClick = onSend),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Outlined.Send, stringResource(R.string.send_voice_message), tint = CtrlColors.OnAccent, modifier = Modifier.size(20.dp)) }
        }
    }
}

private fun previewOf(item: TimelineEntry.Message): String = when (val c = item.content) {
    is UiContent.Text -> c.body
    is UiContent.Image -> Strings.str(R.string.preview_image, c.caption ?: Strings.str(R.string.image))
    is UiContent.Video -> Strings.str(R.string.preview_video, c.caption ?: Strings.str(R.string.video))
    is UiContent.Audio -> Strings.str(R.string.audio)
    is UiContent.File -> Strings.str(R.string.preview_file, c.filename)
    is UiContent.Poll -> Strings.str(R.string.preview_poll, c.question)
    is UiContent.Location -> Strings.str(R.string.location)
    else -> ""
}

@Composable
private fun PollDialog(draft: PollDraft, onDismiss: () -> Unit, onCreate: (String, List<String>, Boolean) -> Unit) {
    val answers = draft.answers
    CtrlDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.create_poll)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CtrlTextField(draft.question, { draft.question = it }, label = { Text(stringResource(R.string.question)) }, modifier = Modifier.fillMaxWidth())
                answers.forEachIndexed { i, a ->
                    CtrlTextField(a, { answers[i] = it }, label = { Text(stringResource(R.string.option, i + 1)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                if (answers.size < 20) TextButton(onClick = { answers.add("") }) { Text(stringResource(R.string.add_option)) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = draft.disclosed, onCheckedChange = { draft.disclosed = it })
                    Text(stringResource(R.string.show_results_while_voting))
                }
            }
        },
        confirmButton = {
            val valid = draft.question.isNotBlank() && answers.count { it.isNotBlank() } >= 2
            TextButton(enabled = valid, onClick = { onCreate(draft.question.trim(), answers.filter { it.isNotBlank() }.map { it.trim() }, draft.disclosed) }) { Text(stringResource(R.string.create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.lock_cancel)) } },
    )
}

private val EmojiSet = listOf(
    "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "😉", "😊", "😇", "🥰", "😍", "🤩", "😘", "😋", "😛", "😜", "🤪",
    "🤔", "🤨", "😐", "😑", "😶", "🙄", "😏", "😬", "😌", "😔", "😴", "🤒", "🤕", "🤢", "🤯", "🥳", "😎", "🤓", "🧐", "😕",
    "😟", "😮", "😯", "😲", "😳", "🥺", "😦", "😧", "😨", "😰", "😥", "😢", "😭", "😱", "😖", "😣", "😞", "😓", "😩", "😫",
    "😤", "😡", "😠", "🤬", "😈", "💀", "💩", "🤡", "👻", "👽", "🤖", "😺", "🙈", "🙉", "🙊", "💯", "💢", "💥", "💫", "💬",
    "👋", "🤚", "✋", "🖖", "👌", "🤌", "✌️", "🤞", "🤟", "🤘", "🤙", "👈", "👉", "👆", "👇", "☝️", "👍", "👎", "✊", "👊",
    "👏", "🙌", "👐", "🤲", "🤝", "🙏", "💪", "🧠", "👀", "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "💔", "❣️", "💕",
    "🔥", "✨", "⭐", "🌟", "⚡", "🌈", "☀️", "🌙", "☁️", "❄️", "🎉", "🎊", "🎁", "🏆", "🥇", "⚽", "🎮", "🎵", "🎶", "📌",
    "✅", "❌", "⚠️", "❓", "❗", "➕", "➖", "🆗", "🆒", "🆕", "☕", "🍺", "🍕", "🍔", "🍟", "🍿", "🍩", "🍰", "🍎", "🥑",
)

@Composable
private fun EmojiPicker(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    CtrlSheet(onDismissRequest = onDismiss) {
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(48.dp),
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.heightIn(max = 420.dp),
        ) {
            items(EmojiSet.size) { i ->
                Box(Modifier.size(48.dp).clip(CtrlShapes.Control).clickable { onPick(EmojiSet[i]) }, contentAlignment = Alignment.Center) {
                    Text(EmojiSet[i], fontSize = 26.sp)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Opens a picture in the viewer, or downloads other attachments and hands them to a suitable app. */
internal fun openMedia(
    context: android.content.Context,
    session: MatrixSession,
    item: TimelineEntry.Message,
    onOpenImage: (MediaRequest) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
    snackbar: SnackbarHostState,
    onOpenLocation: ((UiContent.Location) -> Unit)? = null,
) {
    when (val c = item.content) {
        is UiContent.Image -> onOpenImage(MediaRequest(c.sourceJson, c.filename, c.mime, c.caption))
        // Shown on an OpenStreetMap map inside the app; only coordinates are read from the sender's URI.
        is UiContent.Location -> if (onOpenLocation != null && com.vknxworks.chatctrl.ui.location.parseGeoUri(c.geoUri) != null) onOpenLocation(c)
        else if (c.live != null && c.geoUri.isBlank()) scope.launch { snackbar.showSnackbar(Strings.str(R.string.live_location_no_position)) }
        else {
            // The URI comes from someone else's event: only ever open it as a map location.
            val geo = runCatching { Uri.parse(c.geoUri.trim()) }.getOrNull()?.takeIf { it.scheme.equals("geo", ignoreCase = true) }
            if (geo == null) {
                scope.launch { snackbar.showSnackbar(Strings.str(R.string.this_location_can_t_be_opened)) }
            } else runCatching {
                com.vknxworks.chatctrl.ui.lock.AppLock.expectReturn(); context.startActivity(Intent(Intent.ACTION_VIEW, geo).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure { scope.launch { snackbar.showSnackbar(Strings.str(R.string.no_maps_app_to_open_this_location)) } }
        }
        else -> {
            val info = mediaInfo(c) ?: return
            scope.launch {
                snackbar.showSnackbar(Strings.str(R.string.downloading, info.second), duration = androidx.compose.material3.SnackbarDuration.Short)
            }
            scope.launch {
                runCatching {
                    val file = MediaFiles.download(context, session, info.first, info.second, info.third)
                    MediaFiles.open(context, file, info.third)
                }.onFailure { snackbar.showSnackbar(Strings.str(R.string.couldn_t_open, it.userMessage())) }
            }
        }
    }
}

private fun mediaInfo(c: UiContent): Triple<String, String, String>? = when (c) {
    is UiContent.Image -> Triple(c.sourceJson, c.filename, c.mime)
    is UiContent.Video -> Triple(c.sourceJson, c.filename, c.mime)
    is UiContent.Audio -> Triple(c.sourceJson, c.filename, c.mime)
    is UiContent.File -> Triple(c.sourceJson, c.filename, c.mime)
    else -> null
}

private suspend fun saveMedia(context: android.content.Context, session: MatrixSession, item: TimelineEntry.Message, snackbar: SnackbarHostState) {
    val info = mediaInfo(item.content) ?: return
    runCatching {
        val file = MediaFiles.download(context, session, info.first, info.second, info.third)
        MediaFiles.saveToDownloads(context, file, info.second, info.third)
    }.onSuccess { ok -> snackbar.showSnackbar(if (ok) Strings.str(R.string.saved_to_downloads_chatctrl) else Strings.str(R.string.couldn_t_save_the_file)) }
        .onFailure { snackbar.showSnackbar(Strings.str(R.string.couldn_t_save_2, it.userMessage())) }
}

private suspend fun shareMedia(context: android.content.Context, session: MatrixSession, item: TimelineEntry.Message, snackbar: SnackbarHostState) {
    val info = mediaInfo(item.content) ?: return
    runCatching {
        val file = MediaFiles.download(context, session, info.first, info.second, info.third)
        MediaFiles.share(context, file, info.third)
    }.onFailure { snackbar.showSnackbar(Strings.str(R.string.couldn_t_share, it.userMessage())) }
}

/** A picture to show full screen. */
data class MediaRequest(val sourceJson: String, val filename: String, val mime: String, val caption: String?)
