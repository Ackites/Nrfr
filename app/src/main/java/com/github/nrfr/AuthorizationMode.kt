package com.github.nrfr

import android.content.Context

internal fun Context.prefersRoot(): Boolean =
    getSharedPreferences("authorization_mode", Context.MODE_PRIVATE).getBoolean("root", false)

internal fun Context.preferRoot(enabled: Boolean) {
    getSharedPreferences("authorization_mode", Context.MODE_PRIVATE).edit().putBoolean("root", enabled).apply()
}
