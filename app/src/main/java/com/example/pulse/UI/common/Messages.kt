package com.example.pulse.ui.common

import android.app.Activity
import android.content.Context
import android.widget.Toast
import androidx.fragment.app.Fragment
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

private const val SHORT_MS = 3000L
private const val LONG_MS = 5000L

fun Fragment.showMessage(text: String, long: Boolean = false) {
    val host = activity ?: return
    PulseSnackbar.show(host, text, if (long) LONG_MS else SHORT_MS)
}

fun Activity.showMessage(text: String, long: Boolean = false) {
    PulseSnackbar.show(this, text, if (long) LONG_MS else SHORT_MS)
}

object AppMessages {
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    fun post(context: Context, text: String) {
        if (_events.subscriptionCount.value > 0) {
            _events.tryEmit(text)
        } else {
            Toast.makeText(context.applicationContext, text, Toast.LENGTH_SHORT).show()
        }
    }
}