package com.vknxworks.chatctrl.ui.room

import androidx.compose.ui.res.pluralStringResource
import com.vknxworks.chatctrl.ui.CtrlColors
import com.vknxworks.chatctrl.ui.CtrlShapes
import com.vknxworks.chatctrl.ui.CtrlType
import com.vknxworks.chatctrl.ui.components.CtrlProgress
import androidx.compose.foundation.background
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MyLocation
import com.vknxworks.chatctrl.ui.location.display
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.vknxworks.chatctrl.data.BubbleStyle
import com.vknxworks.chatctrl.matrix.MxcImage
import com.vknxworks.chatctrl.matrix.ReactionUi
import com.vknxworks.chatctrl.matrix.SendStatus
import com.vknxworks.chatctrl.matrix.TextKind
import com.vknxworks.chatctrl.matrix.TimelineEntry
import com.vknxworks.chatctrl.matrix.UiContent
import com.vknxworks.chatctrl.ui.Avatar
import com.vknxworks.chatctrl.ui.formatDuration
import com.vknxworks.chatctrl.ui.formatSize
import com.vknxworks.chatctrl.ui.senderColor
import com.vknxworks.chatctrl.ui.timeOfDay
import androidx.compose.ui.res.stringResource
import com.vknxworks.chatctrl.Strings
import com.vknxworks.chatctrl.R

/** Callbacks a message row can trigger. */
class MessageActions(
    val onLongPress: (TimelineEntry.Message) -> Unit,
    val onReact: (TimelineEntry.Message, String) -> Unit,
    val onOpenMedia: (TimelineEntry.Message) -> Unit,
    val onOpenUser: (String) -> Unit,
    val onOpenThread: (TimelineEntry.Message) -> Unit,
    val onJumpToReply: (String) -> Unit,
    val onVote: (TimelineEntry.Message, String) -> Unit,
    /** The polls whose vote or end is being sent: another tap waits until the server answered. */
    val pollsBusy: Set<String> = emptySet(),
    val onRetry: (TimelineEntry.Message) -> Unit,
    /** This device isn't verified, so it can't get keys from your other devices or the backup. */
    val deviceUnverified: Boolean = false,
    /** Key storage is set up but this device doesn't have the recovery key yet. */
    val recoveryIncomplete: Boolean = false,
    val onFixDecryption: () -> Unit = {},
    /** Play or pause an audio clip or voice message inline. */
    val onToggleAudio: (TimelineEntry.Message) -> Unit = {},
    /** Loads a link preview through the homeserver; null when previews are off for this chat. */
    val loadPreview: (suspend (String) -> com.vknxworks.chatctrl.matrix.LinkPreview?)? = null,
    val onOpenLink: (String) -> Unit = {},
    /** A formatted link whose text shows a different address than where it really goes: (real URL, shown text). */
    val onSuspiciousLink: (String, String) -> Unit = { _, _ -> },
    /** Swipe right on a message to reply; null where you can't post. */
    val onSwipeReply: ((TimelineEntry.Message) -> Unit)? = null,
    /** Double-tapping a message reacts with this emoji; null turns it off. */
    val doubleTapReaction: String? = null,
    /** Show small pictures of who has read up to each message. */
    val showReceipts: Boolean = false,
    /** Name and picture for a user ID, from the room's member list. */
    val member: (String) -> com.vknxworks.chatctrl.matrix.MemberInfo? = { null },
    val onShowReceipts: (TimelineEntry.Message) -> Unit = {},
)

/** The accent for details inside a bubble: the accent itself, or the bubble's text colour on an accent bubble. */
@Composable
@androidx.compose.runtime.ReadOnlyComposable
private fun accentOn(onBubble: Color): Color = if (onBubble == CtrlColors.OnAccent) onBubble else CtrlColors.AccentText

/** The chat bubble design picked in Settings › Appearance; provided by the room screen. */
val LocalBubbleStyle = androidx.compose.runtime.staticCompositionLocalOf { BubbleStyle.MODERN }
/** Profile pictures next to every message group, in DMs and next to your own messages too. */
val LocalChatAvatars = androidx.compose.runtime.staticCompositionLocalOf { true }

@Composable
fun MessageRow(
    item: TimelineEntry.Message,
    showSender: Boolean,
    isDm: Boolean,
    actions: MessageActions,
    highlighted: Boolean = false,
    /** Last message of a run from the same sender: it carries the profile picture and the bubble tail. */
    lastInGroup: Boolean = true,
) {
    if (item.isStateLike) {
        Text(
            (item.content as UiContent.Event).text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 4.dp),
        )
        return
    }
    val style = LocalBubbleStyle.current
    val cs = MaterialTheme.colorScheme
    val flat = style == BubbleStyle.FLAT
    // In the flat layout everything sits on the left, so your own messages need a name and avatar too.
    val own = item.isOwn && !flat
    val avatars = LocalChatAvatars.current
    val withAvatar = flat || avatars || (!own && !isDm)
    // Names are only needed where several people talk; a DM's avatar says enough.
    val withName = flat || (!own && !isDm)
    // Ctrl bubbles: yours in the accent with #08080A text, everyone else's on the surface with a 1 dp border.
    val bubbleColor = when {
        highlighted -> cs.tertiaryContainer
        flat || style == BubbleStyle.OUTLINED -> Color.Transparent
        own -> CtrlColors.Accent
        else -> CtrlColors.Surface
    }
    val onBubble = when {
        highlighted -> cs.onTertiaryContainer
        flat || style == BubbleStyle.OUTLINED -> cs.onSurface
        own -> CtrlColors.OnAccent
        else -> CtrlColors.Text
    }
    val shape = when (style) {
        BubbleStyle.MODERN, BubbleStyle.VIVID, BubbleStyle.OUTLINED -> RoundedCornerShape(CtrlShapes.Bubble)
        // Round keeps the small tail on the last bubble of a run.
        BubbleStyle.ROUND -> RoundedCornerShape(
            topStart = 22.dp, topEnd = 22.dp,
            bottomStart = if (own || !lastInGroup) 22.dp else 6.dp,
            bottomEnd = if (!own || !lastInGroup) 22.dp else 6.dp,
        )
        BubbleStyle.SHARP -> RoundedCornerShape(6.dp)
        BubbleStyle.FLAT -> RoundedCornerShape(10.dp)
    }
    val border = when {
        highlighted || flat -> null
        style == BubbleStyle.OUTLINED -> androidx.compose.foundation.BorderStroke(1.dp, if (own) CtrlColors.AccentText else CtrlColors.Border)
        !own -> androidx.compose.foundation.BorderStroke(1.dp, CtrlColors.Border)
        else -> null
    }
    val isMedia = item.content is UiContent.Image || item.content is UiContent.Video
    val bigEmoji = (item.content as? UiContent.Text)?.let { it.html == null && isOnlyEmoji(it.body) } == true

    // Swipe a message to the right to reply to it, like other chat apps.
    val swipeReply = actions.onSwipeReply?.takeIf { item.canReply && item.eventId != null }
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val threshold = with(density) { 64.dp.toPx() }
    var swipe by remember(item.key) { mutableFloatStateOf(0f) }
    var armed by remember(item.key) { mutableStateOf(false) }
    val swipeScope = rememberCoroutineScope()
    val currentSwipeReply by androidx.compose.runtime.rememberUpdatedState(swipeReply)
    fun settle() {
        armed = false
        swipeScope.launch { animate(swipe, 0f, animationSpec = spring(dampingRatio = 0.75f, stiffness = 500f)) { v, _ -> swipe = v } }
    }
    Box(
        Modifier.fillMaxWidth().then(
            if (swipeReply == null) Modifier
            else Modifier.pointerInput(item.key) {
                detectHorizontalDragGestures(
                    onDragEnd = { if (swipe >= threshold) currentSwipeReply?.invoke(item); settle() },
                    onDragCancel = { settle() },
                ) { change, drag ->
                    // Past the trigger point it pulls harder, so it's clear the reply is armed.
                    val resistance = if (swipe >= threshold && drag > 0) 0.25f else 1f
                    swipe = (swipe + drag * resistance).coerceIn(0f, threshold * 1.5f)
                    if (!armed && swipe >= threshold) {
                        armed = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    } else if (armed && swipe < threshold) armed = false
                    change.consume()
                }
            }
        ),
    ) {
        if (swipe > 0f) {
            val progress = (swipe / threshold).coerceIn(0f, 1f)
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 16.dp)
                    .size(34.dp)
                    .graphicsLayer { alpha = progress; scaleX = 0.5f + 0.5f * progress; scaleY = scaleX }
                    .background(if (armed) CtrlColors.Accent else cs.surfaceContainerHigh, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Outlined.Reply, null, Modifier.size(18.dp), tint = if (armed) CtrlColors.OnAccent else cs.onSurfaceVariant)
            }
        }
        Row(
            Modifier.offset { IntOffset(swipe.roundToInt(), 0) }.fillMaxWidth().padding(
                start = 8.dp, end = 8.dp,
                top = if (showSender) (if (flat) 10.dp else 8.dp) else (if (style == BubbleStyle.SHARP) 0.dp else 1.dp),
                bottom = 1.dp,
            ),
            horizontalArrangement = if (own) Arrangement.End else Arrangement.Start,
            // Bubble layouts put the picture level with the last message of a run; the flat layout keeps it by the name at the top.
            verticalAlignment = if (flat) Alignment.Top else Alignment.Bottom,
        ) {
            val avatarSize = if (flat) 36.dp else 32.dp
            // One picture per group of messages from the same person: by the last bubble, or by the name in the flat layout.
            val avatarHere = if (flat) showSender else lastInGroup
            @Composable
            fun SenderAvatar() {
                if (avatarHere) {
                    Box(Modifier.clip(com.vknxworks.chatctrl.ui.avatarShape(avatarSize)).clickable { actions.onOpenUser(item.sender) }) {
                        Avatar(item.senderName, item.senderAvatar, item.sender, size = avatarSize)
                    }
                } else {
                    Spacer(Modifier.width(avatarSize))
                }
            }
            if (withAvatar && !own) {
                SenderAvatar()
                Spacer(Modifier.width(if (flat) 10.dp else 6.dp))
            }
            Column(
                horizontalAlignment = if (own) Alignment.End else Alignment.Start,
                modifier = if (flat) Modifier.weight(1f) else Modifier.widthIn(max = 320.dp),
            ) {
                if (showSender && withName) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = if (flat) 0.dp else 12.dp, bottom = 2.dp)) {
                        Text(
                            if (flat && item.isOwn) stringResource(R.string.you_title) else item.senderName,
                            style = MaterialTheme.typography.labelLarge,
                            color = com.vknxworks.chatctrl.ui.senderNameColor(item.sender),
                            modifier = Modifier.clickable { actions.onOpenUser(item.sender) },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (flat) {
                            Spacer(Modifier.width(8.dp))
                            Text(timeOfDay(item.timestamp), style = CtrlType.Meta.copy(fontSize = 11.sp), color = cs.onSurfaceVariant)
                        }
                    }
                }
                // Double-tap to react: the emoji pops up over the bubble.
                val tapReaction = actions.doubleTapReaction?.takeIf {
                    item.eventId != null && item.content !is UiContent.Redacted && item.status == SendStatus.SENT
                }
                val pop = remember(item.key) { androidx.compose.animation.core.Animatable(0f) }
                val popScope = rememberCoroutineScope()
                Box(contentAlignment = Alignment.Center) {
                Surface(
                    color = if (bigEmoji) Color.Transparent else bubbleColor,
                    contentColor = onBubble,
                    shape = shape,
                    border = if (bigEmoji) null else border,
                    modifier = Modifier.clip(shape).combinedClickable(
                        onClick = {
                            // "Tap to retry" stands under a picture or a file too.
                            if (item.status == SendStatus.FAILED) actions.onRetry(item) else when (item.content) {
                                is UiContent.Image, is UiContent.Video, is UiContent.Audio, is UiContent.File, is UiContent.Location -> actions.onOpenMedia(item)
                                else -> Unit
                            }
                        },
                        onLongClick = { actions.onLongPress(item) },
                        onDoubleClick = tapReaction?.let { emoji ->
                            {
                                // Only add: a second double-tap shouldn't quietly take the reaction away.
                                if (item.reactions.none { it.key == emoji && it.mine }) actions.onReact(item, emoji)
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                popScope.launch {
                                    pop.snapTo(0.01f)
                                    pop.animateTo(1f, androidx.compose.animation.core.tween(700, easing = androidx.compose.animation.core.LinearEasing))
                                    pop.snapTo(0f)
                                }
                            }
                        },
                    ),
                ) {
                    Column(Modifier.padding(if (isMedia && !flat) 4.dp else 0.dp)) {
                        item.reply?.let { r ->
                            ReplyQuote(
                                r.senderName, r.text, onBubble,
                                Modifier.padding(start = if (flat) 0.dp else 8.dp, end = 8.dp, top = if (flat) 2.dp else 8.dp).clickable { actions.onJumpToReply(r.eventId) },
                            )
                        }
                        MessageBody(item, onBubble, bigEmoji, actions, flat)
                        Row(
                            Modifier.align(if (flat) Alignment.Start else Alignment.End).padding(end = 10.dp, bottom = if (flat) 2.dp else 6.dp, start = if (flat) 0.dp else 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            item.shield?.let {
                                Icon(
                                    Icons.Outlined.Shield, it.text, Modifier.size(12.dp),
                                    tint = if (it.red) cs.error else onBubble.copy(alpha = 0.6f),
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            if (item.edited) {
                                Text(if (flat) stringResource(R.string.edited_2) else stringResource(R.string.edited_dot) + " ", style = MaterialTheme.typography.labelSmall, color = onBubble.copy(alpha = 0.6f))
                            }
                            if (!flat) Text(timeOfDay(item.timestamp), style = CtrlType.Meta.copy(fontSize = 11.sp), color = onBubble.copy(alpha = 0.6f))
                            if (item.isOwn) {
                                Spacer(Modifier.width(4.dp))
                                when (item.status) {
                                    SendStatus.SENDING -> Icon(Icons.Outlined.AccessTime, stringResource(R.string.sending), Modifier.size(12.dp), tint = onBubble.copy(alpha = 0.6f))
                                    SendStatus.FAILED -> Icon(Icons.Outlined.ErrorOutline, stringResource(R.string.not_sent_tap_to_retry), Modifier.size(14.dp), tint = cs.error)
                                    SendStatus.SENT -> if (!flat || item.readBy.isNotEmpty()) Icon(
                                        Icons.Outlined.Done, if (item.readBy.isNotEmpty()) stringResource(R.string.read) else stringResource(R.string.sent), Modifier.size(12.dp),
                                        tint = if (item.readBy.isNotEmpty()) (if (bubbleColor == CtrlColors.Accent) onBubble else cs.primary) else onBubble.copy(alpha = 0.6f),
                                    )
                                }
                            }
                        }
                    }
                }
                if (pop.value > 0f && tapReaction != null) {
                    val t = pop.value
                    // Grow in with a little overshoot, hold, then float up and fade.
                    val scale = when {
                        t < 0.25f -> 0.4f + 0.9f * (t / 0.25f)
                        t < 0.4f -> 1.3f - 0.3f * ((t - 0.25f) / 0.15f)
                        else -> 1f
                    }
                    Text(
                        tapReaction,
                        fontSize = 44.sp,
                        modifier = Modifier.graphicsLayer {
                            scaleX = scale; scaleY = scale
                            alpha = if (t < 0.7f) 1f else 1f - (t - 0.7f) / 0.3f
                            translationY = if (t < 0.6f) 0f else -60f * (t - 0.6f) / 0.4f
                        },
                    )
                }
                }
                if (item.status == SendStatus.SENDING) {
                    item.uploadProgress?.let { p ->
                        CtrlProgress(
                            progress = { p },
                            modifier = Modifier.width(160.dp).padding(4.dp).semantics { contentDescription = Strings.str(R.string.uploading_percent, (p * 100).toInt()) },
                        )
                    }
                }
                if (item.status == SendStatus.FAILED) {
                    Text(stringResource(if (item.refused) R.string.not_sent_others_wait else R.string.not_sent_tap_to_retry_hold_for), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.clip(shape).combinedClickable(onClick = { actions.onRetry(item) }, onLongClick = { actions.onLongPress(item) }).padding(4.dp))
                    item.sendError?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp)) }
                }
                if (item.reactions.isNotEmpty()) {
                    ReactionsRow(item.reactions, own) { actions.onReact(item, it) }
                }
                if (item.threadReplies > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CtrlColors.Surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, CtrlColors.Border),
                        modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(12.dp)).clickable { actions.onOpenThread(item) },
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Forum, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                item.threadLatest?.let { pluralStringResource(R.plurals.thread_replies_latest, item.threadReplies, item.threadReplies, it) } ?: pluralStringResource(R.plurals.thread_replies, item.threadReplies, item.threadReplies),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (actions.showReceipts && item.receipts.isNotEmpty()) {
                    ReadReceipts(
                        item.receipts, actions.member,
                        Modifier.align(Alignment.End).padding(top = 3.dp, end = 2.dp)
                            .clip(RoundedCornerShape(10.dp)).clickable { actions.onShowReceipts(item) },
                    )
                }
            }
            if (withAvatar && own) {
                Spacer(Modifier.width(6.dp))
                SenderAvatar()
            }
        }
    }
}

/** Overlapping pictures of who has read up to here, as in Element X; "+3" when there are more. */
@Composable
private fun ReadReceipts(
    receipts: List<com.vknxworks.chatctrl.matrix.ReceiptUi>,
    member: (String) -> com.vknxworks.chatctrl.matrix.MemberInfo?,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val shown = receipts.take(4)
    Row(modifier.padding(horizontal = 2.dp, vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy((-5).dp)) {
            shown.forEach { r ->
                val m = member(r.userId)
                Box(Modifier.size(19.dp).background(cs.surface, androidx.compose.foundation.shape.CircleShape).padding(1.5.dp)) {
                    Avatar(m?.name ?: r.userId, m?.avatarUrl, r.userId, size = 16.dp)
                }
            }
        }
        if (receipts.size > shown.size) {
            Spacer(Modifier.width(3.dp))
            Text("+${receipts.size - shown.size}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
    }
}

@Composable
private fun MessageBody(item: TimelineEntry.Message, onBubble: Color, bigEmoji: Boolean, actions: MessageActions, flat: Boolean = false) {
    // Without a bubble there's nothing to inset from, so text lines up with the sender's name.
    val pad = if (flat) Modifier.padding(end = 12.dp, top = 1.dp, bottom = 2.dp)
    else Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 2.dp)
    when (val c = item.content) {
        is UiContent.Text -> {
            val text = remember(c.body, c.html) { formatText(c.body, c.html, actions.onSuspiciousLink) }
            when {
                bigEmoji -> Text(c.body, fontSize = 40.sp, lineHeight = 48.sp, modifier = Modifier.padding(4.dp))
                c.kind == TextKind.EMOTE -> Text(
                    buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("* ${item.senderName} ") }; append(text) },
                    style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic), modifier = pad,
                )
                c.kind == TextKind.NOTICE -> Text(text, style = MaterialTheme.typography.bodyLarge, color = onBubble.copy(alpha = 0.8f), modifier = pad)
                else -> Column {
                    Text(text, style = MaterialTheme.typography.bodyLarge, modifier = pad)
                    val loader = actions.loadPreview
                    val link = remember(c.body) { com.vknxworks.chatctrl.matrix.LinkPreviews.firstUrl(c.body) }
                    if (loader != null && link != null) LinkPreviewCard(link, onBubble, loader, actions.onOpenLink)
                }
            }
        }
        is UiContent.Image -> {
            val ratio = if (c.width > 0 && c.height > 0) (c.width.toFloat() / c.height).coerceIn(0.5f, 2.2f) else 1.3f
            Column {
                AsyncImage(
                    // GIFs load the original so they animate; other pictures use a thumbnail.
                    model = remember(c.sourceJson) {
                        if (c.mime == "image/gif" || c.isSticker) MxcImage(sourceJson = c.sourceJson)
                        else MxcImage(sourceJson = c.thumbnailJson ?: c.sourceJson, size = if (c.thumbnailJson != null) 0 else 800)
                    },
                    contentDescription = c.caption ?: c.filename,
                    contentScale = if (c.isSticker) ContentScale.Fit else ContentScale.Crop,
                    modifier = Modifier
                        .width(if (c.isSticker) 160.dp else 260.dp)
                        .aspectRatio(ratio)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (c.isSticker) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant),
                )
                c.caption?.takeIf { it.isNotBlank() }?.let { Text(formatText(it, null), style = MaterialTheme.typography.bodyLarge, modifier = pad) }
            }
        }
        is UiContent.Video -> {
            val ratio = if (c.width > 0 && c.height > 0) (c.width.toFloat() / c.height).coerceIn(0.5f, 2.2f) else 16f / 9f
            Column {
                Box(
                    Modifier.width(260.dp).aspectRatio(ratio).clip(RoundedCornerShape(14.dp)).background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    c.thumbnailJson?.let {
                        AsyncImage(model = remember(it) { MxcImage(sourceJson = it) }, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSizeSafe())
                    }
                    Icon(Icons.Outlined.PlayCircle, stringResource(R.string.play), Modifier.size(56.dp), tint = Color.White)
                    if (c.durationMs > 0) {
                        Text(
                            formatDuration(c.durationMs),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                c.caption?.takeIf { it.isNotBlank() }?.let { Text(formatText(it, null), style = MaterialTheme.typography.bodyLarge, modifier = pad) }
            }
        }
        is UiContent.Audio -> AudioRow(item.key, c, onBubble) { actions.onToggleAudio(item) }
        is UiContent.File -> AttachmentRow(
            icon = Icons.Outlined.AttachFile,
            title = c.filename,
            subtitle = listOf(formatSize(c.size), c.mime.substringAfter('/').uppercase()).filter { it.isNotBlank() }.joinToString(stringResource(R.string.list_separator)),
            onBubble = onBubble,
            caption = c.caption,
        )
        is UiContent.Location -> if (c.live != null) LiveLocationRow(c, c.live, onBubble) else AttachmentRow(
            Icons.Outlined.Place,
            c.description ?: stringResource(R.string.location_3),
            com.vknxworks.chatctrl.ui.location.parseGeoUri(c.geoUri)?.let { "${it.display()} · ${stringResource(R.string.location_tap_to_view)}" }
                ?: c.geoUri.removePrefix("geo:").substringBefore(';'),
            onBubble,
            null,
        )
        is UiContent.Poll -> PollView(c, onBubble, busy = item.eventId in actions.pollsBusy) { answer -> actions.onVote(item, answer) }
        is UiContent.Redacted -> Row(pad, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Block, null, Modifier.size(16.dp), tint = onBubble.copy(alpha = 0.6f))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.message_deleted), style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = onBubble.copy(alpha = 0.7f))
        }
        is UiContent.Encrypted -> {
            // Pick the wording from the live state, so it changes as soon as this device is verified.
            val (text, action) = when {
                actions.deviceUnverified -> Strings.str(R.string.verify_this_device_to_read_this) to Strings.str(R.string.banner_verify)
                actions.recoveryIncomplete || c.historical -> Strings.str(R.string.enter_your_recovery_key_to_read) to Strings.str(R.string.enter_key)
                else -> c.reason to null
            }
            Column(pad) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Lock, null, Modifier.size(16.dp), tint = onBubble.copy(alpha = 0.6f))
                    Spacer(Modifier.width(6.dp))
                    Text(text, style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = onBubble.copy(alpha = 0.7f))
                }
                if (action != null) TextButton(onClick = actions.onFixDecryption) { Text(action) }
            }
        }
        is UiContent.Unsupported -> Text(c.text, style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = onBubble.copy(alpha = 0.7f), modifier = pad)
        is UiContent.Event -> Text(c.text, modifier = pad)
    }
}

/** Fills the parent Box without depending on BoxScope at the call site. */
private fun Modifier.matchParentSizeSafe(): Modifier = this.then(Modifier.fillMaxWidth().fillMaxHeight())

@Composable
private fun AttachmentRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onBubble: Color, caption: String?) {
    Column {
        Row(Modifier.padding(start = 10.dp, end = 12.dp, top = 10.dp, bottom = 4.dp).widthIn(min = 200.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(onBubble.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = onBubble)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f, fill = false)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.labelMedium, color = onBubble.copy(alpha = 0.7f))
            }
        }
        caption?.takeIf { it.isNotBlank() }?.let { Text(formatText(it, null), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) }
    }
}

/**
 * A live location share someone sent: whether it is still running and until when, and when the latest position came
 * in. Tap opens the latest position on the map.
 */
@Composable
private fun LiveLocationRow(
    c: UiContent.Location,
    live: com.vknxworks.chatctrl.matrix.LiveShare,
    onBubble: Color,
) {
    // Ticks while the share runs, so it turns into "ended" on time without a new event.
    val now by androidx.compose.runtime.produceState(System.currentTimeMillis(), live.endsAt, live.liveFlag) {
        while (live.liveFlag && value < live.endsAt) {
            kotlinx.coroutines.delay((live.endsAt - value).coerceIn(1_000L, 30_000L))
            value = System.currentTimeMillis()
        }
    }
    val running = live.isLiveAt(now)
    val status = when {
        running && live.lastTs != null -> stringResource(R.string.live_location_until_updated, timeOfDay(live.endsAt), timeOfDay(live.lastTs))
        running -> stringResource(R.string.live_location_until_waiting, timeOfDay(live.endsAt))
        live.lastTs != null -> stringResource(R.string.live_location_ended_last, timeOfDay(live.lastTs))
        else -> stringResource(R.string.live_location_ended)
    }
    AttachmentRow(
        if (running) Icons.Outlined.MyLocation else Icons.Outlined.LocationOff,
        c.description ?: stringResource(R.string.live_location_2),
        status,
        onBubble,
        null,
    )
}

@Composable
private fun PollView(poll: UiContent.Poll, onBubble: Color, busy: Boolean, onVote: (String) -> Unit) {
    val voted = poll.answers.any { it.mine }
    val showResults = poll.ended || (poll.disclosed && voted)
    Column(Modifier.padding(12.dp).widthIn(min = 240.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("📊 ${poll.question}", style = MaterialTheme.typography.titleSmall)
        poll.answers.forEach { a ->
            val fraction = if (poll.totalVotes > 0) a.votes.toFloat() / poll.totalVotes else 0f
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, if (a.mine) accentOn(onBubble) else onBubble.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                    .clickable(enabled = !poll.ended && !busy) { onVote(a.id) }
                    .padding(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text((if (a.mine) "✓ " else "") + a.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    if (showResults) Text("${a.votes}", style = CtrlType.Meta)
                }
                if (showResults) {
                    Spacer(Modifier.height(6.dp))
                    CtrlProgress(progress = { fraction }, modifier = Modifier.fillMaxWidth(), color = accentOn(onBubble), trackColor = onBubble.copy(alpha = 0.15f))
                }
            }
        }
        Text(
            when {
                busy -> Strings.str(R.string.sending)
                poll.ended -> Strings.plural(R.plurals.poll_final_votes, poll.totalVotes, poll.totalVotes)
                !poll.disclosed -> Strings.str(R.string.results_will_show_when_the_poll_ends)
                voted -> Strings.plural(R.plurals.poll_votes, poll.totalVotes, poll.totalVotes)
                else -> Strings.str(R.string.tap_an_answer_to_vote)
            },
            style = MaterialTheme.typography.labelSmall,
            color = onBubble.copy(alpha = 0.7f),
        )
    }
}

@Composable
fun ReplyQuote(senderName: String?, text: String?, onBubble: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(onBubble.copy(alpha = 0.08f))
            .height(IntrinsicSize.Min)
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(accentOn(onBubble)))
        Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Outlined.Reply, null, Modifier.size(12.dp), tint = accentOn(onBubble))
                Spacer(Modifier.width(4.dp))
                Text(senderName ?: stringResource(R.string.loading), style = MaterialTheme.typography.labelMedium, color = accentOn(onBubble), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(text ?: "", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, color = onBubble.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun ReactionsRow(reactions: List<ReactionUi>, own: Boolean, onClick: (String) -> Unit) {
    FlowRow(
        Modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, if (own) Alignment.End else Alignment.Start),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        reactions.forEach { r ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CtrlColors.Surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, if (r.mine) CtrlColors.AccentText else CtrlColors.Border),
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { onClick(r.key) },
            ) {
                Row(Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(r.key, fontSize = 15.sp)
                    if (r.count > 1) {
                        Spacer(Modifier.width(4.dp))
                        Text(r.count.toString(), style = CtrlType.Meta, color = if (r.mine) CtrlColors.AccentText else CtrlColors.Muted)
                    }
                }
            }
        }
    }
}

@Composable
fun DayDivider(ts: Long) {
    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text(
            com.vknxworks.chatctrl.ui.dayLabel(ts).uppercase(),
            style = CtrlType.Label,
            color = CtrlColors.Muted,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun ReadMarkerLine() {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(MaterialTheme.colorScheme.primary))
        Text("  " + stringResource(R.string.new_marker).uppercase() + "  ", style = CtrlType.Label, color = MaterialTheme.colorScheme.primary)
        Box(Modifier.weight(1f).height(1.dp).background(MaterialTheme.colorScheme.primary))
    }
}

private val urlRegex = Regex("""(https?://[^\s<>"]+[^\s<>".,;:!?)\]}'])|(\bmatrix:[^\s]+)""")

private val allowedLinkSchemes = setOf("http", "https", "matrix", "mailto")

// Compiled once: [shownHost] runs for every link in every formatted message.
private val schemePrefixRegex = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://")
private val bareHostRegex = Regex("^[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}(:\\d+)?([/?#].*)?$")

/** The host a piece of visible link text claims to point at ("example.com", "https://example.com/x"), or null. */
private fun shownHost(text: String): String? {
    val t = text.trim()
    if (t.isEmpty() || t.any { it.isWhitespace() }) return null
    val withScheme = if (schemePrefixRegex.containsMatchIn(t)) t
    else if (bareHostRegex.matches(t)) "https://$t"
    else return null
    return runCatching { android.net.Uri.parse(withScheme).host }.getOrNull()?.lowercase()?.removePrefix("www.")
}

/**
 * Keeps only links to http(s), matrix: and mailto: targets from formatted messages; anything else (intent:,
 * javascript:, content:, file: …) loses its link. When the visible text is a URL for a different host than
 * the real target, tapping goes through [onSuspiciousLink] so the real address can be shown first.
 */
private fun sanitiseLinks(source: AnnotatedString, linkStyle: TextLinkStyles, onSuspiciousLink: ((String, String) -> Unit)?): AnnotatedString {
    val links = source.getLinkAnnotations(0, source.length)
    if (links.isEmpty()) return source
    val builder = AnnotatedString.Builder(AnnotatedString(source.text, source.spanStyles, source.paragraphStyles))
    for (range in links) {
        val url = (range.item as? LinkAnnotation.Url)?.url?.trim() ?: continue
        val target = runCatching { android.net.Uri.parse(url) }.getOrNull() ?: continue
        val scheme = target.scheme?.lowercase() ?: continue
        if (scheme !in allowedLinkSchemes) continue
        val shown = source.text.substring(range.start, range.end)
        val claimed = shownHost(shown)
        val real = target.host?.lowercase()?.removePrefix("www.")
        val mismatch = claimed != null && claimed != real
        val listener = if (mismatch && onSuspiciousLink != null) LinkInteractionListener { onSuspiciousLink(url, shown) } else null
        builder.addLink(LinkAnnotation.Url(url, linkStyle, listener), range.start, range.end)
    }
    return builder.toAnnotatedString()
}

/** Message text with tappable links; HTML-formatted messages keep bold, italics, code and links. */
fun formatText(body: String, html: String?, onSuspiciousLink: ((String, String) -> Unit)? = null): AnnotatedString {
    val linkStyle = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Medium))
    if (html != null) {
        return runCatching { sanitiseLinks(AnnotatedString.fromHtml(html.replace("\n", "<br>"), linkStyles = linkStyle), linkStyle, onSuspiciousLink) }
            .getOrElse { AnnotatedString(body) }
    }
    return buildAnnotatedString {
        var last = 0
        for (m in urlRegex.findAll(body)) {
            append(body.substring(last, m.range.first))
            pushLink(LinkAnnotation.Url(m.value, linkStyle))
            append(m.value)
            pop()
            last = m.range.last + 1
        }
        append(body.substring(last))
    }
}

fun isOnlyEmoji(text: String): Boolean {
    val t = text.trim()
    if (t.isEmpty() || t.length > 16) return false
    return t.codePoints().allMatch { cp ->
        Character.getType(cp) == Character.OTHER_SYMBOL.toInt() ||
            cp == 0x200D || cp == 0xFE0F || cp in 0x1F3FB..0x1F3FF || Character.isWhitespace(cp) || cp in 0x1F1E6..0x1F1FF
    }
}


/** Inline player: play/pause, a waveform that fills as it plays (tap to seek), and the time. */
@Composable
private fun AudioRow(key: String, c: UiContent.Audio, onBubble: Color, onToggle: () -> Unit) {
    val player by AudioPlayer.state.collectAsStateWithLifecycle()
    val mine = player.key == key
    val playing = mine && player.playing
    val duration = if (mine && player.durationMs > 0) player.durationMs else c.durationMs
    val progress = if (mine && duration > 0) (player.positionMs.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val bars = remember(c.waveform) { if (c.waveform.isNotEmpty()) resample(c.waveform, 36) else List(36) { i -> 0.25f + 0.2f * kotlin.math.abs(kotlin.math.sin(i * 0.7f)) } }
    Column(Modifier.padding(start = 6.dp, end = 12.dp, top = 8.dp, bottom = 2.dp).widthIn(min = 220.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(onBubble.copy(alpha = 0.14f)).clickable(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                if (mine && player.loading) {
                    androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = onBubble)
                } else {
                    Icon(if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, if (playing) stringResource(R.string.pause) else stringResource(R.string.play), tint = onBubble)
                }
            }
            Spacer(Modifier.width(8.dp))
            if (c.isVoice || c.waveform.isNotEmpty()) {
                Row(
                    Modifier.weight(1f).height(32.dp).pointerInput(mine) {
                        detectTapGestures { pos -> if (mine) AudioPlayer.seek(pos.x / size.width) else onToggle() }
                    },
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    bars.forEachIndexed { i, v ->
                        val played = i.toFloat() / bars.size < progress
                        Box(
                            Modifier.weight(1f).fillMaxHeight((0.15f + 0.85f * v).coerceIn(0.15f, 1f)).clip(RoundedCornerShape(2.dp))
                                .background(if (played) onBubble else onBubble.copy(alpha = 0.35f)),
                        )
                    }
                }
            } else {
                Column(Modifier.weight(1f)) {
                    Text(c.filename, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    CtrlProgress(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp), color = accentOn(onBubble), trackColor = onBubble.copy(alpha = 0.15f))
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                formatDuration(if (mine && player.positionMs > 0) player.positionMs else duration),
                style = MaterialTheme.typography.labelMedium,
                color = onBubble.copy(alpha = 0.75f),
            )
        }
        c.caption?.takeIf { it.isNotBlank() }?.let { Text(formatText(it, null), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp)) }
    }
}

private fun resample(src: List<Float>, n: Int): List<Float> =
    List(n) { i -> src[((i.toFloat() / n) * src.size).toInt().coerceIn(0, src.lastIndex)] }

/** Title, description and picture for the first link in a message, as returned by the homeserver. */
@Composable
private fun LinkPreviewCard(
    url: String,
    onBubble: Color,
    loader: suspend (String) -> com.vknxworks.chatctrl.matrix.LinkPreview?,
    onOpen: (String) -> Unit,
) {
    var preview by remember(url) { mutableStateOf(com.vknxworks.chatctrl.matrix.LinkPreviews.cached(url)?.takeUnless { it.isEmpty }) }
    LaunchedEffect(url) { if (preview == null) preview = loader(url) }
    val p = preview ?: return
    Row(
        Modifier
            .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 2.dp)
            .widthIn(max = 296.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(onBubble.copy(alpha = 0.08f))
            .clickable { onOpen(url) }
            .height(IntrinsicSize.Min),
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(accentOn(onBubble)))
        Column(Modifier.padding(8.dp).weight(1f, fill = false)) {
            p.siteName?.let { Text(it.uppercase(), style = CtrlType.Status, color = accentOn(onBubble), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            p.title?.let { Text(it, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            p.description?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = onBubble.copy(alpha = 0.8f), maxLines = 3, overflow = TextOverflow.Ellipsis) }
            p.imageUrl?.let { img ->
                AsyncImage(
                    model = remember(img) { MxcImage(url = img, size = 600) },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.padding(top = 6.dp).fillMaxWidth().height(140.dp).clip(RoundedCornerShape(8.dp)),
                )
            }
        }
    }
}
