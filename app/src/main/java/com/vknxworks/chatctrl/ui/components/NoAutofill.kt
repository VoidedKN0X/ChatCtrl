package com.vknxworks.chatctrl.ui.components

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import java.util.WeakHashMap

private val closed = WeakHashMap<View, Int>()

/**
 * While this is in the composition, the screen (or dialog) it sits in is closed to autofill services: a password
 * manager or a browser's autofill doesn't offer to save an API key, a token or a backup password as a login, and
 * doesn't fill one in either. Counted per view, so two screens crossing in an animation can't reopen it early.
 */
@Composable
fun NoAutofillSave() {
    val view = LocalView.current
    DisposableEffect(view) {
        val n = closed[view] ?: 0
        if (n == 0) view.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        closed[view] = n + 1
        onDispose {
            val left = (closed[view] ?: 1) - 1
            if (left <= 0) {
                closed.remove(view)
                view.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_AUTO
            } else {
                closed[view] = left
            }
        }
    }
}
