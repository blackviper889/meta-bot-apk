package com.ashraful.metabot

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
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
    private var detectedTwoFaKey = ""
    private var lastOtp = ""
    private var autoSavedThisCycle = false
    private var dobAttemptedThisPage = false
    private val seenOtps = mutableSetOf<String>()

    private lateinit var vaultFile: File

    private val mailWatcherJs = """
        (function () {
            if (window.__fishWatcherInstalled) return;
            window.__fishWatcherInstalled = true;

            let lastMail = '';
            let lastOtp = '';

            const sendMail = (mail) => {
                const clean = (mail || '').trim();
                if (!clean || !clean.includes('@') || clean === lastMail) return;
                lastMail = clean;
                try {
                    if (window.AndroidBridge && window.AndroidBridge.onMailDetected) {
                        window.AndroidBridge.onMailDetected(clean);
                    }
                } catch (e) {}
            };

            const sendOtp = (code) => {
                const clean = (code || '').trim();
                if (!/^\d{4,8}$/.test(clean) || clean === lastOtp) return;
                lastOtp = clean;
                try {
                    if (window.AndroidBridge && window.AndroidBridge.onOtpReceived) {
                        window.AndroidBridge.onOtpReceived(clean);
                    }
                } catch (e) {}
            };

            const collectTextDeep = (root) => {
                if (!root) return '';
                let out = '';
                const walk = (node) => {
                    if (!node) return;
                    if (node.nodeType === 3) {
                        out += ' ' + node.nodeValue;
                        return;
                    }
                    if (node.nodeType === 1) {
                        const tag = (node.tagName || '').toLowerCase();
                        if (tag === 'script' || tag === 'style' || tag === 'noscript' || node.id === '__mb_dom_panel') return;
                        if (node.shadowRoot) walk(node.shadowRoot);
                        for (const child of node.childNodes) walk(child);
                    }
                };
                walk(root);
                return out;
            };

            window.__fishNewEmail = () => {
                const target = [...document.querySelectorAll('button')].find(
                    (b) => (b.innerText || '').trim() === 'New Email'
                );
                if (!target) return false;
                lastMail = '';
                lastOtp = '';
                target.click();
                return true;
            };

            window.__fishRefreshInbox = () => {
                const target = [...document.querySelectorAll('button')].find(
                    (b) => (b.innerText || '').trim() === 'Refresh'
                );
                if (!target) return false;
                target.click();
                return true;
            };

            const scan = () => {
                const input = document.querySelector('input#emailInput');
                if (input && input.value) sendMail(input.value);

                const text = collectTextDeep(document.body).trim();
                if (!text) return;

                const lower = text.toLowerCase();
                const hasOtpContext =
                    lower.includes('confirmation code') ||
                    lower.includes('notification@email.meta.com') ||
                    lower.includes('confirm your email address') ||
                    lower.includes('verify') ||
                    lower.includes('otp');
                if (!hasOtpContext) return;

                const matches = text.match(/\b\d{6,8}\b/g) || [];
                for (const code of matches) {
                    const n = parseInt(code, 10);
                    if (n >= 1900 && n <= 2099) continue;
                    if (['000000', '123456', '12345678'].includes(code)) continue;
                    sendOtp(code);
                    break;
                }
            };

            const obs = new MutationObserver(() => scan());
            obs.observe(document.documentElement || document.body, {
                childList: true,
                subtree: true,
                characterData: true
            });

            setInterval(scan, 3500);
            setTimeout(scan, 1200);
        })();
    """.trimIndent()

    private val metaSignupHelperJs = """
        (function () {
            if (window.__metaHelperInstalled) return;
            window.__metaHelperInstalled = true;

            const isVisible = (el) => {
                if (!el) return false;
                const r = el.getBoundingClientRect();
                const s = getComputedStyle(el);
                return r.width > 0 && r.height > 0 && s.visibility !== 'hidden' && s.display !== 'none';
            };

            const clickByText = (labels) => {
                const nodes = [...document.querySelectorAll('div,button,[role="button"]')].filter(isVisible);
                for (const want of labels) {
                    const el = nodes.find((n) => {
                        const aria = (n.getAttribute('aria-label') || '').trim().toLowerCase();
                        const txt = (n.innerText || '').trim().toLowerCase();
                        const w = want.toLowerCase();
                        return aria === w || txt === w || txt.startsWith(w);
                    });
                    if (el) { el.click(); return true; }
                }
                return false;
            };

            window.__metaPickBirthYear1990to1999 = async () => {
                const bodyText = (document.body && document.body.innerText) || '';
                if (!bodyText.toLowerCase().includes("what's your date of birth")) return 'not_dob';

                const targetYear = String(Math.floor(Math.random() * 10) + 1990);
                const nodes = [...document.querySelectorAll('div,button,[role="button"],[role="option"],li,span')].filter(isVisible);
                const yearBox = nodes.find((n) => /^(19|20)\d{2}$/.test((n.innerText || '').trim()));
                if (yearBox) yearBox.click();

                for (let i = 0; i < 35; i++) {
                    await new Promise((r) => setTimeout(r, 140));
                    const fresh = [...document.querySelectorAll('div,button,[role="option"],li,span')].filter(isVisible);
                    const hit = fresh.find((n) => (n.innerText || '').trim() === targetYear);
                    if (hit) {
                        hit.scrollIntoView({ block: 'center', behavior: 'instant' });
                        hit.click();
                        await new Promise((r) => setTimeout(r, 300));
                        clickByText(['Continue']);
                        return targetYear;
                    }
                    const scroller = fresh.find((n) => n.scrollHeight > n.clientHeight + 40);
                    if (scroller) scroller.scrollTop += 260;
                }
                return 'missed';
            };
        })();
    """.trimIndent()

    private val accountsCenterHelperJs = """
        (function () {
            if (window.__acHelperInstalled) return;
            window.__acHelperInstalled = true;

            const isVisible = (el) => {
                if (!el) return false;
                const r = el.getBoundingClientRect();
                const s = getComputedStyle(el);
                return r.width > 0 && r.height > 0 && s.visibility !== 'hidden' && s.display !== 'none';
            };

            const clickByText = (labels) => {
                const nodes = [...document.querySelectorAll('div,button,[role="button"]')].filter(isVisible);
                for (const want of labels) {
                    const el = nodes.find((n) => {
                        const aria = (n.getAttribute('aria-label') || '').trim().toLowerCase();
                        const txt = (n.innerText || '').trim().toLowerCase();
                        const w = want.toLowerCase();
                        return aria === w || txt === w || txt.startsWith(w);
                    });
                    if (el) { el.click(); return true; }
                }
                return false;
            };

            const setReactInput = (el, val) => {
                if (!el) return false;
                el.focus();
                const proto = el.tagName === 'TEXTAREA'
                    ? window.HTMLTextAreaElement.prototype
                    : window.HTMLInputElement.prototype;
                const setter = Object.getOwnPropertyDescriptor(proto, 'value');
                if (setter && setter.set) setter.set.call(el, val);
                else el.value = val;
                el.dispatchEvent(new Event('input', { bubbles: true }));
                el.dispatchEvent(new Event('change', { bubbles: true }));
                return true;
            };

            window.__acFillDeviceNameAndNext = (deviceName) => {
                const text = (document.body && document.body.innerText) || '';
                if (!text.toLowerCase().includes('connect device')) return false;
                const input = [...document.querySelectorAll('input[type="text"]')].find(isVisible);
                if (!input) return false;
                setReactInput(input, deviceName || 'MetaBot');
                setTimeout(() => clickByText(['Next']), 400);
                return true;
            };

            window.__acFill2FaCodeAndNext = (code) => {
                const input = [...document.querySelectorAll('input[type="text"]')].find(
                    (el) => isVisible(el) && (el.maxLength === 6 || el.getAttribute('autocomplete') === 'one-time-code')
                );
                if (!input) return false;
                setReactInput(input, code);
                setTimeout(() => clickByText(['Next']), 450);
                return true;
            };

            window.__acExtract2FaKeyAndState = () => {
                const text = (document.body && document.body.innerText) || '';
                const m = text.match(/\b[A-Z2-7]{4}(?:\s+[A-Z2-7]{4}){2,7}\b/);
                const key = m ? m[0].replace(/\s+/g, '').trim() : '';
                const isDoneScreen = text.toLowerCase().includes('your two-factor authentication has been set up');
                const isMethodOn = text.toLowerCase().includes('authentication method is on');
                try {
                    if (window.AndroidBridge) {
                        if (key && window.AndroidBridge.onTwoFaKeyDetected) {
                            window.AndroidBridge.onTwoFaKeyDetected(key);
                        }
                        if ((isDoneScreen || isMethodOn) && window.AndroidBridge.onTwoFaCompleted) {
                            window.AndroidBridge.onTwoFaCompleted(isDoneScreen ? 'done' : 'on');
                        }
                    }
                } catch (e) {}
                if (isDoneScreen) clickByText(['Done']);
                return JSON.stringify({ key, isDoneScreen, isMethodOn });
            };

            const obs = new MutationObserver(() => {
                window.__acExtract2FaKeyAndState();
            });
            obs.observe(document.documentElement || document.body, {
                childList: true,
                subtree: true,
                characterData: true
            });
            setInterval(() => window.__acExtract2FaKeyAndState(), 2500);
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

        etPhoneInput = findOptionalView("etPhoneInput") { EditText(this).apply { hint = "Phone (+880...)" } }
        etPasswordInput = findOptionalView("etPasswordInput") { EditText(this).apply { hint = "Account password" } }
        etDeviceNameInput = findOptionalView("etDeviceNameInput") { EditText(this).apply { hint = "Device name" } }
        btnCopyLatest = findOptionalView("btnCopyLatest") { Button(this).apply { text = "Copy" } }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView(wv: WebView, mode: Int) {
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

        when (mode) {
            0 -> {
                wv.addJavascriptInterface(MailBridge(), "AndroidBridge")
                wv.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        view?.evaluateJavascript(mailWatcherJs, null)
                    }
                }
            }
            1 -> {
                wv.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        dobAttemptedThisPage = false
                        view?.evaluateJavascript(metaSignupHelperJs) {
                            if (isRunning && !dobAttemptedThisPage) {
                                dobAttemptedThisPage = true
                                view.evaluateJavascript(
                                    "window.__metaPickBirthYear1990to1999 && window.__metaPickBirthYear1990to1999()"
                                ) { res ->
                                    if (res != null && res != "null" && res != "\"not_dob\"") {
                                        log("DOB year picker result: $res")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                wv.addJavascriptInterface(MailBridge(), "AndroidBridge")
                wv.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        view?.evaluateJavascript(accountsCenterHelperJs, null)
                        triggerDeviceNameIfPresent()
                        view?.evaluateJavascript("window.__acExtract2FaKeyAndState && window.__acExtract2FaKeyAndState()", null)
                    }
                }
            }
        }
    }

    private fun setupWebViews() {
        configureWebView(webMail, mode = 0)
        configureWebView(webMeta, mode = 1)
        configureWebView(webSecurity, mode = 2)

        webMail.loadUrl("https://tempmail.fish/")
        webMeta.loadUrl("https://auth.meta.com/")
        webSecurity.loadUrl("https://accountscenter.meta.com/password_and_security/two_factor")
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
        btnStop.setOnClickListener { savePipeRecord(autoStop = true) }
        btnRestart.setOnClickListener {
            stopCycle("Restarting cycle...")
            lastOtp = ""
            detectedMail = ""
            detectedTwoFaKey = ""
            autoSavedThisCycle = false
            dobAttemptedThisPage = false
            seenOtps.clear()
            tvActiveMail.text = "TempMail.fish: refreshing..."
            webMail.reload()
            startCycle()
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

    private fun startCycle() {
        if (isRunning) return
        isRunning = true
        lastOtp = ""
        detectedTwoFaKey = ""
        autoSavedThisCycle = false
        dobAttemptedThisPage = false
        log("Cycle started (Use TempMail.fish = ${switchUseTempMail.isChecked}).")
        setStep(1, "Generating new TempMail.fish")
        switchWebTab(0)
        if (switchUseTempMail.isChecked) {
            webMail.evaluateJavascript("window.__fishNewEmail && window.__fishNewEmail()", null)
        } else {
            webMail.evaluateJavascript(mailWatcherJs, null)
        }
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

        if (index == 0) webMail.bringToFront()
        if (index == 1) webMeta.bringToFront()
        if (index == 2) webSecurity.bringToFront()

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

    private fun triggerDeviceNameIfPresent() {
        val name = etDeviceNameInput.text.toString().trim().ifBlank { "AshrafulBot" }
        val escaped = name.replace("\\", "\\\\").replace("'", "\\'")
        webSecurity.evaluateJavascript(
            "window.__acFillDeviceNameAndNext && window.__acFillDeviceNameAndNext('$escaped')",
            null
        )
    }

    private fun autoFillTotpAndSubmit(secretBase32: String) {
        val code = generateTotp6(secretBase32) ?: return
        log("Generated TOTP: $code -> filling 2FA input...")
        webSecurity.evaluateJavascript(
            "window.__acFill2FaCodeAndNext && window.__acFill2FaCodeAndNext('$code')",
            null
        )
    }

    private fun generateTotp6(secretBase32: String): String? {
        val bytes = decodeBase32(secretBase32) ?: return null
        val counter = (System.currentTimeMillis() / 1000L) / 30L
        val buf = ByteBuffer.allocate(8).putLong(counter).array()
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(bytes, "HmacSHA1"))
        val hash = mac.doFinal(buf)
        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
        val otp = binary % 1_000_000
        return String.format(Locale.US, "%06d", otp)
    }

    private fun decodeBase32(input: String): ByteArray? {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val clean = input.uppercase(Locale.US).replace(Regex("[^A-Z2-7]"), "")
        if (clean.isEmpty()) return null
        var buffer = 0
        var bitsLeft = 0
        val out = ArrayList<Byte>()
        for (ch in clean) {
            val idx = alphabet.indexOf(ch)
            if (idx < 0) return null
            buffer = (buffer shl 5) or idx
            bitsLeft += 5
            if (bitsLeft >= 8) {
                out.add(((buffer shr (bitsLeft - 8)) and 0xFF).toByte())
                bitsLeft -= 8
            }
        }
        return out.toByteArray()
    }

    private fun savePipeRecord(autoStop: Boolean) {
        if (autoSavedThisCycle && !autoStop) return
        val mail = detectedMail.ifBlank { "no_mail" }
        val phone = etPhoneInput.text.toString().trim().ifBlank { "no_phone" }
        val pass = etPasswordInput.text.toString().trim().ifBlank { "no_pass" }
        val twoFa = detectedTwoFaKey.ifBlank { "2fa_pending" }

        val line = "$mail|$phone|$pass|$twoFa"
        vaultFile.appendText(line + "\n")
        autoSavedThisCycle = true
        refreshSavedAccounts()
        log("Saved -> $line")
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
                lines.joinToString("\n")
            }
        }
    }

    private fun injectOtpToMeta(code: String) {
        val js = """
            (function () {
                const el = document.querySelector('input[autocomplete="one-time-code"], input[maxlength="6"]');
                if (!el) return false;
                const setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');
                if (setter && setter.set) setter.set.call(el, '$code');
                else el.value = '$code';
                el.dispatchEvent(new Event('input', { bubbles: true }));
                el.dispatchEvent(new Event('change', { bubbles: true }));
                return true;
            })();
        """.trimIndent()

        webMeta.evaluateJavascript(js) { res ->
            if (res == "true") {
                log("OTP $code filled into Meta.")
                setStep(5, "OTP filled")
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
                if (isRunning && currentStep < 3) setStep(3, "Waiting Meta OTP")
            }
        }

        @JavascriptInterface
        fun onOtpReceived(code: String) {
            val clean = code.trim()
            if (clean.length !in 4..8 || seenOtps.contains(clean)) return
            seenOtps.add(clean)
            lastOtp = clean
            runOnUiThread {
                if (!isRunning) return@runOnUiThread
                log("New OTP from tempmail.fish: $clean")
                injectOtpToMeta(clean)
                setStep(4, "OTP ready")
            }
        }

        @JavascriptInterface
        fun onTwoFaKeyDetected(key: String) {
            val clean = key.replace(Regex("\\s+"), "").trim()
            if (clean.length < 16 || clean == detectedTwoFaKey) return
            detectedTwoFaKey = clean
            runOnUiThread {
                log("2FA key detected: $clean")
                autoFillTotpAndSubmit(clean)
            }
        }

        @JavascriptInterface
        fun onTwoFaCompleted(status: String) {
            runOnUiThread {
                if (autoSavedThisCycle) return@runOnUiThread
                log("2FA completed ($status) -> saving record.")
                savePipeRecord(autoStop = true)
            }
        }
    }
}
