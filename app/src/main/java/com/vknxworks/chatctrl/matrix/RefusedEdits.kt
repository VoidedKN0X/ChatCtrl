package com.vknxworks.chatctrl.matrix

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap

/**
 * An edit that didn't go out for good. [queued]: the library took it, the server refused it, and the library still shows
 * the new text as if it were sent, until it is taken back.
 */
class RefusedEdit(val item: TimelineEntry.Message, val text: String, val mentions: List<String>, val queued: Boolean)

/** Edits that were refused, oldest first, until their text is back in the message box. Called from several threads. */
class RefusedEdits {
    private class Typed(val text: String, val mentions: List<String>)

    private val typed = ConcurrentHashMap<String, Typed>()
    /** Being taken back now. */
    private val taking = ConcurrentHashMap.newKeySet<String>()
    /** Couldn't be taken back: not tried again before the message is edited again. */
    private val stuck = ConcurrentHashMap.newKeySet<String>()
    private val _waiting = MutableStateFlow<List<RefusedEdit>>(emptyList())
    val waiting: StateFlow<List<RefusedEdit>> = _waiting.asStateFlow()

    /** The message with [key] is edited (again) with [text]. */
    fun sending(key: String, text: String, mentions: List<String>) {
        typed[key] = Typed(text, mentions)
        stuck -= key
        done(key)
    }

    /** The edit of [item] was refused. True when that is news. What was typed is only known until ChatCtrl is closed; after that it's the text the message shows. */
    fun refused(item: TimelineEntry.Message, queued: Boolean): Boolean {
        if (item.key in stuck || item.key in taking) return false
        val known = typed[item.key]
        val text = known?.text ?: when (val c = item.content) {
            is UiContent.Text -> c.body
            is UiContent.Image -> c.caption
            is UiContent.Video -> c.caption
            is UiContent.Audio -> c.caption
            is UiContent.File -> c.caption
            else -> null
        }
        if (text.isNullOrBlank()) return false
        var news = false
        _waiting.update { now ->
            news = now.none { it.item.key == item.key }
            if (news) now + RefusedEdit(item, text, known?.mentions.orEmpty(), queued) else now
        }
        return news
    }

    /** The library no longer calls the edit of [key] refused. */
    fun goesOn(key: String) {
        if (_waiting.value.any { it.queued && it.item.key == key }) done(key)
    }

    /** Takes a queued [edit] out of the library with [abort], after which only its text waits here: what isn't queued can't go out twice. */
    suspend fun takeBack(edit: RefusedEdit, abort: suspend () -> Boolean) {
        val key = edit.item.key
        if (!edit.queued || !taking.add(key)) return
        try {
            val gone = abort()
            if (!gone) stuck += key
            _waiting.update { now ->
                now.filter { it.item.key != key } + if (gone) listOf(RefusedEdit(edit.item, edit.text, edit.mentions, queued = false)) else emptyList()
            }
        } finally {
            taking -= key
        }
    }

    fun done(key: String) = _waiting.update { now -> now.filter { it.item.key != key } }
}
