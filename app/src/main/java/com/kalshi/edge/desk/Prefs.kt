package com.kalshi.edge.desk

import android.content.Context

object Prefs {
    private const val FILE = "desk"
    private const val KEY = "widget_key"

    fun key(context: Context): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, "").orEmpty()

    fun setKey(context: Context, value: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, value).apply()
    }
}
