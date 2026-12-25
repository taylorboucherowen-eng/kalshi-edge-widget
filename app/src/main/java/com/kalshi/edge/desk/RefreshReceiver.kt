package com.kalshi.edge.desk

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// The widget's refresh button: a broadcast, so it repaints without opening the app.
class RefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WidgetRefresh.refresh(context)
    }

    companion object {
        const val ACTION_REFRESH = "com.kalshi.edge.desk.REFRESH"
    }
}
