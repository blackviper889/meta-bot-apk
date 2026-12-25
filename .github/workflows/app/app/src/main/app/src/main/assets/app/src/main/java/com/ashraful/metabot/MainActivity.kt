package com.ashraful.metabot

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var webView: WebView
    private lateinit var tvStatus: TextView
    private lateinit var tvStep: TextView
    private lateinit var tvLog: TextView
    private lateinit var scrollLog: ScrollView
    private lateinit var progressBar: ProgressBar
    private lateinit var etEmail: EditText
    private lateinit var etPass: EditText
    private lateinit var etOtp: EditText
    private lateinit var otpRow: LinearLayout
    private lateinit var spCountry: Spinner
    private lateinit var cbMove: CheckBox
    private lateinit var cb2FA: CheckBox
    private lateinit var cbContact: CheckBox
    private lateinit var cbDelete: CheckBox

    private var botScript: String = ""

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = getSharedPreferences("meta_bot_prefs", Context.MODE_PRIVATE)
        botScript = try {
            assets.open("meta_bot.js").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            ""
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A0E17"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val topPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            setBackgroundColor(Color.parseColor("#111827"))
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val tvTitle = TextView(this).apply {
            text = "META BOT  "
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
        }
        val tvDev = TextView(this).apply {
            text = "Dev: AShRAFUL"
            setTextColor(Color.parseColor("#38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        tvStatus = TextView(this).apply {
            text = "READY"
            setTextColor(Color.parseColor("#10B981"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(2), dp(8), dp(2))
            background = roundBg("#102A24", 12f, "#10B981")
        }
        headerRow.addView(tvTitle)
        headerRow.addView(tvDev)
        headerRow.addView(tvStatus)
        topPanel.addView(headerRow)

        val credsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(6), 0, 0)
        }
        etEmail = EditText(this).apply {
            hint = "Gmail"
            setText(prefs.getString("email", ""))
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#64748B"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = roundBg("#0F172A", 8f, "#334155")
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f).apply {
                rightMargin = dp(5)
            }
        }
        etPass = EditText(this).apply {
            hint = "Password"
            setText(prefs.getString("pass", ""))
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#64748B"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = roundBg("#0F172A", 8f, "#334155")
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        credsRow.addView(etEmail)
        credsRow.addView(etPass)
        topPanel.addView(credsRow)

        val optsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, 0)
        }
        spCountry = Spinner(this).apply {
            val countries = arrayOf("BD", "IN", "US")
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, countries)
            background = roundBg("#0F172A", 6f, "#334155")
            layoutParams = LinearLayout.LayoutParams(dp(74), dp(30)).apply {
                rightMargin = dp(4)
            }
        }
        cbMove = makeCheck("Move", false)
        cb2FA = makeCheck("2FA", true)
        cbContact = makeCheck("Num", true)
        cbDelete = makeCheck("Del", true)

        optsRow.addView(spCountry)
        optsRow.addView(cbMove)
        optsRow.addView(cb2FA)
        optsRow.addView(cbContact)
        optsRow.addView(cbDelete)
        topPanel.addView(optsRow)

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(6), 0, 0)
        }
        val btnStart = makeBtn("START", "#10B981", "#022C22", 1.3f)
        val btnStop = makeBtn("STOP", "#EF4444", "#FFFFFF", 0.9f)
        val btnSignup = makeBtn("AUTH", "#334155", "#38BDF8", 0.7f)
        val btnAC = makeBtn("AC", "#334155", "#38BDF8", 0.6f)

        btnRow.addView(btnStart)
        btnRow.addView(btnStop)
        btnRow.addView(btnSignup)
        btnRow.addView(btnAC)
        topPanel.addView(btnRow)

        otpRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            visibility = View.GONE
            setPadding(0, dp(6), 0, 0)
        }
        etOtp = EditText(this).apply {
            hint = "Enter Email OTP Code"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#F59E0B"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            inputType = InputType.TYPE_CLASS_NUMBER
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = roundBg("#1E1B10", 8f, "#F59E0B")
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f).apply {
                rightMargin = dp(6)
            }
        }
        val btnSubmitOtp = makeBtn("SUBMIT OTP", "#F59E0B", "#000000", 1f)
        otpRow.addView(etOtp)
        otpRow.addView(btnSubmitOtp)
        topPanel.addView(otpRow)

        root.addView(topPanel)

        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.userAgentString = "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
            addJavascriptInterface(BotBridge(), "AndroidBot")

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    injectBot()
                }
            }
        }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        root.addView(webView)

        val bottomPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setBackgroundColor(Color.parseColor("#05080F"))
        }
        val stepRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        tvStep = TextView(this).apply {
            text = "0% · Idle"
            setTextColor(Color.parseColor("#38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val tvClear = TextView(this).apply {
            text = "Clear"
            setTextColor(Color.parseColor("#64748B"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            setOnClickListener { tvLog.text = "[SYS] Ready · AShRAFUL" }
        }
        stepRow.addView(tvStep)
        stepRow.addView(tvClear)
        bottomPanel.addView(stepRow)

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(4)).apply {
                topMargin = dp(3)
                bottomMargin = dp(4)
            }
        }
        bottomPanel.addView(progressBar)

        scrollLog = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(64))
        }
        tvLog = TextView(this).apply {
            text = "[SYS] META BOT v17.0 APK Ready | Dev: AShRAFUL"
            setTextColor(Color.parseColor("#34D399"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            typeface = Typeface.MONOSPACE
        }
        scrollLog.addView(tvLog)
        bottomPanel.addView(scrollLog)

        root.addView(bottomPanel)
        setContentView(root)

        btnStart.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val pass = etPass.text.toString()
            prefs.edit().putString("email", email).putString("pass", pass).apply()

            val cfg = JSONObject().apply {
                put("email", email)
                put("pass", pass)
                put("country", spCountry.selectedItem.toString())
                put("doMove", cbMove.isChecked)
                put("do2FA", cb2FA.isChecked)
                put("doContact", cbContact.isChecked)
                put("doDelete", cbDelete.isChecked)
            }
            webView.evaluateJavascript("window.mbStart && window.mbStart(${cfg});", null)
        }

        btnStop.setOnClickListener {
            otpRow.visibility = View.GONE
            webView.evaluateJavascript("window.mbStop && window.mbStop();", null)
        }

        btnSignup.setOnClickListener {
            webView.loadUrl("https://auth.meta.com/")
        }

        btnAC.setOnClickListener {
            webView.loadUrl("https://accountscenter.meta.com/")
        }

        btnSubmitOtp.setOnClickListener {
            val code = etOtp.text.toString().trim()
            if (code.length >= 4) {
                otpRow.visibility = View.GONE
                etOtp.setText("")
                webView.evaluateJavascript("window.mbSubmitOtp && window.mbSubmitOtp('$code');", null)
            }
        }

        webView.loadUrl("https://auth.meta.com/")
    }

    private fun injectBot() {
        if (botScript.isNotEmpty()) {
            webView.evaluateJavascript(botScript, null)
        }
    }

    inner class BotBridge {
        @JavascriptInterface
        fun log(msg: String) {
            runOnUiThread {
                tvLog.append("\n$msg")
                scrollLog.post { scrollLog.fullScroll(View.FOCUS_DOWN) }
            }
        }

        @JavascriptInterface
        fun setStatus(status: String, colorHex: String) {
            runOnUiThread {
                tvStatus.text = status
                try {
                    tvStatus.setTextColor(Color.parseColor(colorHex))
                } catch (_: Exception) {}
            }
        }

        @JavascriptInterface
        fun setProgress(pct: Int, stepText: String) {
            runOnUiThread {
                progressBar.progress = pct
                tvStep.text = "$pct% · $stepText"
            }
        }

        @JavascriptInterface
        fun requestOtp() {
            runOnUiThread {
                otpRow.visibility = View.VISIBLE
                tvStatus.text = "WAIT OTP"
                tvStatus.setTextColor(Color.parseColor("#F59E0B"))
            }
        }
    }

    private fun makeBtn(label: String, bgHex: String, textHex: String, weight: Float): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.parseColor(textHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            background = roundBg(bgHex, 8f, bgHex)
            layoutParams = LinearLayout.LayoutParams(0, dp(32), weight).apply {
                rightMargin = dp(4)
            }
            setPadding(0, 0, 0, 0)
        }
    }

    private fun makeCheck(label: String, checked: Boolean): CheckBox {
        return CheckBox(this).apply {
            text = label
            isChecked = checked
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
    }

    private fun roundBg(colorHex: String, radiusDp: Float, strokeHex: String): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(colorHex))
            cornerRadius = dp(radiusDp.toInt()).toFloat()
            setStroke(dp(1), Color.parseColor(strokeHex))
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }
}
