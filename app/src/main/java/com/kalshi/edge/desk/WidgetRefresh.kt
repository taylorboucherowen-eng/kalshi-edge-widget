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
    private val line1Ids = intArrayOf(
        R.id.line1_a, R.id.line1_b, R.id.line1_c, R.id.line1_d, R.id.line1_e,
        R.id.line1_f, R.id.line1_g, R.id.line1_h, R.id.line1_i
    )
    private val line2Ids = intArrayOf(
        R.id.line2_a, R.id.line2_b, R.id.line2_c, R.id.line2_d, R.id.line2_e,
        R.id.line2_f, R.id.line2_g, R.id.line2_h, R.id.line2_i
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
            engineIds.forEachIndexed { index, id ->
                views.setTextViewText(line1Ids[index], id + "  --")
                views.setTextViewText(line2Ids[index], "")
                views.setTextColor(line2Ids[index], FLAT)
            }
            return views
        }

        val total = json.optDouble("total", 0.0)
        val tied = json.optDouble("tied", 0.0)
        val totalRet = json.optDouble("ret", 0.0)
        val openCount = json.optInt("open", 0)

        views.setTextViewText(R.id.widget_headline, "KALSHI EDGE v1.7 - " + whole.format(tied) + " IN PLAY")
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
            var retValue = 0.0
            var retText = "0.00%"
            var openText = "0 open"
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
            views.setTextViewText(line1Ids[index], id + "  " + balance)
            views.setTextViewText(line2Ids[index], openText + " · " + retText)
            views.setTextColor(line2Ids[index], tone(retValue))
        }
        return views
    }
}
