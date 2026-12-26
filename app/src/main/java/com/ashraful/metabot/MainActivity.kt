package com.ashraful.metabot

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class MainActivity : AppCompatActivity() {

    private lateinit var tvAccountsBadge: TextView
    private lateinit var tvActiveMail: TextView
    private lateinit var switchUseTempMail: Switch

    private lateinit var etPhoneInput: EditText
    private lateinit var etPasswordInput: EditText
    private lateinit var etDeviceNameInput: EditText
    private lateinit var btnCopyLatest: Button

    private lateinit var btnStart: Button
    private lateinit var btnStop: Button
    private lateinit var btnRestart: Button

    private lateinit var webMail: WebView
    private lateinit var webMeta: WebView

    private lateinit var btnPanelConsole: Button
    private lateinit var btnPanelAccounts: Button

    private lateinit var scrollConsole: ScrollView
    private lateinit var scrollAccounts: ScrollView
    private lateinit var tvConsole: TextView
    private lateinit var tvSavedAccounts: TextView

    private lateinit var tvStepStatus: TextView
    private lateinit var progressStep: ProgressBar

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isRunning = false
    private var currentStep = 0
    private var detectedMail = ""
    private var detectedTwoFaKey = ""
    private var autoSavedThisCycle = false
    private var mailFilledThisCycle = false
    private val seenOtps = mutableSetOf<String>()

    private lateinit var vaultFile: File

    private val mailWatcherJs = """
        (function () {
            if (window.__fishWatcherInstalled) return;
            window.__fishWatcherInstalled = true;
            let lastMail = '';
            let lastOtp = '';

            const sendMail = (m) => {
                const c = (m || '').trim();
                if (!c || !c.includes('@') || c === lastMail) return;
                lastMail = c;
                window.AndroidBridge && window.AndroidBridge.onMailDetected && window.AndroidBridge.onMailDetected(c);
            };
            const sendOtp = (o) => {
                const c = (o || '').trim();
                if (!/^\d{4,8}$/.test(c) || c === lastOtp) return;
                lastOtp = c;
                window.AndroidBridge && window.AndroidBridge.onOtpReceived && window.AndroidBridge.onOtpReceived(c);
            };
            const collectText = (root) => {
                if (!root) return '';
                let s = '';
                const walk = (n) => {
                    if (!n) return;
                    if (n.nodeType === 3) { s += ' ' + n.nodeValue; return; }
                    if (n.nodeType === 1) {
                        if (n.shadowRoot) walk(n.shadowRoot);
                        for (const ch of n.childNodes) walk(ch);
                    }
                };
                walk(root);
                return s;
            };
            window.__fishNewEmail = () => {
                const b = [...document.querySelectorAll('button')].find(x => (x.innerText || '').trim() === 'New Email');
                if (!b) return false;
                lastMail = ''; lastOtp = ''; b.click(); return true;
            };
            const scan = () => {
                const inp = document.querySelector('input#emailInput');
                if (inp && inp.value) sendMail(inp.value);
                const txt = collectText(document.body);
                if (!/confirmation|verify|otp|meta/i.test(txt)) return;
                const codes = txt.match(/\b\d{6,8}\b/g) || [];
                for (const code of codes) {
                    const n = parseInt(code, 10);
                    if (n >= 1900 && n <= 2099) continue;
                    sendOtp(code); break;
                }
            };
            setInterval(scan, 2500);
            setTimeout(scan, 800);
        })();
    """.trimIndent()

    private val metaEngineJs = """
        (function () {
            if (window.__metaEngineInstalled) return;
            window.__metaEngineInstalled = true;

            const vis = (el) => {
                if (!el) return false;
                const r = el.getBoundingClientRect();
                const s = getComputedStyle(el);
                return r.width > 0 && r.height > 0 && s.visibility !== 'hidden' && s.display !== 'none';
            };
            const clickText = (arr) => {
                const els = [...document.querySelectorAll('div,button,[role="button"]')].filter(vis);
                for (const w of arr) {
                    const t = w.toLowerCase();
                    const hit = els.find(e => {
                        const a = (e.getAttribute('aria-label') || '').trim().toLowerCase();
                        const x = (e.innerText || '').trim().toLowerCase();
                        return a === t || x === t || x.startsWith(t);
                    });
                    if (hit) { hit.click(); return true; }
                }
                return false;
            };
            const setVal = (el, v) => {
                if (!el) return false;
                el.focus();
                const p = el.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype;
                const setter = Object.getOwnPropertyDescriptor(p, 'value');
                if (setter && setter.set) setter.set.call(el, v); else el.value = v;
                el.dispatchEvent(new Event('input', { bubbles: true }));
                el.dispatchEvent(new Event('change', { bubbles: true }));
                return true;
            };

            window.__metaUseMail = (mail) => {
                const inp = [...document.querySelectorAll('input')].find(
                    e => vis(e) && (e.autocomplete === 'username' || e.type === 'email' || e.type === 'text')
                );
                if (!inp) { clickText(['Use mobile number or email address']); return 'clicked_option'; }
                setVal(inp, mail);
                setTimeout(() => clickText(['Continue']), 450);
                return 'filled_mail';
            };

            window.__metaFillOtp = (code) => {
                const inp = [...document.querySelectorAll('input')].find(
                    e => vis(e) && (e.autocomplete === 'one-time-code' || e.maxLength === 6)
                );
                if (!inp) return false;
                setVal(inp, code);
                setTimeout(() => clickText(['Continue', 'Next']), 450);
                return true;
            };

            window.__metaPickDob1990_1999 = async () => {
                const txt = (document.body && document.body.innerText) || '';
                if (!/date of birth/i.test(txt)) return 'skip';
                const target = String(Math.floor(Math.random() * 10) + 1990);
                const box = [...document.querySelectorAll('div,button,[role="button"]')].find(
                    e => vis(e) && /^(19|20)\d{2}$/.test((e.innerText || '').trim())
                );
                if (box) box.click();
                for (let i = 0; i < 30; i++) {
                    await new Promise(r => setTimeout(r, 140));
                    const hit = [...document.querySelectorAll('div,button,[role="option"],li,span')].find(
                        e => vis(e) && (e.innerText || '').trim() === target
                    );
                    if (hit) {
                        hit.scrollIntoView({ block: 'center', behavior: 'instant' });
                        hit.click();
                        setTimeout(() => clickText(['Continue']), 350);
                        return target;
                    }
                    const sc = [...document.querySelectorAll('div')].find(e => vis(e) && e.scrollHeight > e.clientHeight + 40);
                    if (sc) sc.scrollTop += 260;
                }
                return 'missed';
            };

            window.__metaSecurityTick = (deviceName, password) => {
                const txt = (document.body && document.body.innerText) || '';
                const keyMatch = txt.match(/\b[A-Z2-7]{4}(?:\s+[A-Z2-7]{4}){2,7}\b/);
                if (keyMatch && window.AndroidBridge && window.AndroidBridge.onTwoFaKeyDetected) {
                    window.AndroidBridge.onTwoFaKeyDetected(keyMatch[0].replace(/\s+/g, ''));
                }
                if (/connect device/i.test(txt)) {
                    const inp = [...document.querySelectorAll('input[type="text"]')].find(vis);
                    if (inp && !inp.value) {
                        setVal(inp, deviceName || 'AshrafulBot');
                        setTimeout(() => clickText(['Next']), 400);
                    }
                }
                if (/re-enter your password/i.test(txt) && password) {
                    const p = [...document.querySelectorAll('input[type="password"]')].find(vis);
                    if (p && !p.value) {
                        setVal(p, password);
                        setTimeout(() => clickText(['Continue']), 400);
                    }
                }
                if (/your two-factor authentication has been set up/i.test(txt)) {
                    clickText(['Done']);
                    window.AndroidBridge && window.AndroidBridge.onTwoFaCompleted && window.AndroidBridge.onTwoFaCompleted('done');
                }
            };

            setInterval(() => {
                const d = (window.__mbDevice || 'AshrafulBot');
                const p = (window.__mbPass || '');
                window.__metaSecurityTick(d, p);
                window.__metaPickDob1990_1999();
            }, 2500);
        })();
    """.trimIndent()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContentView(R.layout.activity_main)

            vaultFile = File(filesDir, "saved_accounts.txt")
            if (!vaultFile.exists()) vaultFile.createNewFile()

            bindViews()
            setupWebViews()
            setupControls()
            refreshSavedAccounts()
            setStep(0, "Ready")
            switchBottomPanel(0)
        } catch (e: Throwable) {
            Toast.makeText(this, "Init error: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun <T : View> findOptionalView(name: String, fallback: () -> T): T {
        val id = resources.getIdentifier(name, "id", packageName)
        if (id != 0) {
            val v = findViewById<View>(id)
            if (v != null) {
                @Suppress("UNCHECKED_CAST")
                return v as T
            }
        }
        return fallback()
    }

    private fun bindViews() {
        tvAccountsBadge = findOptionalView("tvAccountsBadge") { TextView(this).apply { text = "Accounts (0)" } }
        tvActiveMail = findOptionalView("tvActiveMail") { TextView(this).apply { text = "Fish: waiting..." } }
        switchUseTempMail = findOptionalView("switchUseTempMail") { Switch(this).apply { isChecked = true } }

        btnStart = findOptionalView("btnStart") { Button(this).apply { text = "Start" } }
        btnStop = findOptionalView("btnStop") { Button(this).apply { text = "Stop" } }
        btnRestart = findOptionalView("btnRestart") { Button(this).apply { text = "Restart" } }

        webMail = findOptionalView("webMail") { WebView(this) }
        webMeta = findOptionalView("webMeta") { WebView(this) }

        btnPanelConsole = findOptionalView("btnPanelConsole") { Button(this).apply { text = "Console" } }
        btnPanelAccounts = findOptionalView("btnPanelAccounts") { Button(this).apply { text = "Saved Info" } }

        scrollConsole = findOptionalView("scrollConsole") { ScrollView(this) }
        scrollAccounts = findOptionalView("scrollAccounts") { ScrollView(this) }
        tvConsole = findOptionalView("tvConsole") { TextView(this) }
        tvSavedAccounts = findOptionalView("tvSavedAccounts") { TextView(this) }

        tvStepStatus = findOptionalView("tvStepStatus") { TextView(this).apply { text = "Step 0/8 • Ready" } }
        progressStep = findOptionalView("progressStep") { ProgressBar(this) }

        etPhoneInput = findOptionalView("etPhoneInput") { EditText(this).apply { hint = "Phone" } }
        etPasswordInput = findOptionalView("etPasswordInput") { EditText(this).apply { hint = "Password" } }
        etDeviceNameInput = findOptionalView("etDeviceNameInput") { EditText(this).apply { hint = "Device" } }
        btnCopyLatest = findOptionalView("btnCopyLatest") { Button(this).apply { text = "Copy" } }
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
        wv.addJavascriptInterface(MailBridge(), "AndroidBridge")

        wv.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (isMail) {
                    view?.evaluateJavascript(mailWatcherJs, null)
                } else {
                    syncMetaConfig()
                    view?.evaluateJavascript(metaEngineJs, null)
                    if (isRunning && detectedMail.isNotBlank() && !mailFilledThisCycle) {
                        pushMailToMeta(detectedMail)
                    }
                }
            }
        }
    }

    private fun setupWebViews() {
        configureWebView(webMail, isMail = true)
        configureWebView(webMeta, isMail = false)

        webMail.loadUrl("https://tempmail.fish/")
        webMeta.loadUrl("https://auth.meta.com/")
    }

    private fun syncMetaConfig() {
        val dev = etDeviceNameInput.text.toString().trim().ifBlank { "AshrafulBot" }.replace("'", "\\'")
        val pass = etPasswordInput.text.toString().trim().replace("'", "\\'")
        webMeta.evaluateJavascript("window.__mbDevice='$dev';window.__mbPass='$pass';", null)
    }

    private fun setupControls() {
        btnPanelConsole.setOnClickListener { switchBottomPanel(0) }
        btnPanelAccounts.setOnClickListener {
            refreshSavedAccounts()
            switchBottomPanel(1)
        }
        tvAccountsBadge.setOnClickListener {
            refreshSavedAccounts()
            switchBottomPanel(1)
        }

        btnStart.setOnClickListener {
            isRunning = true
            autoSavedThisCycle = false
            mailFilledThisCycle = false
            syncMetaConfig()
            log("Cycle started (2-WebView mode).")
            setStep(1, "Getting TempMail.fish")
            if (switchUseTempMail.isChecked) {
                webMail.evaluateJavascript("window.__fishNewEmail && window.__fishNewEmail()", null)
            }
            if (detectedMail.isNotBlank()) pushMailToMeta(detectedMail)
        }

        btnStop.setOnClickListener {
            isRunning = false
            savePipeRecord()
        }

        btnRestart.setOnClickListener {
            isRunning = false
            detectedMail = ""
            detectedTwoFaKey = ""
            autoSavedThisCycle = false
            mailFilledThisCycle = false
            seenOtps.clear()
            tvActiveMail.text = "Fish: refreshing..."
            webMail.reload()
            webMeta.loadUrl("https://auth.meta.com/")
            isRunning = true
            setStep(1, "Restarted")
        }

        btnCopyLatest.setOnClickListener {
            val latest = vaultFile.readLines().lastOrNull { it.isNotBlank() } ?: ""
            if (latest.isBlank()) {
                Toast.makeText(this, "No saved line yet", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("meta_account", latest))
            Toast.makeText(this, "Copied: $latest", Toast.LENGTH_SHORT).show()
        }
    }

    private fun pushMailToMeta(mail: String) {
        val esc = mail.replace("\\", "\\\\").replace("'", "\\'")
        syncMetaConfig()
        webMeta.evaluateJavascript("window.__metaUseMail && window.__metaUseMail('$esc')") { res ->
            log("Meta mail action: $res")
            if (res == "\"filled_mail\"") mailFilledThisCycle = true
            setStep(3, "Mail sent to Meta")
        }
    }

    private fun switchBottomPanel(index: Int) {
        scrollConsole.visibility = if (index == 0) View.VISIBLE else View.GONE
        scrollAccounts.visibility = if (index == 1) View.VISIBLE else View.GONE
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

    private fun savePipeRecord() {
        val mail = detectedMail.ifBlank { "no_mail" }
        val phone = etPhoneInput.text.toString().trim().ifBlank { "no_phone" }
        val pass = etPasswordInput.text.toString().trim().ifBlank { "no_pass" }
        val twoFa = detectedTwoFaKey.ifBlank { "2fa_pending" }
        val line = "$mail|$phone|$pass|$twoFa"
        vaultFile.appendText(line + "\n")
        refreshSavedAccounts()
        log("Saved -> $line")
        setStep(8, "Saved")
    }

    private fun generateTotp6(secretBase32: String): String? {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val clean = secretBase32.uppercase(Locale.US).replace(Regex("[^A-Z2-7]"), "")
        if (clean.isEmpty()) return null
        var buf = 0; var bits = 0
        val out = ArrayList<Byte>()
        for (ch in clean) {
            val idx = alphabet.indexOf(ch); if (idx < 0) return null
            buf = (buf shl 5) or idx; bits += 5
            if (bits >= 8) { out.add(((buf shr (bits - 8)) and 0xFF).toByte()); bits -= 8 }
        }
        val counter = (System.currentTimeMillis() / 1000L) / 30L
        val msg = ByteBuffer.allocate(8).putLong(counter).array()
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(out.toByteArray(), "HmacSHA1"))
        val h = mac.doFinal(msg)
        val off = h[h.size - 1].toInt() and 0x0F
        val bin = ((h[off].toInt() and 0x7F) shl 24) or ((h[off + 1].toInt() and 0xFF) shl 16) or
            ((h[off + 2].toInt() and 0xFF) shl 8) or (h[off + 3].toInt() and 0xFF)
        return String.format(Locale.US, "%06d", bin % 1_000_000)
    }

    private fun refreshSavedAccounts() {
        val lines = vaultFile.readLines().filter { it.isNotBlank() }
        runOnUiThread {
            tvAccountsBadge.text = "Accounts (${lines.size})"
            tvSavedAccounts.text = if (lines.isEmpty()) "No saved accounts yet." else lines.joinToString("\n")
        }
    }

    inner class MailBridge {
        @JavascriptInterface
        fun onMailDetected(mail: String) {
            val c = mail.trim()
            if (c.isEmpty() || c == detectedMail) return
            detectedMail = c
            mainHandler.post {
                tvActiveMail.text = "Fish: $c"
                log("Mail detected: $c")
                if (isRunning) pushMailToMeta(c)
            }
        }

        @JavascriptInterface
        fun onOtpReceived(code: String) {
            val c = code.trim()
            if (c.length !in 4..8 || !seenOtps.add(c)) return
            mainHandler.post {
                log("OTP: $c")
                webMeta.evaluateJavascript("window.__metaFillOtp && window.__metaFillOtp('$c')", null)
                setStep(5, "OTP filled")
            }
        }

        @JavascriptInterface
        fun onTwoFaKeyDetected(key: String) {
            val c = key.replace(Regex("\\s+"), "").trim()
            if (c.length < 16 || c == detectedTwoFaKey) return
            detectedTwoFaKey = c
            mainHandler.post {
                val otp = generateTotp6(c) ?: return@post
                log("2FA key: $c -> TOTP: $otp")
                webMeta.evaluateJavascript("window.__metaFillOtp && window.__metaFillOtp('$otp')", null)
            }
        }

        @JavascriptInterface
        fun onTwoFaCompleted(status: String) {
            mainHandler.post {
                if (autoSavedThisCycle) return@post
                autoSavedThisCycle = true
                log("2FA $status -> auto saving.")
                savePipeRecord()
            }
        }
    }
}
