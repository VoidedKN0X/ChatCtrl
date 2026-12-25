package com.vknxworks.chatctrl.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the pages know about sign-ins from before the present one. After every change to them: [look]. */
class KeptSignIns(private val store: SessionStore) {
    private val _earlier = MutableStateFlow<List<Earlier>>(emptyList())
    val earlier: StateFlow<List<Earlier>> = _earlier.asStateFlow()

    private val _unread = MutableStateFlow(false)

    /** One that couldn't be read. */
    val unread: StateFlow<Boolean> = _unread.asStateFlow()

    /** Reads the disk. */
    fun look() {
        _unread.value = store.keepsUnread
        _earlier.value = runCatching { store.earlier() }.getOrDefault(emptyList())
    }
}
