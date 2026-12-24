package com.vknxworks.chatctrl.ui.room

/**
 * What is in the message box of the chat that's open, in memory only. Turning the phone moves a chat between a page
 * of its own and the pane beside the list, and that builds its page again: the new one goes on with exactly this,
 * instead of with the saved draft, which is a moment behind and knows no picked files.
 */
class OpenComposers<T : Any>(private val now: () -> Long = { System.nanoTime() / 1_000_000 }) {
    private class Kept<T>(var page: Any, var value: T, var leftAt: Long? = null)

    private val kept = mutableMapOf<String, Kept<T>>()

    /** [page] shows [value] now. */
    fun shows(key: String, page: Any, value: T) {
        val k = kept[key]
        if (k == null) kept[key] = Kept(page, value) else if (k.page === page) k.value = value
    }

    /** For the page that opens now: what the one before it showed, if that is still there or left just now. */
    fun take(key: String, page: Any): T? {
        val k = kept.remove(key) ?: return null
        val left = k.leftAt
        if (left != null && now() - left > TURNING_MS) return null
        kept[key] = Kept(page, k.value)
        return k.value
    }

    /** [page] closes. False if another page has taken over: that one saves the draft from now on. */
    fun left(key: String, page: Any): Boolean {
        val k = kept[key] ?: return true
        if (k.page !== page) return false
        k.leftAt = now()
        // Pages that were left earlier aren't coming back for theirs.
        kept.values.removeAll { v -> v.leftAt?.let { now() - it > TURNING_MS } == true }
        return true
    }

    private companion object { const val TURNING_MS = 3_000L }
}
