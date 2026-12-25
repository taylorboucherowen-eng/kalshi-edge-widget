package com.kalshi.edge.desk

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.DecimalFormat
import java.util.concurrent.Executors

object WidgetRefresh {
    private const val ENDPOINT = "https://kalshi-edge-desk.base44.app/api/public-routes/widgetSummary"
    private const val UP = 0xFF2E6B52.toInt()
    private const val DOWN = 0xFFC85A32.toInt()
    private const val FLAT = 0xFF6B6660.toInt()

    private val pool = Executors.newSingleThreadExecutor()
    private val whole = DecimalFormat("#,##0")
    private val cents = DecimalFormat("#,##0.00")
    private val engineIds = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I")
    private val rowIds = intArrayOf(
        R.id.row_a, R.id.row_b, R.id.row_c, R.id.row_d, R.id.row_e,
        R.id.row_f, R.id.row_g, R.id.row_h, R.id.row_i
    )
    private val retIds = intArrayOf(
        R.id.ret_a, R.id.ret_b, R.id.ret_c, R.id.ret_d, R.id.ret_e,
        R.id.ret_f, R.id.ret_g, R.id.ret_h, R.id.ret_i
    )
    private val openIds = intArrayOf(
        R.id.open_a, R.id.open_b, R.id.open_c, R.id.open_d, R.id.open_e,
        R.id.open_f, R.id.open_g, R.id.open_h, R.id.open_i
    )

    // A widget must never take the launcher down with it: every failure leaves the last frame.
    fun refresh(context: Context) {
        try {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, DeskWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val key = Prefs.key(context)
            if (key.isBlank()) {
                ids.forEach { manager.updateAppWidget(it, build(context, null, "Open the app and paste your key")) }
                return
            }
            ids.forEach { manager.updateAppWidget(it, build(context, null, "Refreshing...")) }
            pool.execute {
                val snapshot = runCatching { fetch(key) }.getOrNull()
                val note = if (snapshot == null) "Could not reach the desk" else null
                runCatching { ids.forEach { manager.updateAppWidget(it, build(context, snapshot, note)) } }
            }
        } catch (t: Throwable) {
            // nothing to do: the widget keeps whatever it last showed
        }
    }

    private fun fetch(key: String): JSONObject {
        val url = URL(ENDPOINT + "?key=" + java.net.URLEncoder.encode(key, "UTF-8"))
        val call = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            requestMethod = "GET"
        }
        try {
            if (call.responseCode != 200) throw IllegalStateException("HTTP " + call.responseCode)
            return JSONObject(call.inputStream.bufferedReader().use { it.readText() })
        } finally {
            call.disconnect()
        }
    }

    private fun signed(value: Double): String =
        (if (value > 0) "+" else "") + cents.format(value) + "%"

    private fun tone(value: Double): Int = when {
        value > 0 -> UP
        value < 0 -> DOWN
        else -> FLAT
    }

    private fun build(context: Context, json: JSONObject?, note: String?): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_desk)

        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, open)

        val refresh = PendingIntent.getBroadcast(
            context, 1,
            Intent(context, RefreshReceiver::class.java).setAction(RefreshReceiver.ACTION_REFRESH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_refresh, refresh)

        if (json == null) {
            views.setTextViewText(R.id.widget_headline, context.getString(R.string.widget_title))
            views.setTextViewText(R.id.widget_total, "--")
            views.setTextViewText(R.id.widget_total_ret, "")
            views.setTextViewText(R.id.widget_meta, note ?: "Tap to open the desk")
            rowIds.forEach { views.setTextViewText(it, "") }
            retIds.forEach { views.setTextViewText(it, "") }
            openIds.forEach { views.setTextViewText(it, "") }
            return views
        }

        val total = json.optDouble("total", 0.0)
        val tied = json.optDouble("tied", 0.0)
        val totalRet = json.optDouble("ret", 0.0)
        val openCount = json.optInt("open", 0)

        views.setTextViewText(R.id.widget_headline, "KALSHI EDGE - " + whole.format(tied) + " IN POSITIONS")
        views.setTextViewText(R.id.widget_total, "\$" + cents.format(total))
        views.setTextViewText(R.id.widget_total_ret, signed(totalRet) + " all time")
        views.setTextColor(R.id.widget_total_ret, tone(totalRet))
        views.setTextViewText(
            R.id.widget_meta,
            openCount.toString() + " open - " + json.optString("as_of_label")
        )

        val engines: JSONArray? = json.optJSONArray("engines")
        engineIds.forEachIndexed { index, id ->
            var balance = "--"
            var retText = ""
            var retValue = 0.0
            var openText = ""
            if (engines != null) {
                for (i in 0 until engines.length()) {
                    val row = engines.optJSONObject(i) ?: continue
                    if (row.optString("id") != id) continue
                    balance = "\$" + cents.format(row.optDouble("balance", 0.0))
                    retValue = row.optDouble("ret", 0.0)
                    retText = signed(retValue)
                    openText = row.optInt("open", 0).toString() + " open"
                    break
                }
            }
            views.setTextViewText(rowIds[index], balance)
            views.setTextViewText(retIds[index], retText)
            views.setTextColor(retIds[index], tone(retValue))
            views.setTextViewText(openIds[index], openText)
        }
        return views
    }
}
