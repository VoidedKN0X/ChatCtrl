package com.vknxworks.chatctrl.matrix

/** A row in a room's timeline, already converted from the SDK's types. */
sealed interface TimelineEntry {
    val key: String

    data class Day(override val key: String, val timestamp: Long) : TimelineEntry
    data class ReadMarker(override val key: String) : TimelineEntry
    data class Start(override val key: String) : TimelineEntry
    /** An event that keeps its place in the list (the SDK's diffs count by position) but is never shown. */
    data class Hidden(override val key: String) : TimelineEntry
    data class Message(
        override val key: String,
        val eventId: String?,
        val transactionId: String?,
        val sender: String,
        val senderName: String,
        val senderAvatar: String?,
        val isOwn: Boolean,
        val timestamp: Long,
        val content: UiContent,
        val reactions: List<ReactionUi>,
        val reply: ReplyPreview?,
        val edited: Boolean,
        val status: SendStatus,
        val canReply: Boolean,
        val isEditable: Boolean,
        val threadReplies: Int,
        val threadLatest: String?,
        val readBy: List<String>,
        val shield: ShieldUi?,
        /** Who has read up to this message (their read receipt sits here), newest first. */
        val receipts: List<ReceiptUi> = emptyList(),
        /** Why sending failed, as the SDK reported it; only set while [status] is FAILED. */
        val sendError: String? = null,
        /** The server refused it: it stays first in line, and what is written after it waits until it is sent again or cancelled. */
        val refused: Boolean = false,
        /** How much of an attachment has been uploaded (0..1) while it is still sending; null when unknown. */
        val uploadProgress: Float? = null,
    ) : TimelineEntry {
        /** Not from the timeline: see [standIn]. */
        val isStandIn get() = key.startsWith(STAND_IN)

        /** Small grey centred line (joins, renames…) rather than a chat bubble. */
        val isStateLike get() = content is UiContent.Event
    }
}

enum class SendStatus { SENT, SENDING, FAILED }

/** A grey or red padlock warning on a message from an unverified or untrusted device. */
data class ShieldUi(val red: Boolean, val text: String)

data class ReceiptUi(val userId: String, val timestamp: Long?)

data class ReactionUi(val key: String, val count: Int, val mine: Boolean, val senders: List<String>)

data class ReplyPreview(val eventId: String, val senderName: String?, val text: String?)

data class PollAnswerUi(val id: String, val text: String, val votes: Int, val mine: Boolean)

sealed interface UiContent {
    data class Text(val body: String, val html: String?, val kind: TextKind = TextKind.TEXT) : UiContent
    data class Image(
        val sourceJson: String,
        val thumbnailJson: String?,
        val width: Int,
        val height: Int,
        val caption: String?,
        val filename: String,
        val mime: String,
        val isSticker: Boolean = false,
    ) : UiContent
    data class Video(
        val sourceJson: String,
        val thumbnailJson: String?,
        val width: Int,
        val height: Int,
        val durationMs: Long,
        val caption: String?,
        val filename: String,
        val mime: String,
    ) : UiContent
    data class Audio(
        val sourceJson: String,
        val filename: String,
        val mime: String,
        val durationMs: Long,
        val isVoice: Boolean,
        val caption: String?,
        /** Loudness bars 0–1 from the sender, for voice messages. */
        val waveform: List<Float> = emptyList(),
    ) : UiContent
    data class File(val sourceJson: String, val filename: String, val mime: String, val size: Long, val caption: String?) : UiContent
    /** A location; [live] is set for a live location share (its [geoUri] is then the latest position, or blank). */
    data class Location(val body: String, val geoUri: String, val description: String? = null, val live: LiveShare? = null) : UiContent
    data class Poll(
        val question: String,
        val answers: List<PollAnswerUi>,
        val totalVotes: Int,
        val maxSelections: Int,
        val ended: Boolean,
        val disclosed: Boolean,
    ) : UiContent
    data object Redacted : UiContent
    /** [historical]: an older message whose key would come from the key backup. */
    data class Encrypted(val reason: String, val historical: Boolean = false) : UiContent
    /** Room events shown as a line of text: membership, profile and state changes. */
    data class Event(val text: String) : UiContent
    data class Unsupported(val text: String) : UiContent
}

enum class TextKind { TEXT, NOTICE, EMOTE }

/**
 * A live location share (MSC3489): when it started, how long it runs, whether its sender still marks it as live,
 * and when the latest position came in (null before the first one).
 */
data class LiveShare(val startTs: Long, val timeoutMs: Long, val liveFlag: Boolean, val lastTs: Long?) {
    val endsAt: Long get() = startTs + timeoutMs
    /** Still running at [now]: not stopped by its sender and not past its end time. */
    fun isLiveAt(now: Long): Boolean = liveFlag && now < endsAt
}

private const val STAND_IN = "standin:"

/**
 * In place of a message that isn't loaded (yet), for the draft of an edit or a reply: it knows which message it is, so
 * the draft never becomes a new message of its own.
 */
fun standIn(eventId: String, text: String, own: Boolean) = TimelineEntry.Message(
    key = STAND_IN + eventId, eventId = eventId, transactionId = null, sender = "", senderName = "…", senderAvatar = null,
    isOwn = own, timestamp = 0, content = UiContent.Text(text, null), reactions = emptyList(), reply = null, edited = false,
    status = SendStatus.SENT, canReply = true, isEditable = own, threadReplies = 0, threadLatest = null,
    readBy = emptyList(), shield = null,
)
