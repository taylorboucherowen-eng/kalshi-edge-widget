package com.kalshi.edge.desk

import android.annotation.SuppressLint
import android.os.Bundle
import android.text.InputType
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private var web: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Prefs.key(this).isBlank()) showKeyScreen() else showDesk(savedInstanceState)
        WidgetRefresh.refresh(this)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun showDesk(state: Bundle?) {
        val view = WebView(this)
        web = view
        setContentView(view)
        view.settings.javaScriptEnabled = true
        view.settings.domStorageEnabled = true
        view.settings.useWideViewPort = true
        view.settings.loadWithOverviewMode = true
        view.webViewClient = WebViewClient()
        if (state == null) view.loadUrl(DESK_URL) else view.restoreState(state)
    }

    private fun showKeyScreen() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 120, 48, 48)
            setBackgroundColor(0xFFF9F6F0.toInt())
        }
        box.addView(TextView(this).apply {
            text = "Paste your widget key"
            textSize = 20f
            setTextColor(0xFF1E1E1C.toInt())
        })
        box.addView(TextView(this).apply {
            text = "It is the read-only widget key shown on the desk's Controls page. You only enter it once."
            textSize = 13f
            setTextColor(0xFF6B6660.toInt())
            setPadding(0, 12, 0, 24)
        })
        val field = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            hint = "widget key"
            setSingleLine()
        }
        box.addView(field, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        box.addView(Button(this).apply {
            text = "Save and open the desk"
            setOnClickListener {
                val value = field.text.toString().trim()
                if (value.isNotEmpty()) {
                    Prefs.setKey(this@MainActivity, value)
                    showDesk(null)
                    WidgetRefresh.refresh(this@MainActivity)
                }
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(box)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web?.saveState(outState)
    }

    @Deprecated("The desk's own history comes first")
    override fun onBackPressed() {
        val view = web
        if (view != null && view.canGoBack()) view.goBack() else super.onBackPressed()
    }

    companion object {
        const val DESK_URL = "https://kalshi-edge-desk.base44.app"
    }
}
