package com.vknxworks.chatctrl.matrix

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.matrix.rustcomponents.sdk.AssetType
import org.matrix.rustcomponents.sdk.AudioInfo
import org.matrix.rustcomponents.sdk.DateDividerMode
import org.matrix.rustcomponents.sdk.EditedContent
import org.matrix.rustcomponents.sdk.EmbeddedEventDetails
import org.matrix.rustcomponents.sdk.EncryptedMessage
import org.matrix.rustcomponents.sdk.EventOrTransactionId
import org.matrix.rustcomponents.sdk.EventSendState
import org.matrix.rustcomponents.sdk.EventTimelineItem
import org.matrix.rustcomponents.sdk.FileInfo
import org.matrix.rustcomponents.sdk.ImageInfo
import org.matrix.rustcomponents.sdk.Mentions
import org.matrix.rustcomponents.sdk.MessageFormat
import org.matrix.rustcomponents.sdk.MessageType
import org.matrix.rustcomponents.sdk.MsgLikeKind
import org.matrix.rustcomponents.sdk.PaginationStatusListener
import org.matrix.rustcomponents.sdk.PollKind
import org.matrix.rustcomponents.sdk.ReceiptType
import org.matrix.rustcomponents.sdk.Room
import org.matrix.rustcomponents.sdk.SendHandle
import org.matrix.rustcomponents.sdk.ShieldState
import org.matrix.rustcomponents.sdk.TaskHandle
import org.matrix.rustcomponents.sdk.Timeline
import org.matrix.rustcomponents.sdk.TimelineConfiguration
import org.matrix.rustcomponents.sdk.TimelineDiff
import org.matrix.rustcomponents.sdk.RoomMessageEventMessageType
import org.matrix.rustcomponents.sdk.TimelineFilter
import org.matrix.rustcomponents.sdk.TimelineFocus
import org.matrix.rustcomponents.sdk.TimelineItem
import org.matrix.rustcomponents.sdk.TimelineItemContent
import org.matrix.rustcomponents.sdk.TimelineListener
import org.matrix.rustcomponents.sdk.UploadParameters
import org.matrix.rustcomponents.sdk.UploadSource
import org.matrix.rustcomponents.sdk.VideoInfo
import org.matrix.rustcomponents.sdk.VirtualTimelineItem
import org.matrix.rustcomponents.sdk.contentWithoutRelationFromMessage
import kotlinx.coroutines.flow.first
import org.matrix.rustcomponents.sdk.messageEventContentFromMarkdown
import org.matrix.rustcomponents.sdk.messageEventContentFromMarkdownAsEmote
import uniffi.matrix_sdk.PaginationStatus
import uniffi.matrix_sdk_crypto.UtdCause
import uniffi.matrix_sdk_ui.TimelineEventShieldStateCode
import uniffi.matrix_sdk_ui.TimelineReadReceiptTracking
import com.vknxworks.chatctrl.Strings
import com.vknxworks.chatctrl.R

/** The receipt sent when you read a chat: public, or private (only your own devices see it) when that is switched on. */
fun readReceiptType(): ReceiptType =
    if (com.vknxworks.chatctrl.ChatCtrlApp.graph.prefs.privateReadReceipts.value) ReceiptType.READ_PRIVATE else ReceiptType.READ

/** One room's live timeline (or one thread): items as UI models, back-pagination and every message action. */
class TimelineController(
    private val session: MatrixSession,
    private val room: Room,
    val threadRootId: String? = null,
    /** Open around this event (a search result or link) instead of at the newest messages. */
    val focusEventId: String? = null,
    /** Only photos, videos, files and audio, newest first in pages: for the media and files gallery. */
    val mediaOnly: Boolean = false,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + com.vknxworks.chatctrl.matrix.IgnoreAndContinue)
    private var timeline: Timeline? = null
    private val handles = mutableListOf<TaskHandle>()
    private val diffs = Channel<List<TimelineDiff>>(Channel.UNLIMITED)
    private val items = ArrayList<TimelineEntry>()
    // Written by the diff collector and read by retry/cancel in other coroutines on the IO pool.
    private val failedHandles = java.util.concurrent.ConcurrentHashMap<String, SendHandle>()
    private val requestedReplies = HashSet<String>()
    private val _refusedEdits = RefusedEdits()
    /** Refused deletions and reactions that were already taken out. */
    private val takenOut = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    /** Edits that were refused for good, waiting for a free message box. */
    val refusedEdits: StateFlow<List<RefusedEdit>> = _refusedEdits.waiting

    private val _entries = MutableStateFlow<List<TimelineEntry>>(emptyList())
    /** Oldest first. */
    val entries: StateFlow<List<TimelineEntry>> = _entries.asStateFlow()

    private val _paginating = MutableStateFlow(false)
    val paginating: StateFlow<Boolean> = _paginating.asStateFlow()

    private val _atStart = MutableStateFlow(false)
    val atStart: StateFlow<Boolean> = _atStart.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun start() {
        scope.launch {
            runCatching {
                val config = TimelineConfiguration(
                    focus = when {
                        threadRootId != null -> TimelineFocus.Thread(threadRootId)
                        focusEventId != null -> TimelineFocus.Event(
                            eventId = focusEventId,
                            numContextEvents = 40u,
                            threadMode = uniffi.matrix_sdk_ui.TimelineEventFocusThreadMode.Automatic(true),
                        )
                        else -> TimelineFocus.Live(hideThreadedEvents = !mediaOnly)
                    },
                    filter = if (mediaOnly) TimelineFilter.OnlyMessage(
                        listOf(
                            RoomMessageEventMessageType.IMAGE, RoomMessageEventMessageType.VIDEO,
                            RoomMessageEventMessageType.FILE, RoomMessageEventMessageType.AUDIO,
                        )
                    ) else TimelineFilter.All,
                    internalIdPrefix = when { threadRootId != null -> "thread"; focusEventId != null -> "focus"; mediaOnly -> "media"; else -> "live" },
                    dateDividerMode = if (mediaOnly) DateDividerMode.MONTHLY else DateDividerMode.DAILY,
                    trackReadReceipts = TimelineReadReceiptTracking.MESSAGE_LIKE_EVENTS,
                    reportUtds = false,
                )
                // All queues are shut while the settings can't be read; an unencrypted chat goes on.
                if (session.hold.on) session.hold.open(room)
                val t = room.timelineWithConfiguration(config)
                timeline = t
                handles += t.addListener(object : TimelineListener {
                    override fun onUpdate(diff: List<TimelineDiff>) { diffs.trySend(diff) }
                })
                scope.launch {
                    for (batch in diffs) {
                        apply(batch)
                        // Updates that are already waiting (the SDK sends many small ones while loading history)
                        // are applied too before the list is published once, instead of copying it for each.
                        while (true) {
                            val more = diffs.tryReceive().getOrNull() ?: break
                            apply(more)
                        }
                        publish()
                    }
                }
                // The pagination-status stream exists only for the live timeline; threads and event-focused
                // timelines throw here, so they rely on paginateBackwards()' return value instead.
                if (threadRootId == null && focusEventId == null) {
                    handles += t.subscribeToBackPaginationStatus(object : PaginationStatusListener {
                        override fun onUpdate(status: PaginationStatus) {
                            when (status) {
                                is PaginationStatus.Idle -> { _paginating.value = false; _atStart.value = status.hitTimelineStart }
                                is PaginationStatus.Paginating -> _paginating.value = true
                            }
                        }
                    })
                }
                scope.launch { runCatching { t.fetchMembers() } }
                if (_entries.value.size < 20) paginateBack()
            }.onFailure {
                _error.value = it.userMessage()
            }
        }
    }

    fun close() {
        handles.forEach { runCatching { it.cancel() } }
        handles.clear()
        diffs.close()
        val t = timeline
        if (t != null && seenLatest && threadRootId == null && focusEventId == null && !mediaOnly) {
            // Read to the end: move the "new messages" line before letting go of the timeline.
            com.vknxworks.chatctrl.ChatCtrlApp.graph.scope.launch {
                runCatching { t.markAsRead(ReceiptType.FULLY_READ) }
                runCatching { t.close() }
            }
        } else runCatching { t?.close() }
        scope.cancel()
    }

    // region diffs

    private fun apply(batch: List<TimelineDiff>) {
        for (d in batch) {
            when (d) {
                is TimelineDiff.Append -> items.addAll(d.values.map(::map))
                is TimelineDiff.PushBack -> items.add(map(d.value))
                is TimelineDiff.PushFront -> items.add(0, map(d.value))
                is TimelineDiff.Insert -> items.add(d.index.toInt().coerceAtMost(items.size), map(d.value))
                is TimelineDiff.Set -> if (d.index.toInt() < items.size) items[d.index.toInt()] = map(d.value)
                is TimelineDiff.Remove -> if (d.index.toInt() < items.size) items.removeAt(d.index.toInt())
                is TimelineDiff.Truncate -> while (items.size > d.length.toInt()) items.removeAt(items.lastIndex)
                is TimelineDiff.Reset -> { items.clear(); items.addAll(d.values.map(::map)) }
                TimelineDiff.Clear -> items.clear()
                TimelineDiff.PopBack -> items.removeLastOrNull()
                TimelineDiff.PopFront -> items.removeFirstOrNull()
            }
        }
    }

    /** Hands the current list to the screen. Called once after a run of [apply]s. */
    private fun publish() {
        _entries.value = ArrayList(items)
        // Failed messages that left the timeline (cancelled, or replaced once sent) drop their handle too.
        if (failedHandles.isNotEmpty()) {
            val live = items.mapTo(HashSet()) { it.key }
            failedHandles.keys.retainAll(live)
        }
    }

    private fun map(item: TimelineItem): TimelineEntry = item.use { ti ->
        val key = ti.uniqueId().id
        ti.asEvent()?.let { ev ->
            if (ev.content.isCallMembership()) return@use TimelineEntry.Hidden(key)
            return@use mapEvent(key, ev)
        }
        when (val v = ti.asVirtual()) {
            is VirtualTimelineItem.DateDivider -> TimelineEntry.Day(key, v.ts.toLong())
            is VirtualTimelineItem.ReadMarker -> TimelineEntry.ReadMarker(key)
            is VirtualTimelineItem.TimelineStart -> TimelineEntry.Start(key)
            null -> TimelineEntry.ReadMarker(key)
        }
    }

    private fun mapEvent(key: String, e: EventTimelineItem): TimelineEntry.Message {
        val eventId = (e.eventOrTransactionId as? EventOrTransactionId.EventId)?.eventId
        val txnId = (e.eventOrTransactionId as? EventOrTransactionId.TransactionId)?.transactionId
        val senderName = e.senderProfile.nameOr(e.sender)
        var reply: ReplyPreview? = null
        var edited = false
        var threadReplies = 0
        var threadLatest: String? = null

        val content: UiContent = when (val c = e.content) {
            is TimelineItemContent.MsgLike -> {
                val msgLike = c.content
                msgLike.inReplyTo?.let { r ->
                    val id = r.eventId()
                    reply = when (val ev = r.event()) {
                        is EmbeddedEventDetails.Ready -> ReplyPreview(id, ev.senderProfile.nameOr(ev.sender), ev.content.previewText())
                        else -> {
                            if (requestedReplies.add(id)) scope.launch { runCatching { timeline?.fetchDetailsForEvent(id) } }
                            ReplyPreview(id, null, null)
                        }
                    }
                }
                msgLike.threadSummary?.let { ts ->
                    threadReplies = ts.numReplies().toInt()
                    threadLatest = (ts.latestEvent() as? EmbeddedEventDetails.Ready)?.let { "${it.senderProfile.nameOr(it.sender)}: ${it.content.previewText()}" }
                }
                when (val kind = msgLike.kind) {
                    is MsgLikeKind.Message -> {
                        edited = kind.content.isEdited
                        mapMessage(kind.content.msgType, kind.content.body)
                    }
                    is MsgLikeKind.Sticker -> UiContent.Image(
                        sourceJson = kind.source.toJson(),
                        thumbnailJson = kind.info.thumbnailSource?.toJson(),
                        width = kind.info.width?.toInt() ?: 0,
                        height = kind.info.height?.toInt() ?: 0,
                        caption = null,
                        filename = kind.body,
                        mime = kind.info.mimetype ?: "image/png",
                        isSticker = true,
                    )
                    is MsgLikeKind.Poll -> {
                        val total = kind.votes.values.sumOf { it.size }
                        UiContent.Poll(
                            question = kind.question,
                            answers = kind.answers.map { a ->
                                val voters = kind.votes[a.id].orEmpty()
                                PollAnswerUi(a.id, a.text, voters.size, session.userId in voters)
                            },
                            totalVotes = total,
                            maxSelections = kind.maxSelections.toInt(),
                            ended = kind.endTime != null,
                            disclosed = kind.kind == PollKind.DISCLOSED,
                        )
                    }
                    is MsgLikeKind.Redacted -> UiContent.Redacted
                    is MsgLikeKind.UnableToDecrypt -> utdContent(kind.msg)
                    is MsgLikeKind.LiveLocation -> kind.content.let { live ->
                        val last = live.locations.lastOrNull()
                        UiContent.Location(
                            body = Strings.str(R.string.live_location_2),
                            geoUri = last?.geoUri ?: "",
                            description = live.description?.takeIf { it.isNotBlank() },
                            live = LiveShare(live.ts.toLong(), live.timeoutMs.toLong(), live.isLive, last?.ts?.toLong()),
                        )
                    }
                    is MsgLikeKind.Other -> UiContent.Unsupported(Strings.str(R.string.unsupported_event))
                }
            }
            is TimelineItemContent.RoomMembership -> UiContent.Event(
                membershipText(c.userDisplayName ?: c.userId.localpart(), c.change).let { base ->
                    if (c.change == org.matrix.rustcomponents.sdk.MembershipChange.KICKED || c.change == org.matrix.rustcomponents.sdk.MembershipChange.BANNED) {
                        c.reason?.let { Strings.str(R.string.by_with_reason, base, senderName, it) } ?: Strings.str(R.string.by, base, senderName)
                    } else base
                }
            )
            is TimelineItemContent.ProfileChange -> UiContent.Event(
                profileChangeText(senderName, c.displayName, c.prevDisplayName, c.avatarUrl, c.prevAvatarUrl)
            )
            is TimelineItemContent.State -> UiContent.Event(stateText(senderName, c.content))
            is TimelineItemContent.CallInvite, is TimelineItemContent.RtcNotification -> UiContent.Event(Strings.str(R.string.started_a_call, senderName))
            is TimelineItemContent.FailedToParseMessageLike -> UiContent.Unsupported(Strings.str(R.string.couldn_t_read_this_message, c.eventType))
            is TimelineItemContent.FailedToParseState -> UiContent.Event(Strings.str(R.string.couldn_t_read_a_room_event, c.eventType))
        }

        var sendError: String? = null
        var refused = false
        var uploadProgress: Float? = null
        val sendState = e.localSendState
        // Only failed sends keep a handle; one that is sending again or was sent lets its native handle go.
        if (sendState !is EventSendState.SendingFailed) failedHandles.remove(key)
        val status = when (val s = sendState) {
            null, is EventSendState.Sent -> SendStatus.SENT
            is EventSendState.NotSentYet -> {
                // How much of a picture, video or file has been uploaded so far (null for text, or before it starts).
                uploadProgress = s.progress?.progress?.let { p ->
                    if (p.total > 0uL) (p.current.toDouble() / p.total.toDouble()).toFloat().coerceIn(0f, 1f) else null
                }
                SendStatus.SENDING
            }
            is EventSendState.SendingFailed -> {
                e.lazyProvider.getSendHandle()?.let { failedHandles[key] = it }
                // The reason the SDK gives, shown under the message so a failed send can be explained.
                sendError = (s.error.toString() + if (s.isRecoverable) " " + Strings.str(R.string.send_error_will_retry) else "").take(400)
                refused = !s.isRecoverable
                SendStatus.FAILED
            }
        }

        if (e.isOwn && content is UiContent.Audio && content.isVoice) when {
            status == SendStatus.SENT -> UnsentVoice.sent(content.filename)
            (sendState as? EventSendState.SendingFailed)?.error is org.matrix.rustcomponents.sdk.QueueWedgeError.MissingMediaContent -> UnsentVoice.lost(content.filename)
            else -> UnsentVoice.shown(content.filename)
        }

        val shield = runCatching { e.lazyProvider.getShields(false) }.getOrNull()?.let { s ->
            when (s) {
                is ShieldState.Red -> ShieldUi(true, shieldText(s.code))
                is ShieldState.Grey -> ShieldUi(false, shieldText(s.code))
                is ShieldState.None -> null
            }
        }

        val entry = TimelineEntry.Message(
            key = key,
            eventId = eventId,
            transactionId = txnId,
            sender = e.sender,
            senderName = senderName,
            senderAvatar = e.senderProfile.avatarOrNull(),
            isOwn = e.isOwn,
            timestamp = e.timestamp.toLong(),
            content = content,
            reactions = e.reactions.map { r ->
                ReactionUi(r.key, r.senders.size, r.senders.any { it.senderId == session.userId }, r.senders.map { it.senderId })
            },
            reply = reply,
            edited = edited,
            status = status,
            canReply = e.canBeRepliedTo,
            isEditable = e.isEditable,
            threadReplies = threadReplies,
            threadLatest = threadLatest,
            readBy = e.readReceipts.keys.filter { it != session.userId && it != e.sender },
            shield = shield,
            sendError = sendError,
            refused = refused,
            uploadProgress = uploadProgress,
            receipts = e.readReceipts.entries
                .filter { it.key != session.userId && it.key != e.sender }
                .map { ReceiptUi(it.key, it.value.timestamp?.toLong()) }
                .sortedByDescending { it.timestamp ?: 0L },
        )
        if (e.isOwn && eventId != null) {
            val edit = e.editSendState
            if (edit is EventSendState.SendingFailed && !edit.isRecoverable) {
                if (_refusedEdits.refused(entry, queued = true)) tellRefused(R.string.edit_not_sent, edit.error)
            } else _refusedEdits.goesOn(key)
        }
        // A refused deletion or reaction would go on looking done, and the library sends nothing more in this chat before it is out.
        takeOut(e, e.redactionSendState, "delete $key", R.string.delete_not_sent, org.matrix.rustcomponents.sdk.SendTarget.Redaction)
        e.reactions.forEach { r ->
            val mine = r.senders.firstOrNull { it.senderId == session.userId } ?: return@forEach
            takeOut(e, mine.sendState, "react $key ${r.key}", R.string.reaction_not_sent, org.matrix.rustcomponents.sdk.SendTarget.Reaction(r.key))
        }
        return entry
    }

    private fun tellRefused(what: Int, error: org.matrix.rustcomponents.sdk.QueueWedgeError) {
        val reason = (error as? org.matrix.rustcomponents.sdk.QueueWedgeError.GenericApiError)?.msg.orEmpty()
        _error.value = Strings.str(what) + if (reason.isBlank()) "" else " (${reason.take(200)})"
    }

    /** Takes [target] on the message [e] out of the library when the server refused it, once, so the message shows again what the others see. */
    private fun takeOut(e: EventTimelineItem, state: EventSendState?, key: String, what: Int, target: org.matrix.rustcomponents.sdk.SendTarget) {
        if (state !is EventSendState.SendingFailed || state.isRecoverable) {
            takenOut -= key
            return
        }
        if (!takenOut.add(key)) return
        tellRefused(what, state.error)
        val id = e.eventOrTransactionId
        scope.launch { runCatching { timeline?.abortSend(id, target) } }
    }

    private fun mapMessage(type: MessageType, body: String): UiContent = when (type) {
        is MessageType.Text -> UiContent.Text(type.content.body, type.content.formatted.html())
        is MessageType.Notice -> UiContent.Text(type.content.body, type.content.formatted.html(), TextKind.NOTICE)
        is MessageType.Emote -> UiContent.Text(type.content.body, type.content.formatted.html(), TextKind.EMOTE)
        is MessageType.Image -> UiContent.Image(
            sourceJson = type.content.source.toJson(),
            thumbnailJson = type.content.info?.thumbnailSource?.toJson(),
            width = type.content.info?.width?.toInt() ?: 0,
            height = type.content.info?.height?.toInt() ?: 0,
            caption = type.content.caption,
            filename = type.content.filename,
            mime = type.content.info?.mimetype ?: "image/jpeg",
        )
        is MessageType.Video -> UiContent.Video(
            sourceJson = type.content.source.toJson(),
            thumbnailJson = type.content.info?.thumbnailSource?.toJson(),
            width = type.content.info?.width?.toInt() ?: 0,
            height = type.content.info?.height?.toInt() ?: 0,
            durationMs = type.content.info?.duration?.toMillis() ?: 0L,
            caption = type.content.caption,
            filename = type.content.filename,
            mime = type.content.info?.mimetype ?: "video/mp4",
        )
        is MessageType.Audio -> UiContent.Audio(
            sourceJson = type.content.source.toJson(),
            filename = type.content.filename,
            mime = type.content.info?.mimetype ?: "audio/ogg",
            durationMs = type.content.info?.duration?.toMillis() ?: type.content.audio?.duration?.toMillis() ?: 0L,
            isVoice = type.content.voice != null,
            caption = type.content.caption,
            waveform = type.content.audio?.waveform?.let { w ->
                // Senders scale the waveform to 0..1024; normalise to the loudest bar.
                val max = (w.maxOfOrNull { it.toInt() } ?: 0).coerceAtLeast(1)
                w.map { it.toInt().toFloat() / max }
            }.orEmpty(),
        )
        is MessageType.File -> UiContent.File(
            sourceJson = type.content.source.toJson(),
            filename = type.content.filename,
            mime = type.content.info?.mimetype ?: "application/octet-stream",
            size = type.content.info?.size?.toLong() ?: 0L,
            caption = type.content.caption,
        )
        is MessageType.Location -> UiContent.Location(type.content.body, type.content.geoUri, type.content.description?.takeIf { it.isNotBlank() })
        is MessageType.Gallery -> UiContent.Text(type.content.body.ifBlank { Strings.str(R.string.gallery) }, type.content.formatted.html())
        is MessageType.Other -> UiContent.Text(body, null)
    }

    private fun org.matrix.rustcomponents.sdk.FormattedBody?.html(): String? =
        this?.takeIf { it.format is MessageFormat.Html }?.body

    private fun utdContent(msg: EncryptedMessage): UiContent.Encrypted {
        val cause = (msg as? EncryptedMessage.MegolmV1AesSha2)?.cause
        val historical = cause == UtdCause.HISTORICAL_MESSAGE_AND_BACKUP_IS_DISABLED ||
            cause == UtdCause.HISTORICAL_MESSAGE_AND_DEVICE_IS_UNVERIFIED
        return UiContent.Encrypted(utdReason(cause), historical)
    }

    private fun utdReason(cause: UtdCause?): String {
        return when (cause) {
            UtdCause.SENT_BEFORE_WE_JOINED -> Strings.str(R.string.you_don_t_have_access_to_this)
            UtdCause.VERIFICATION_VIOLATION -> Strings.str(R.string.not_shown_the_sender_s_verified)
            UtdCause.UNSIGNED_DEVICE, UtdCause.UNKNOWN_DEVICE -> Strings.str(R.string.not_shown_sent_from_an_unverified)
            UtdCause.HISTORICAL_MESSAGE_AND_BACKUP_IS_DISABLED -> Strings.str(R.string.older_message_turn_on_key_storage_in)
            UtdCause.HISTORICAL_MESSAGE_AND_DEVICE_IS_UNVERIFIED -> Strings.str(R.string.older_message_verify_this_device_to)
            UtdCause.WITHHELD_FOR_UNVERIFIED_OR_INSECURE_DEVICE -> Strings.str(R.string.the_sender_doesn_t_share_keys_with)
            UtdCause.WITHHELD_BY_SENDER -> Strings.str(R.string.the_sender_didn_t_share_the_key_for)
            else -> Strings.str(R.string.waiting_for_this_message_it_may_take)
        }
    }

    private fun shieldText(code: TimelineEventShieldStateCode) = when (code) {
        TimelineEventShieldStateCode.AUTHENTICITY_NOT_GUARANTEED -> Strings.str(R.string.the_authenticity_of_this_encrypted)
        TimelineEventShieldStateCode.UNKNOWN_DEVICE -> Strings.str(R.string.sent_from_an_unknown_or_deleted)
        TimelineEventShieldStateCode.UNSIGNED_DEVICE -> Strings.str(R.string.sent_from_a_device_its_owner_hasn_t)
        TimelineEventShieldStateCode.UNVERIFIED_IDENTITY -> Strings.str(R.string.sent_by_an_unverified_user)
        TimelineEventShieldStateCode.VERIFICATION_VIOLATION -> Strings.str(R.string.the_sender_s_verified_identity_has)
        TimelineEventShieldStateCode.MISMATCHED_SENDER -> Strings.str(R.string.the_sender_of_this_event_doesn_t)
        TimelineEventShieldStateCode.SENT_IN_CLEAR -> Strings.str(R.string.not_encrypted)
    }

    // endregion

    // region actions

    private fun TimelineEntry.Message.id(): EventOrTransactionId? = when {
        eventId != null -> EventOrTransactionId.EventId(eventId)
        transactionId != null -> EventOrTransactionId.TransactionId(transactionId)
        else -> null
    }

    private fun launchAction(block: suspend (Timeline) -> Unit) {
        val t = timeline ?: return
        scope.launch { runCatching { block(t) }.onFailure { _error.value = it.userMessage() } }
    }

    fun clearError() { _error.value = null }

    fun paginateBack() {
        if (_paginating.value || _atStart.value) return
        val t = timeline ?: return
        _paginating.value = true
        scope.launch {
            runCatching { _atStart.value = t.paginateBackwards(30u) }
            _paginating.value = false
        }
    }

    private var paginatingForward = false

    /** In an event-focused timeline, loads newer messages when scrolled to the bottom. */
    fun paginateForward() {
        if (focusEventId == null || paginatingForward) return
        val t = timeline ?: return
        paginatingForward = true
        scope.launch {
            runCatching { t.paginateForwards(30u) }
            paginatingForward = false
        }
    }

    fun send(text: String, replyTo: String?, mentions: List<String>, emote: Boolean = false) = launchAction { t ->
        val base = if (emote) messageEventContentFromMarkdownAsEmote(text) else messageEventContentFromMarkdown(text)
        val content = base.withMentions(Mentions(userIds = mentions.distinct(), room = text.contains("@room")))
        if (replyTo != null) t.sendReply(content, replyTo) else t.send(content)
    }

    fun edit(message: TimelineEntry.Message, text: String, mentions: List<String>) = launchAction { t ->
        var item = message
        _refusedEdits.sending(item.key, text, mentions)
        runCatching {
            if (item.isStandIn) {
                item = loadBackTo(t, item.eventId.orEmpty()) ?: throw EditNotLoadedException()
                _refusedEdits.sending(item.key, text, mentions)
            }
            val id = item.id() ?: return@launchAction
            // Text sent as the edit of a picture or a file would take its place. It can only be the caption.
            val media = item.content is UiContent.Image || item.content is UiContent.Video || item.content is UiContent.Audio || item.content is UiContent.File
            if (media) t.edit(id, EditedContent.MediaCaption(text.ifBlank { null }, null, null))
            else t.edit(id, EditedContent.RoomMessage(messageEventContentFromMarkdown(text).withMentions(Mentions(mentions.distinct(), false))))
        }.onFailure {
            // Not even queued, so it can't go out later.
            if (it !is kotlinx.coroutines.CancellationException) _refusedEdits.refused(item, queued = false)
            throw it
        }
    }

    /** The message with [eventId], for which older messages are loaded until it's there. Null when it doesn't turn up. */
    private suspend fun loadBackTo(t: Timeline, eventId: String): TimelineEntry.Message? {
        fun find() = _entries.value.firstOrNull { it is TimelineEntry.Message && it.eventId == eventId } as? TimelineEntry.Message
        var start = false
        repeat(60) {
            // What was loaded shows up here a moment later.
            kotlinx.coroutines.withTimeoutOrNull(1_000) { _entries.first { find() != null } }
            find()?.let { return it }
            if (start) return null
            start = t.paginateBackwards(50u)
        }
        return find()
    }

    /** Takes a refused edit out of the library, so the message shows again what the others see. Its text then waits in [refusedEdits]. */
    fun takeBack(edit: RefusedEdit) {
        scope.launch {
            _refusedEdits.takeBack(edit) {
                val id = edit.item.id()
                id != null && runCatching { timeline?.abortSend(id, org.matrix.rustcomponents.sdk.SendTarget.Edit) }.getOrNull() == true
            }
        }
    }

    /** The text of a refused edit is back in the message box. */
    fun isBack(edit: RefusedEdit) = _refusedEdits.done(edit.item.key)

    fun editCaption(item: TimelineEntry.Message, caption: String) = launchAction { t ->
        val id = item.id() ?: return@launchAction
        _refusedEdits.sending(item.key, caption, emptyList())
        t.edit(id, EditedContent.MediaCaption(caption.ifBlank { null }, null, null))
    }

    fun toggleReaction(item: TimelineEntry.Message, key: String) = launchAction { t ->
        item.id()?.let { t.toggleReaction(it, key) }
        // Remember what you react with, so it comes first in the quick reactions (synced with Element).
        if (item.reactions.none { it.key == key && it.mine }) runCatching { session.client.addRecentEmoji(key) }
    }

    /** Your recently used reaction emojis, most recent first (shared with other Matrix apps through account data). */
    suspend fun recentEmojis(): List<String> = runCatching {
        kotlinx.coroutines.withContext(Dispatchers.IO) { session.client.getRecentEmojis().map { it.emoji } }
    }.getOrDefault(emptyList())

    fun redact(item: TimelineEntry.Message, reason: String? = null) = launchAction { t ->
        // Deleting gives nobody a key: past the queue, or it would wait too.
        if (item.eventId != null && session.hold.holds(room)) room.redact(item.eventId, reason)
        else item.id()?.let { t.redactEvent(it, reason) }
    }

    fun retry(item: TimelineEntry.Message) = launchAction {
        // After a failed send the SDK pauses this chat's send queue; switch it back on, or a retry does nothing.
        runCatching { session.hold.open(room) }
        val handle = failedHandles.remove(item.key) ?: return@launchAction
        // When that didn't work, the handle goes back, so that another tap can try again.
        try { handle.tryResend() } catch (e: Exception) { failedHandles.putIfAbsent(item.key, handle); throw e }
    }

    /** Tries every failed message in this chat again, oldest first. */
    fun retryAll() = launchAction {
        runCatching { session.hold.open(room) }
        val failed = _entries.value.filterIsInstance<TimelineEntry.Message>().filter { it.status == SendStatus.FAILED }
        for (item in failed) {
            val handle = failedHandles.remove(item.key) ?: continue
            runCatching { handle.tryResend() }.onFailure { failedHandles.putIfAbsent(item.key, handle) }
        }
    }

    fun cancelSend(item: TimelineEntry.Message) = launchAction {
        if (failedHandles.remove(item.key)?.abort(null) == true) (item.content as? UiContent.Audio)?.let { UnsentVoice.sent(it.filename) }
    }

    /** Takes back a message that still waits ([SendHold]). */
    fun cancelWaiting(item: TimelineEntry.Message) = launchAction { t ->
        if (item.eventId != null) return@launchAction
        t.redactEvent(item.id() ?: return@launchAction, null)
        (item.content as? UiContent.Audio)?.let { UnsentVoice.sent(it.filename) }
    }

    private val _pollsBusy = MutableStateFlow<Set<String>>(emptySet())
    /** The polls whose vote or end is being sent. */
    val pollsBusy: StateFlow<Set<String>> = _pollsBusy.asStateFlow()

    fun vote(pollEventId: String, answerId: String) =
        toPoll(pollEventId, "org.matrix.msc3381.poll.response", R.string.vote_not_sent) { put(it, JSONObject().put("answers", JSONArray().put(answerId))) }

    fun endPoll(pollEventId: String) = toPoll(pollEventId, "org.matrix.msc3381.poll.end", R.string.poll_not_ended) {
        put(it, JSONObject()).put("org.matrix.msc1767.text", Strings.str(R.string.the_poll_has_ended))
    }

    /**
     * Sends straight to the server, one at a time for each poll. In the library's queue a refused vote stays in front of everything written
     * after it, for good, and a poll has no way to show that. Goes on when the chat is left meanwhile.
     */
    private fun toPoll(pollEventId: String, type: String, notSent: Int, content: JSONObject.(String) -> Unit) {
        if (pollEventId in _pollsBusy.getAndUpdate { it + pollEventId }) return
        val id = room.id()
        com.vknxworks.chatctrl.ChatCtrlApp.graph.scope.launch {
            try {
                val body = JSONObject().put("m.relates_to", JSONObject().put("rel_type", "m.reference").put("event_id", pollEventId)).apply { content(type) }
                // A room of its own: the page's is let go when the chat is left.
                val held = (session.getRoom(id) ?: error("")).use { r -> session.hold.holds(r).also { if (!it) r.sendRaw(type, body.toString()) } }
                if (held) _error.value = Strings.str(R.string.hold_poll)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                val reason = e.userMessage()
                _error.value = Strings.str(notSent) + if (reason.isBlank()) "" else " (${reason.take(200)})"
            } finally {
                _pollsBusy.update { it - pollEventId }
            }
        }
    }

    fun createPoll(question: String, answers: List<String>, disclosed: Boolean) = launchAction {
        it.createPoll(question, answers, 1u, if (disclosed) PollKind.DISCLOSED else PollKind.UNDISCLOSED)
    }

    fun pin(eventId: String, pin: Boolean) = launchAction { if (pin) it.pinEvent(eventId) else it.unpinEvent(eventId) }

    fun markAsRead() = launchAction { it.markAsRead(readReceiptType()) }

    /** Whether the newest message is on screen right now; then leaving the chat moves the "new messages" line. */
    @Volatile var seenLatest = false

    /** Moves the room's fully-read marker (the "new messages" line) to the newest message. */
    fun markFullyRead() {
        if (threadRootId != null || focusEventId != null || mediaOnly) return
        launchAction { it.markAsRead(ReceiptType.FULLY_READ) }
    }

    /**
     * Sends an m.location message for a spot picked on the map (a dropped pin): [geoUri] (`geo:lat,lon`), a text
     * body for apps that can't show maps and an optional [description].
     */
    fun sendLocation(geoUri: String, coordinates: String, description: String?, zoom: Int, replyTo: String?) = launchAction {
        val body = description?.let { Strings.str(R.string.location_body_described, it, geoUri) }
            ?: Strings.str(R.string.location_body_pin, coordinates, geoUri)
        it.sendLocation(body, geoUri, description, zoom.coerceIn(3, 20).toUByte(), AssetType.PIN, replyTo)
    }

    private val voiceKey = UnsentVoice.key(room.id(), threadRootId)

    /**
     * Sends a recorded voice message (shown with a waveform in Element and other clients). [UnsentVoice] keeps the
     * recording until the server has it; the file name, the same in the message, tells which one that is.
     */
    fun sendVoice(clip: UnsentVoice.Clip) {
        UnsentVoice.take(voiceKey, clip)
        val t = timeline ?: return UnsentVoice.keep(voiceKey, clip)
        // Not cut off when the chat is closed meanwhile: it could be sent and kept as unsent too.
        scope.launch(kotlinx.coroutines.NonCancellable + Dispatchers.IO) {
            runCatching {
                UnsentVoice.send(voiceKey, clip) {
                    val params = UploadParameters(
                        source = UploadSource.File(clip.file.absolutePath),
                        caption = null,
                        formattedCaption = null,
                        mentions = null,
                        inReplyTo = clip.replyTo,
                    )
                    t.sendVoiceMessage(
                        params,
                        AudioInfo(duration = java.time.Duration.ofMillis(clip.durationMs), size = clip.file.length().toULong(), mimetype = "audio/ogg"),
                        clip.waveform,
                    ).join()
                }
            }
        }
    }

    /**
     * Sends a copy of a message (text, picture, video, audio, file or location) to another chat. Media isn't
     * uploaded again: the copy points at the same file, with its key when it's encrypted. People mentioned in the
     * original aren't notified again. Throws when the message can't be forwarded or the chat isn't available.
     * True when the copy waits there ([SendHold]).
     */
    suspend fun forward(eventId: String, targetRoomId: String): Boolean = withContext(Dispatchers.IO) {
        val t = timeline ?: error(Strings.str(R.string.forward_failed))
        val event = t.getEventTimelineItemByEventId(eventId)
        val message = ((event.content as? TimelineItemContent.MsgLike)?.content?.kind as? MsgLikeKind.Message)?.content
            ?: error(Strings.str(R.string.forward_not_possible))
        val target = session.getRoom(targetRoomId) ?: error(Strings.str(R.string.forward_failed))
        target.use { r ->
            val held = session.hold.open(r)
            r.timeline().use { tt -> tt.send(contentWithoutRelationFromMessage(message.copy(mentions = null))) }
            held
        }
    }

    /** The event's raw JSON, for "View source". */
    suspend fun source(eventId: String): String? = withContext(Dispatchers.IO) {
        runCatching { timeline?.getEventTimelineItemByEventId(eventId)?.lazyProvider?.debugInfo()?.originalJson }.getOrNull()
    }

    /** The largest file the server accepts, in bytes, or null when it isn't known. */
    suspend fun maxUploadSize(): Long? = session.maxUploadSize()

    /** Copies a picked file into the cache and sends it as an image, video, audio clip or file. */
    fun sendAttachment(context: Context, uri: Uri, caption: String?, replyTo: String?) = launchAction { t ->
        sendOne(t, context, uri, caption, replyTo)
    }

    /**
     * Sends several files as separate messages (Matrix has one event per file), one after the other in the order
     * given. Each is copied, cleaned of photo location details and handed to the SDK's send queue before the next
     * one starts, and the send queue uploads them in that same order, one at a time, so they arrive in order.
     * [caption] and [replyTo] go on the first file only (see [AttachmentPlan]). A file that can't be read, is too
     * big or can't be queued doesn't stop the rest; afterwards one message says which ones weren't sent and why.
     * Files that fail later, while uploading, show under their own message with the reason and Retry as usual.
     */
    fun sendAttachments(context: Context, uris: List<Uri>, caption: String?, replyTo: String?) = launchAction { t ->
        val failed = mutableListOf<String>()
        uris.forEachIndexed { i, uri ->
            runCatching { sendOne(t, context, uri, AttachmentPlan.captionFor(i, caption), AttachmentPlan.replyFor(i, replyTo)) }
                .onFailure { e ->
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    failed += Strings.str(R.string.send_files_failed_item, nameOf(context, uri), e.userMessage())
                }
        }
        if (failed.isNotEmpty()) {
            // Set directly (not thrown): file names must not be mistaken for an error keyword or cut short.
            _error.value = Strings.plural(R.plurals.send_files_some_failed, failed.size, failed.size, uris.size) + "\n" + failed.joinToString("\n")
        }
    }

    private fun nameOf(context: Context, uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: (uri.lastPathSegment ?: "?")

    private suspend fun sendOne(t: Timeline, context: Context, uri: Uri, caption: String?, replyTo: String?) {
        // Shared/picked files must come from another app, never from our own private storage.
        if (!com.vknxworks.chatctrl.ui.isForeignContentUri(context, uri)) error(Strings.str(R.string.this_file_can_t_be_sent))
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: ("upload." + (MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"))
        val max = session.maxUploadSize()
        // Too big by the size the other app announces: refuse before copying anything.
        val announced = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
            }
        }.getOrNull()
        if (AttachmentPlan.tooBig(announced, max)) error(Strings.str(R.string.file_too_big_for_server, AttachmentPlan.formatSize(max ?: 0L)))
        OutgoingFiles.use(File(context.cacheDir, "upload"), name) { file ->
            fun copyIn() {
                resolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } } ?: error(Strings.str(R.string.couldn_t_read_the_file))
            }
            copyIn()
            // Checked on the real copy too (a shared file's announced size can be missing or wrong).
            if (AttachmentPlan.tooBig(file.length(), max)) {
                error(Strings.str(R.string.file_too_big_for_server, AttachmentPlan.formatSize(max ?: 0L)))
            }
            // A picture from "File" or shared by another app can still say where and when it was taken: strip
            // that first (JPEG, PNG, WebP). If the rewrite fails, the untouched original is copied again so the
            // send itself never breaks because of this.
            if (ExifStrip.strip(file, mime) == ExifStrip.Result.FAILED) copyIn()
            // Back once the library has taken its own copy.
            sendPrepared(t, file, mime, caption, replyTo)
        }
    }

    /** Sends a file that's already on disk (a downloaded GIF, for example). */
    fun sendLocalFile(file: File, mime: String, caption: String?, replyTo: String?) = launchAction { t ->
        sendPrepared(t, file, mime, caption, replyTo)
    }

    private suspend fun sendPrepared(t: Timeline, file: File, mime: String, caption: String?, replyTo: String?) {
        val params = UploadParameters(
            source = UploadSource.File(file.absolutePath),
            caption = caption?.takeIf { it.isNotBlank() },
            formattedCaption = null,
            mentions = null,
            inReplyTo = replyTo,
        )
        val handle = when {
            mime.startsWith("image/") -> {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, opts)
                t.sendImage(
                    params, null,
                    ImageInfo(
                        height = opts.outHeight.takeIf { it > 0 }?.toULong(),
                        width = opts.outWidth.takeIf { it > 0 }?.toULong(),
                        mimetype = mime,
                        size = file.length().toULong(),
                        thumbnailInfo = null,
                        thumbnailSource = null,
                        blurhash = null,
                        isAnimated = mime == "image/gif",
                    )
                )
            }
            mime.startsWith("video/") -> {
                val (w, h, d) = videoMeta(file)
                t.sendVideo(
                    params, null,
                    VideoInfo(
                        duration = java.time.Duration.ofMillis(d),
                        height = h.toULong(),
                        width = w.toULong(),
                        mimetype = mime,
                        size = file.length().toULong(),
                        thumbnailInfo = null,
                        thumbnailSource = null,
                        blurhash = null,
                    )
                )
            }
            mime.startsWith("audio/") -> t.sendAudio(
                params,
                AudioInfo(duration = java.time.Duration.ofMillis(videoMeta(file).third), size = file.length().toULong(), mimetype = mime),
            )
            else -> t.sendFile(params, FileInfo(mimetype = mime, size = file.length().toULong(), thumbnailInfo = null, thumbnailSource = null))
        }
        handle.join()
    }

    private fun videoMeta(file: File): Triple<Int, Int, Long> = runCatching {
        MediaMetadataRetriever().use { r ->
            r.setDataSource(file.absolutePath)
            val w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            Triple(w, h, d)
        }
    }.getOrDefault(Triple(0, 0, 0L))

    // endregion
}
