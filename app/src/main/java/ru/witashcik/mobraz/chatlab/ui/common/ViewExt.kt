package ru.witashcik.mobraz.chatlab.ui.common

import android.view.View

fun View.visibleIf(value: Boolean) {
    visibility = if (value) View.VISIBLE else View.GONE
}
