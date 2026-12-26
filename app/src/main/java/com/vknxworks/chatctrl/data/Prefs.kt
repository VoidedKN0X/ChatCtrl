package com.vknxworks.chatctrl.data

import android.content.Context
import com.vknxworks.chatctrl.data.lock.TwicePrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.vknxworks.chatctrl.Strings
import com.vknxworks.chatctrl.R

/** Stored by position: new choices go at the end. */
enum class ThemeMode { SYSTEM, LIGHT, DARK, BLACK }

/** How messages are drawn in a chat. */
enum class BubbleStyle(private val labelRes: Int, private val descriptionRes: Int) {
    MODERN(R.string.modern, R.string.rounded_bubbles_with_a_small_tail),
    ROUND(R.string.round, R.string.fully_rounded_bubbles),
    SHARP(R.string.sharp, R.string.square_corners_compact),
    OUTLINED(R.string.outlined, R.string.bubbles_with_an_outline_instead_of_a),
    VIVID(R.string.vivid, R.string.your_messages_in_a_strong_accent),
    FLAT(R.string.no_bubbles, R.string.everything_on_the_left_with_names);

    /** Read each time, so the name follows the phone's language without restarting the app. */
    val label: String get() = Strings.str(labelRes)
    val description: String get() = Strings.str(descriptionRes)
}

/** App-level settings that are not tied to the Matrix account. Kept twice ([TwicePrefs]): Android reads damaged preferences as empty ones. */
class Prefs(context: Context) {
    private val sp = TwicePrefs.of(context, "settings")

    /** Neither the settings nor their copy can be read: the careful ones count, and no change is saved. */
    val unreadable: Boolean = sp.unreadable

    fun readAgain(): Boolean = !sp.unreadable || sp.reload()
    fun startNew(): Boolean = sp.startNew()

    init {
        // ChatCtrl 1.2.15 removed the optional anonymous stats. Delete the two settings they used (their keys
        // start with "usage_"), so nothing from them stays on the phone after the update.
        val leftover = sp.all.keys.filter { it.startsWith("usage_") }
        if (leftover.isNotEmpty()) sp.edit().apply { leftover.forEach { remove(it) } }.apply()
    }

    private val _theme = MutableStateFlow(ThemeMode.entries.getOrElse(sp.getInt("theme", 0)) { ThemeMode.SYSTEM })
    val theme: StateFlow<ThemeMode> = _theme.asStateFlow()
    fun setTheme(mode: ThemeMode) { sp.edit().putInt("theme", mode.ordinal).apply(); _theme.value = mode }

    private val _dynamicColor = MutableStateFlow(sp.getBoolean("dynamic_color", false))
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()
    fun setDynamicColor(on: Boolean) { sp.edit().putBoolean("dynamic_color", on).apply(); _dynamicColor.value = on }

    private val _notifications = MutableStateFlow(sp.getBoolean("notifications", true))
    val notifications: StateFlow<Boolean> = _notifications.asStateFlow()
    fun setNotifications(on: Boolean) { sp.edit().putBoolean("notifications", on).apply(); _notifications.value = on }

    private val _bubbles = MutableStateFlow(BubbleStyle.entries.getOrElse(sp.getInt("bubble_style", 0)) { BubbleStyle.MODERN })
    val bubbleStyle: StateFlow<BubbleStyle> = _bubbles.asStateFlow()
    fun setBubbleStyle(style: BubbleStyle) { sp.edit().putInt("bubble_style", style.ordinal).apply(); _bubbles.value = style }

    private val _chatAvatars = MutableStateFlow(sp.getBoolean("chat_avatars", true))
    /** Profile pictures next to messages, in DMs and for your own messages too. */
    val chatAvatars: StateFlow<Boolean> = _chatAvatars.asStateFlow()
    fun setChatAvatars(on: Boolean) { sp.edit().putBoolean("chat_avatars", on).apply(); _chatAvatars.value = on }

    private val _doubleTap = MutableStateFlow(sp.getString("double_tap_reaction", "❤️").orEmpty())
    /** Emoji a double-tap on a message reacts with; blank turns double-tap off. */
    val doubleTapReaction: StateFlow<String> = _doubleTap.asStateFlow()
    fun setDoubleTapReaction(emoji: String) { sp.edit().putString("double_tap_reaction", emoji).apply(); _doubleTap.value = emoji }

    private val _readReceipts = MutableStateFlow(sp.getBoolean("show_read_receipts", true))
    /** Small pictures under messages showing who has read up to there. */
    val showReadReceipts: StateFlow<Boolean> = _readReceipts.asStateFlow()
    fun setShowReadReceipts(on: Boolean) { sp.edit().putBoolean("show_read_receipts", on).apply(); _readReceipts.value = on }

    private val _privateReceipts = MutableStateFlow(sp.getBoolean("private_read_receipts", unreadable))
    /** Send read receipts only to your own devices: other people no longer see what you have read. */
    val privateReadReceipts: StateFlow<Boolean> = _privateReceipts.asStateFlow()
    fun setPrivateReadReceipts(on: Boolean) { sp.edit().putBoolean("private_read_receipts", on).apply(); _privateReceipts.value = on }

    private val _sendTyping = MutableStateFlow(sp.getBoolean("send_typing", !unreadable))
    /** Tell the people in a chat when you are typing. */
    val sendTyping: StateFlow<Boolean> = _sendTyping.asStateFlow()
    fun setSendTyping(on: Boolean) { sp.edit().putBoolean("send_typing", on).apply(); _sendTyping.value = on }

    private val _strictDevices = MutableStateFlow(sp.getBoolean("verified_devices_only", unreadable))
    /**
     * Strict mode: message keys go only to devices their owner has verified (cross-signed), and messages from
     * devices that aren't are not shown. Read when the Matrix client is built, so changing it restarts the app.
     */
    val verifiedDevicesOnly: StateFlow<Boolean> = _strictDevices.asStateFlow()
    /** Saved before returning (commit), because the app restarts right after. */
    fun setVerifiedDevicesOnly(on: Boolean) { sp.edit().putBoolean("verified_devices_only", on).commit(); _strictDevices.value = on }

    private val _linkPreviews = MutableStateFlow(sp.getBoolean("link_previews", !unreadable))
    /** Show previews for links in messages (fetched by your homeserver). */
    val linkPreviews: StateFlow<Boolean> = _linkPreviews.asStateFlow()
    fun setLinkPreviews(on: Boolean) { sp.edit().putBoolean("link_previews", on).apply(); _linkPreviews.value = on }

    private val _linkPreviewsEncrypted = MutableStateFlow(sp.getBoolean("link_previews_e2ee", false))
    /** Also in encrypted chats; off by default because the homeserver then learns which links were shared. */
    val linkPreviewsEncrypted: StateFlow<Boolean> = _linkPreviewsEncrypted.asStateFlow()
    fun setLinkPreviewsEncrypted(on: Boolean) { sp.edit().putBoolean("link_previews_e2ee", on).apply(); _linkPreviewsEncrypted.value = on }

    init {
        // GIF search was removed: drop any Tenor key older versions stored.
        if (sp.contains("tenor_key") || sp.contains("tenor_key_enc")) sp.edit().remove("tenor_key").remove("tenor_key_enc").apply()
    }

    private val _sendOnEnter = MutableStateFlow(sp.getBoolean("send_on_enter", false))
    val sendOnEnter: StateFlow<Boolean> = _sendOnEnter.asStateFlow()
    fun setSendOnEnter(on: Boolean) { sp.edit().putBoolean("send_on_enter", on).apply(); _sendOnEnter.value = on }

    private val _showHiddenEvents = MutableStateFlow(sp.getBoolean("show_state_events", true))
    /** Show joins, leaves, name changes and other room events in the timeline. */
    val showStateEvents: StateFlow<Boolean> = _showHiddenEvents.asStateFlow()
    fun setShowStateEvents(on: Boolean) { sp.edit().putBoolean("show_state_events", on).apply(); _showHiddenEvents.value = on }

    /**
     * Custom servers signed in to before, newest first, offered again on the server picker. The list names your
     * own homeservers, so it is stored encrypted with the Keystore key ([SecureBox], like the drafts index) under
     * "recent_servers_enc"; a list an older version saved in plain text ("recent_servers") is still read, and
     * [encryptRecentServers] moves it over. Reading and writing use the Keystore: call them off the main thread.
     * A list that can't be decrypted any more (the Keystore key is gone) reads as empty; it only saves typing.
     */
    var recentCustomServers: List<String>
        @Synchronized get() {
            val raw = sp.getString(RECENT_ENC, null)?.let { SecureBox.decrypt(it) } ?: sp.getString(RECENT_PLAIN, "").orEmpty()
            return raw.split('\n').filter { it.isNotBlank() }
        }
        @Synchronized set(value) {
            val text = value.take(5).joinToString("\n")
            // Never in plain text: when it can't be encrypted, what was saved before stays.
            val enc = runCatching { SecureBox.encrypt(text) }.getOrNull() ?: return
            sp.edit().putString(RECENT_ENC, enc).remove(RECENT_PLAIN).apply()
        }

    @Synchronized
    fun rememberCustomServer(address: String) {
        if (Servers.standard.any { it.address.equals(address, true) }) return
        recentCustomServers = listOf(address) + recentCustomServers.filterNot { it.equals(address, true) }
    }

    /**
     * Encrypts a server list an older version saved in plain text (once, at start, off the main thread). The
     * plain copy is only dropped in the same write that stores an encrypted copy that was read back first.
     */
    @Synchronized
    fun encryptRecentServers() {
        if (!sp.contains(RECENT_PLAIN) || sp.contains(RECENT_ENC)) return
        val plain = sp.getString(RECENT_PLAIN, "").orEmpty().split('\n').filter { it.isNotBlank() }
        if (plain.isEmpty()) return
        recentCustomServers = plain
    }

    private companion object {
        const val RECENT_PLAIN = "recent_servers"
        const val RECENT_ENC = "recent_servers_enc"
    }
}
