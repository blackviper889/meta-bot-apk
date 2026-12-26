package com.ashraful.metabot

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tvAccountsBadge: TextView
    private lateinit var tvActiveMail: TextView
    private lateinit var switchUseTempMail: Switch

    private lateinit var btnStart: Button
    private lateinit var btnStop: Button
    private lateinit var btnRestart: Button

    private lateinit var btnTabMail: Button
    private lateinit var btnTabMeta: Button
    private lateinit var btnTabSecurity: Button

    private lateinit var webMail: WebView
    private lateinit var webMeta: WebView
    private lateinit var webSecurity: WebView

    private lateinit var btnPanelConsole: Button
    private lateinit var btnPanelAccounts: Button

    private lateinit var scrollConsole: ScrollView
    private lateinit var scrollAccounts: ScrollView
    private lateinit var tvConsole: TextView
    private lateinit var tvSavedAccounts: TextView

    private lateinit var tvStepStatus: TextView
    private lateinit var progressStep: ProgressBar

    private var isRunning = false
    private var currentStep = 0
    private var detectedMail = ""
    private var lastOtp = ""

    private lateinit var vaultFile: File

    private val mailWatcherJs = """
        (function() {
            if (window.__fishWatcherInstalled) return;
            window.__fishWatcherInstalled = true;

            const send = (type, val) => {
                try {
                    if (window.AndroidBridge) {
                        if (type === 'MAIL') window.AndroidBridge.onMailDetected(val);
                        if (type === 'OTP') window.AndroidBridge.onOtpReceived(val);
                    }
                } catch (e) {}
            };

            const scan = () => {
                const txt = (document.body && document.body.innerText) ? document.body.innerText : '';
                const mailMatch = txt.match(/[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}/);
                if (mailMatch && mailMatch[0] && !mailMatch[0].includes('tempmail.fish')) {
                    send('MAIL', mailMatch[0]);
                }
                const otpMatch = txt.match(/\b\d{4,8}\b/);
                if (otpMatch && otpMatch[0]) {
                    send('OTP', otpMatch[0]);
                }
            };

            const obs = new MutationObserver(() => scan());
            obs.observe(document.documentElement || document.body, { childList: true, subtree: true });
            setInterval(scan, 3000);
            setTimeout(scan, 1200);
        })();
    """.trimIndent()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        vaultFile = File(filesDir, "saved_accounts.txt")
        if (!vaultFile.exists()) vaultFile.createNewFile()

        bindViews()
        setupWebViews()
        setupControls()
        refreshSavedAccounts()
        setStep(0, "Ready")
        switchWebTab(0)
        switchBottomPanel(0)
    }

    private fun bindViews() {
        tvAccountsBadge = findViewById(R.id.tvAccountsBadge)
        tvActiveMail = findViewById(R.id.tvActiveMail)
        switchUseTempMail = findViewById(R.id.switchUseTempMail)

        btnStart = findViewById(R.id.btnStart)
        btnStop = findViewById(R.id.btnStop)
        btnRestart = findViewById(R.id.btnRestart)

        btnTabMail = findViewById(R.id.btnTabMail)
        btnTabMeta = findViewById(R.id.btnTabMeta)
        btnTabSecurity = findViewById(R.id.btnTabSecurity)

        webMail = findViewById(R.id.webMail)
        webMeta = findViewById(R.id.webMeta)
        webSecurity = findViewById(R.id.webSecurity)

        btnPanelConsole = findViewById(R.id.btnPanelConsole)
        btnPanelAccounts = findViewById(R.id.btnPanelAccounts)

        scrollConsole = findViewById(R.id.scrollConsole)
        scrollAccounts = findViewById(R.id.scrollAccounts)
        tvConsole = findViewById(R.id.tvConsole)
        tvSavedAccounts = findViewById(R.id.tvSavedAccounts)

        tvStepStatus = findViewById(R.id.tvStepStatus)
        progressStep = findViewById(R.id.progressStep)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView(wv: WebView, isMail: Boolean) {
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
        }
        wv.webChromeClient = WebChromeClient()
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true)

        if (isMail) {
            wv.addJavascriptInterface(MailBridge(), "AndroidBridge")
            wv.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    view?.evaluateJavascript(mailWatcherJs, null)
                }
            }
        } else {
            wv.webViewClient = WebViewClient()
        }
    }

    private fun setupWebViews() {
        configureWebView(webMail, isMail = true)
        configureWebView(webMeta, isMail = false)
        configureWebView(webSecurity, isMail = false)

        webMail.loadUrl("https://tempmail.fish")
        webMeta.loadUrl("https://accountscenter.meta.com/")
        webSecurity.loadUrl("https://accountscenter.meta.com/")
    }

    private fun setupControls() {
        btnTabMail.setOnClickListener { switchWebTab(0) }
        btnTabMeta.setOnClickListener { switchWebTab(1) }
        btnTabSecurity.setOnClickListener { switchWebTab(2) }

        btnPanelConsole.setOnClickListener { switchBottomPanel(0) }
        btnPanelAccounts.setOnClickListener {
            refreshSavedAccounts()
            switchBottomPanel(1)
        }

        btnStart.setOnClickListener { startCycle() }
        btnStop.setOnClickListener { stopCycle("Stopped by user.") }
        btnRestart.setOnClickListener {
            stopCycle("Restarting cycle...")
            lastOtp = ""
            detectedMail = ""
            tvActiveMail.text = "TempMail.fish: refreshing..."
            webMail.reload()
            startCycle()
        }
    }

    private fun startCycle() {
        if (isRunning) return
        isRunning = true
        lastOtp = ""
        log("Cycle started (Use TempMail.fish = ${switchUseTempMail.isChecked}).")
        setStep(1, "Opening tempmail.fish")
        switchWebTab(0)
        webMail.loadUrl("https://tempmail.fish")

        setStep(2, "Meta signup ready")
        webMeta.loadUrl("https://accountscenter.meta.com/")
    }

    private fun stopCycle(reason: String) {
        isRunning = false
        log(reason)
        setStep(currentStep, "Stopped")
    }

    private fun switchWebTab(index: Int) {
        webMail.visibility = if (index == 0) View.VISIBLE else View.GONE
        webMeta.visibility = if (index == 1) View.VISIBLE else View.GONE
        webSecurity.visibility = if (index == 2) View.VISIBLE else View.GONE

        btnTabMail.setBackgroundColor(if (index == 0) 0xFF0284C7.toInt() else 0xFF1E293B.toInt())
        btnTabMeta.setBackgroundColor(if (index == 1) 0xFF0284C7.toInt() else 0xFF1E293B.toInt())
        btnTabSecurity.setBackgroundColor(if (index == 2) 0xFF0284C7.toInt() else 0xFF1E293B.toInt())
    }

    private fun switchBottomPanel(index: Int) {
        scrollConsole.visibility = if (index == 0) View.VISIBLE else View.GONE
        scrollAccounts.visibility = if (index == 1) View.VISIBLE else View.GONE

        btnPanelConsole.setBackgroundColor(if (index == 0) 0xFF0F766E.toInt() else 0xFF1E293B.toInt())
        btnPanelAccounts.setBackgroundColor(if (index == 1) 0xFF0F766E.toInt() else 0xFF1E293B.toInt())
    }

    private fun setStep(step: Int, label: String) {
        currentStep = step.coerceIn(0, 8)
        progressStep.progress = currentStep
        tvStepStatus.text = "Step $currentStep/8 • $label"
    }

    private fun log(msg: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        runOnUiThread {
            tvConsole.append("[$time] $msg\n")
            scrollConsole.post { scrollConsole.fullScroll(View.FOCUS_DOWN) }
        }
    }

    private fun saveAccountRecord(mail: String, otp: String) {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val line = "$time | mail=$mail | last_otp=$otp | 2fa=pending_check"
        vaultFile.appendText(line + "\n")
        refreshSavedAccounts()
        log("Saved to vault -> STOP.")
        setStep(8, "Saved & Stopped")
        isRunning = false
    }

    private fun refreshSavedAccounts() {
        val lines = vaultFile.readLines().filter { it.isNotBlank() }
        runOnUiThread {
            tvAccountsBadge.text = "Accounts (${lines.size})"
            tvSavedAccounts.text = if (lines.isEmpty()) {
                "No saved accounts yet."
            } else {
                lines.joinToString("\n\n")
            }
        }
    }

    private fun injectOtpToMeta(code: String) {
        val js = """
            (function() {
                const inputs = Array.from(document.querySelectorAll('input'));
                const target = inputs.find(el => {
                    const t = (el.type || '').toLowerCase();
                    const p = (el.placeholder || '').toLowerCase();
                    const a = (el.getAttribute('aria-label') || '').toLowerCase();
                    return el.offsetParent !== null && (t === 'text' || t === 'number' || t === 'tel') &&
                           (p.includes('code') || p.includes('otp') || a.includes('code') || el.maxLength >= 4);
                });
                if (!target) return false;
                const setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value').set;
                setter.call(target, '$code');
                target.dispatchEvent(new Event('input', { bubbles: true }));
                target.dispatchEvent(new Event('change', { bubbles: true }));
                return true;
            })();
        """.trimIndent()

        webMeta.evaluateJavascript(js) { res ->
            if (res == "true") {
                log("OTP $code filled into Meta.")
                setStep(4, "OTP filled")
            } else {
                log("OTP $code received (input not visible yet).")
            }
        }
    }

    inner class MailBridge {
        @JavascriptInterface
        fun onMailDetected(mail: String) {
            val clean = mail.trim()
            if (clean.isEmpty() || clean == detectedMail) return
            detectedMail = clean
            runOnUiThread {
                tvActiveMail.text = "Fish: $clean"
                log("Mail detected: $clean")
                if (isRunning && currentStep < 3) {
                    setStep(3, "Waiting OTP")
                }
            }
        }

        @JavascriptInterface
        fun onOtpReceived(code: String) {
            val clean = code.trim()
            if (clean.length !in 4..8 || clean == lastOtp) return
            lastOtp = clean
            runOnUiThread {
                if (!isRunning) return@runOnUiThread
                log("New OTP from tempmail.fish: $clean")
                switchWebTab(1)
                injectOtpToMeta(clean)
                setStep(6, "Phone/2FA/Del ready")
                saveAccountRecord(if (detectedMail.isBlank()) "tempmail.fish" else detectedMail, clean)
            }
        }
    }
}
