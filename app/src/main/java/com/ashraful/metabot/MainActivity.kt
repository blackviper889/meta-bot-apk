package com.ashraful.metabot

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var gmailInput: EditText
    private lateinit var passInput: EditText
    private lateinit var otpInput: EditText
    private lateinit var statusText: TextView
    private lateinit var logsText: TextView
    private lateinit var botContainer: LinearLayout
    private lateinit var logsContainer: LinearLayout
    private lateinit var logFile: File

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        logFile = File(filesDir, "meta_bot_accounts.txt")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(24, 24, 24, 24)
        }

        // উপরের ট্যাব বার
        val tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 14)
        }

        val btnTabBot = createCurvedButton("🤖 BOT", "#2563EB")
        val btnTabLogs = createCurvedButton("📄 SAVED TXT", "#334155")

        val tabParams = LinearLayout.LayoutParams(0, 95, 1f).apply { setMargins(8, 0, 8, 0) }
        tabBar.addView(btnTabBot, tabParams)
        tabBar.addView(btnTabLogs, tabParams)
        root.addView(tabBar)

        // ================= BOT CONTAINER =================
        botContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }

        // উপরের কার্ভড কন্ট্রোল বার
        val controlBar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = curvedBg("#1E293B", 36f)
            setPadding(22, 18, 22, 18)
        }

        statusText = TextView(this).apply {
            text = "Ready • Gmail ও Pass দিয়ে Start চাপো"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 12f
            setPadding(0, 0, 0, 10)
        }
        controlBar.addView(statusText)

        // Gmail ও Password ইনপুট লাইন (নতুন যোগ করা হয়েছে)
        val credRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 12)
        }
        gmailInput = EditText(this).apply {
            hint = "Gmail দাও..."
            setHintTextColor(Color.parseColor("#94A3B8"))
            setTextColor(Color.WHITE)
            background = curvedBg("#0F172A", 24f)
            setPadding(22, 14, 22, 14)
            textSize = 13f
            isSingleLine = true
        }
        passInput = EditText(this).apply {
            hint = "Password..."
            setHintTextColor(Color.parseColor("#94A3B8"))
            setTextColor(Color.WHITE)
            background = curvedBg("#0F172A", 24f)
            setPadding(22, 14, 22, 14)
            textSize = 13f
            isSingleLine = true
        }
        credRow.addView(gmailInput, LinearLayout.LayoutParams(0, 88, 1.4f).apply { setMargins(0, 0, 6, 0) })
        credRow.addView(passInput, LinearLayout.LayoutParams(0, 88, 1f).apply { setMargins(6, 0, 0, 0) })
        controlBar.addView(credRow)

        // Start / Stop / Reload বাটন লাইন
        val actionRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val btnStart = createCurvedButton("▶ START", "#10B981")
        val btnStop = createCurvedButton("⏹ STOP", "#EF4444")
        val btnReload = createCurvedButton("↻", "#475569")

        actionRow.addView(btnStart, LinearLayout.LayoutParams(0, 88, 2f).apply { setMargins(0, 0, 8, 0) })
        actionRow.addView(btnStop, LinearLayout.LayoutParams(0, 88, 2f).apply { setMargins(8, 0, 8, 0) })
        actionRow.addView(btnReload, LinearLayout.LayoutParams(0, 88, 1f).apply { setMargins(8, 0, 0, 0) })
        controlBar.addView(actionRow)

        // OTP ইনপুট লাইন
        val otpRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 12, 0, 0)
        }
        otpInput = EditText(this).apply {
            hint = "Gmail OTP এখানে দাও..."
            setHintTextColor(Color.parseColor("#94A3B8"))
            setTextColor(Color.WHITE)
            background = curvedBg("#0F172A", 24f)
            setPadding(24, 14, 24, 14)
            textSize = 13f
            isSingleLine = true
        }
        val btnSubmitOtp = createCurvedButton("SUBMIT OTP", "#8B5CF6")

        otpRow.addView(otpInput, LinearLayout.LayoutParams(0, 88, 3f).apply { setMargins(0, 0, 8, 0) })
        otpRow.addView(btnSubmitOtp, LinearLayout.LayoutParams(0, 88, 1.8f).apply { setMargins(8, 0, 0, 0) })
        controlBar.addView(otpRow)

        botContainer.addView(controlBar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, 0, 0, 16) })

        // ছোট ও কার্ভড WebView
        val webWrapper = FrameLayout(this).apply {
            background = curvedBg("#FFFFFF", 40f)
            clipToOutline = true
        }
        webView = WebView(this).apply {
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.loadsImagesAutomatically = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.userAgentString =
                "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

            addJavascriptInterface(BotBridge(), "AndroidBot")

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    injectBotScript()
                }
            }
            loadUrl("https://accountscenter.meta.com/")
        }
        webWrapper.addView(webView)
        botContainer.addView(webWrapper, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        root.addView(botContainer)

        // ================= SAVED TXT LOGS CONTAINER =================
        logsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            background = curvedBg("#1E293B", 36f)
            setPadding(24, 24, 24, 24)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }

        val logsHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 16)
        }
        val btnClearLogs = createCurvedButton("🗑 CLEAR TXT", "#EF4444")
        val btnRefreshLogs = createCurvedButton("↻ REFRESH", "#3B82F6")
        logsHeader.addView(btnRefreshLogs, LinearLayout.LayoutParams(0, 90, 1f).apply { setMargins(0, 0, 8, 0) })
        logsHeader.addView(btnClearLogs, LinearLayout.LayoutParams(0, 90, 1f).apply { setMargins(8, 0, 0, 0) })
        logsContainer.addView(logsHeader)

        val scrollView = ScrollView(this)
        logsText = TextView(this).apply {
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 13f
            setTextIsSelectable(true)
            text = readLogs()
        }
        scrollView.addView(logsText)
        logsContainer.addView(scrollView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        root.addView(logsContainer)
        setContentView(root)

        // ================= BUTTON ACTIONS =================
        btnTabBot.setOnClickListener {
            botContainer.visibility = View.VISIBLE
            logsContainer.visibility = View.GONE
            btnTabBot.background = curvedBg("#2563EB", 32f)
            btnTabLogs.background = curvedBg("#334155", 32f)
        }

        btnTabLogs.setOnClickListener {
            botContainer.visibility = View.GONE
            logsContainer.visibility = View.VISIBLE
            btnTabLogs.background = curvedBg("#2563EB", 32f)
            btnTabBot.background = curvedBg("#334155", 32f)
            logsText.text = readLogs()
        }

        btnStart.setOnClickListener {
            val email = gmailInput.text.toString().trim().replace("'", "\\'")
            val pass = passInput.text.toString().trim().replace("'", "\\'")
            statusText.text = "🚀 বট চালু হয়েছে..."
            webView.evaluateJavascript(
                "window.__META_BOT_START && window.__META_BOT_START('$email', '$pass');",
                null
            )
        }

        btnStop.setOnClickListener {
            statusText.text = "⏹ বট থামানো হয়েছে"
            webView.evaluateJavascript("window.__META_BOT_STOP && window.__META_BOT_STOP();", null)
        }

        btnReload.setOnClickListener { webView.reload() }

        btnSubmitOtp.setOnClickListener {
            val otp = otpInput.text.toString().trim().replace("'", "\\'")
            if (otp.isNotEmpty()) {
                statusText.text = "📨 OTP পাঠানো হচ্ছে: $otp"
                webView.evaluateJavascript("window.__META_BOT_SUBMIT_OTP && window.__META_BOT_SUBMIT_OTP('$otp');", null)
                otpInput.text.clear()
            } else {
                Toast.makeText(this, "আগে OTP লেখো!", Toast.LENGTH_SHORT).show()
            }
        }

        btnRefreshLogs.setOnClickListener { logsText.text = readLogs() }
        btnClearLogs.setOnClickListener {
            if (logFile.exists()) logFile.writeText("")
            logsText.text = "কোনো সেভ করা ডেটা নেই।"
        }
    }

    override fun onPause() {
        super.onPause()
        webView.onResume()
        webView.resumeTimers()
    }

    override fun onDestroy() {
        super.onDestroy()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun injectBotScript() {
        try {
            val js = assets.open("meta_bot.js").bufferedReader().use { it.readText() }
            webView.evaluateJavascript(js, null)
        } catch (e: Exception) {
            statusText.text = "⚠️ meta_bot.js লোড হয়নি: ${e.message}"
        }
    }

    private fun createCurvedButton(label: String, colorHex: String): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 12f
            isAllCaps = false
            background = curvedBg(colorHex, 30f)
        }
    }

    private fun curvedBg(colorHex: String, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(colorHex))
            cornerRadius = radius
        }
    }

    private fun readLogs(): String {
        if (!logFile.exists()) return "এখনো কোনো অ্যাকাউন্ট সেভ হয়নি।"
        val content = logFile.readText()
        return if (content.isBlank()) "এখনো কোনো অ্যাকাউন্ট সেভ হয়নি।" else content
    }

    inner class BotBridge {
        @JavascriptInterface
        fun updateStatus(msg: String) {
            runOnUiThread { statusText.text = msg }
        }

        @JavascriptInterface
        fun saveAccountTxt(line: String) {
            runOnUiThread {
                val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                logFile.appendText("[$time] $line\n")
                logsText.text = readLogs()
                Toast.makeText(this@MainActivity, "✅ TXT লগে সেভ হয়েছে!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
