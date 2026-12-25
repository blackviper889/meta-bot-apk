(function () {
    if (window.__META_BOT_LOADED) return;
    window.__META_BOT_LOADED = true;
(function () {
    if (window.__META_BOT_LOADED) return;
    window.__META_BOT_LOADED = true;

    let isRunning = false;
    let currentEmail = "";
    let currentPass = "";
    let currentNumber = "";
    let current2FA = "OFF";
    let waitingForOtp = false;
    let loopTimer = null;

    function status(msg) {
        console.log("[META BOT]", msg);
        if (window.AndroidBot && AndroidBot.updateStatus) {
            AndroidBot.updateStatus(msg);
        }
    }

    function setReactValue(el, value) {
        if (!el) return;
        const setter = Object.getOwnPropertyDescriptor(
            window.HTMLInputElement.prototype, "value"
        ).set;
        setter.call(el, value);
        el.dispatchEvent(new Event("input", { bubbles: true }));
        el.dispatchEvent(new Event("change", { bubbles: true }));
    }

    function clickByText(texts) {
        const els = Array.from(document.querySelectorAll("button, div[role='button'], a, span"));
        for (const t of texts) {
            const found = els.find(e => e.innerText && e.innerText.trim().toLowerCase().includes(t.toLowerCase()));
            if (found) {
                found.click();
                return true;
            }
        }
        return false;
    }

    // কাজ শেষে সব ডেটা .txt-এ সেভ করে ব্রাউজার ক্লিয়ার করার ফাংশন
    function finishAndClear() {
        const line = `Number: ${currentNumber || "N/A"} | Pass: ${currentPass || "N/A"} | 2FA: ${current2FA}`;
        if (window.AndroidBot && AndroidBot.saveAccountTxt) {
            AndroidBot.saveAccountTxt(line);
        }
        status("✅ TXT-এ সেভ হয়েছে! ব্রাউজার ক্লিয়ার হচ্ছে...");

        try {
            localStorage.clear();
            sessionStorage.clear();
            document.cookie.split(";").forEach(c => {
                document.cookie = c.replace(/^ +/, "")
                    .replace(/=.*/, "=;expires=" + new Date().toUTCString() + ";path=/");
            });
        } catch (e) {}

        isRunning = false;
        waitingForOtp = false;
        clearInterval(loopTimer);

        setTimeout(() => {
            window.location.href = "https://accountscenter.meta.com/";
        }, 1200);
    }

    function generateBDNumber() {
        const prefixes = ["017", "013", "019", "014", "018", "016", "015"];
        const p = prefixes[Math.floor(Math.random() * prefixes.length)];
        let num = "+88" + p;
        for (let i = 0; i < 8; i++) num += Math.floor(Math.random() * 10);
        return num;
    }

    function runStep() {
        if (!isRunning || waitingForOtp) return;

        const bodyText = (document.body.innerText || "").toLowerCase();

        // ১. লগইন/ক্রিয়েট পেজে "Use mobile number or email address" ক্লিক করা
        if (bodyText.includes("use mobile number or email address")) {
            status("👉 Email/Number অপশন সিলেক্ট করা হচ্ছে...");
            clickByText(["use mobile number or email address"]);
            return;
        }

        // ২. OTP / Confirmation code পেজে থেমে যাওয়া
        if (bodyText.includes("confirmation code") || bodyText.includes("enter the code") || bodyText.includes("verify your email")) {
            waitingForOtp = true;
            status("📩 Gmail OTP দাও উপরের বক্সে এবং SUBMIT OTP চাপো!");
            return;
        }

        // ৩. Email ইনপুট বক্স পেলে Gmail বসানো
        const emailInput = document.querySelector("input[type='email'], input[name*='email'], input[placeholder*='email' i], input[placeholder*='Mobile number' i]");
        if (emailInput && !emailInput.value && currentEmail) {
            status("✍️ Gmail বসানো হচ্ছে...");
            setReactValue(emailInput, currentEmail);
            setTimeout(() => clickByText(["next", "continue", "submit"]), 600);
            return;
        }

        // ৪. Password ইনপুট বক্স পেলে Password বসানো
        const passInput = document.querySelector("input[type='password']");
        if (passInput && !passInput.value && currentPass) {
            status("🔑 Password বসানো হচ্ছে...");
            setReactValue(passInput, currentPass);
            setTimeout(() => clickByText(["next", "continue", "sign up", "confirm"]), 600);
            return;
        }

        // ৫. Account Center-এ Contact info / Phone number অ্যাড ও Gmail ডিলিট
        if (bodyText.includes("contact info") && bodyText.includes("personal details")) {
            status("📱 Contact info ওপেন করা হচ্ছে...");
            clickByText(["contact info"]);
            return;
        }

        if (bodyText.includes("add new contact")) {
            if (!currentNumber) {
                currentNumber = generateBDNumber();
                status("➕ নতুন নম্বর অ্যাড করা হচ্ছে: " + currentNumber);
                clickByText(["add new contact"]);
            } else if (currentEmail && bodyText.includes(currentEmail.toLowerCase())) {
                status("🗑 পুরোনো Gmail ডিলিট করা হচ্ছে...");
                clickByText([currentEmail]);
            }
            return;
        }

        // ৬. 2FA সেটআপ ডিটেক্ট
        if (bodyText.includes("two-factor authentication")) {
            current2FA = "ON";
            status("🔐 2FA চালু করা হচ্ছে...");
            clickByText(["turn on", "get started", "next", "done"]);
            return;
        }
    }

    // MainActivity.kt থেকে কল হওয়া ফাংশনগুলো
    window.__META_BOT_START = function (email, pass) {
        currentEmail = email || "";
        currentPass = pass || "Meta@12345";
        currentNumber = "";
        current2FA = "OFF";
        waitingForOtp = false;
        isRunning = true;

        status("🚀 বট কাজ শুরু করেছে...");
        clearInterval(loopTimer);
        loopTimer = setInterval(runStep, 1200);
    };

    window.__META_BOT_STOP = function () {
        isRunning = false;
        waitingForOtp = false;
        clearInterval(loopTimer);
        status("⏹ বট থামানো হয়েছে");
    };

    window.__META_BOT_SUBMIT_OTP = function (otp) {
        const otpInput = document.querySelector("input[type='text'], input[type='number'], input[type='tel']");
        if (otpInput) {
            setReactValue(otpInput, otp);
            waitingForOtp = false;
            status("✅ OTP সাবমিট করা হচ্ছে...");
            setTimeout(() => clickByText(["next", "continue", "confirm", "submit"]), 500);
        } else {
            status("⚠️ OTP বক্স পাওয়া যায়নি!");
        }
    };

    // ম্যানুয়ালি যেকোনো সময় TXT সেভ + ব্রাউজার ক্লিয়ার করতে চাইলে:
    window.__META_BOT_FINISH_AND_CLEAR = finishAndClear;
})();

    let isRunning = false;
    let currentEmail = "";
    let currentPass = "";
    let currentNumber = "";
    let current2FA = "OFF";
    let waitingForOtp = false;
    let loopTimer = null;

    function status(msg) {
        console.log("[META BOT]", msg);
        if (window.AndroidBot && AndroidBot.updateStatus) {
            AndroidBot.updateStatus(msg);
        }
    }

    function setReactValue(el, value) {
        if (!el) return;
        const setter = Object.getOwnPropertyDescriptor(
            window.HTMLInputElement.prototype, "value"
        ).set;
        setter.call(el, value);
        el.dispatchEvent(new Event("input", { bubbles: true }));
        el.dispatchEvent(new Event("change", { bubbles: true }));
    }

    function clickByText(texts) {
        const els = Array.from(document.querySelectorAll("button, div[role='button'], a, span"));
        for (const t of texts) {
            const found = els.find(e => e.innerText && e.innerText.trim().toLowerCase().includes(t.toLowerCase()));
            if (found) {
                found.click();
                return true;
            }
        }
        return false;
    }

    // কাজ শেষে সব ডেটা .txt-এ সেভ করে ব্রাউজার ক্লিয়ার করার ফাংশন
    function finishAndClear() {
        const line = `Number: ${currentNumber || "N/A"} | Pass: ${currentPass || "N/A"} | 2FA: ${current2FA}`;
        if (window.AndroidBot && AndroidBot.saveAccountTxt) {
            AndroidBot.saveAccountTxt(line);
        }
        status("✅ TXT-এ সেভ হয়েছে! ব্রাউজার ক্লিয়ার হচ্ছে...");

        try {
            localStorage.clear();
            sessionStorage.clear();
            document.cookie.split(";").forEach(c => {
                document.cookie = c.replace(/^ +/, "")
                    .replace(/=.*/, "=;expires=" + new Date().toUTCString() + ";path=/");
            });
        } catch (e) {}

        isRunning = false;
        waitingForOtp = false;
        clearInterval(loopTimer);

        setTimeout(() => {
            window.location.href = "https://accountscenter.meta.com/";
        }, 1200);
    }

    function generateBDNumber() {
        const prefixes = ["017", "013", "019", "014", "018", "016", "015"];
        const p = prefixes[Math.floor(Math.random() * prefixes.length)];
        let num = "+88" + p;
        for (let i = 0; i < 8; i++) num += Math.floor(Math.random() * 10);
        return num;
    }

    function runStep() {
        if (!isRunning || waitingForOtp) return;

        const bodyText = (document.body.innerText || "").toLowerCase();

        // ১. লগইন/ক্রিয়েট পেজে "Use mobile number or email address" ক্লিক করা
        if (bodyText.includes("use mobile number or email address")) {
            status("👉 Email/Number অপশন সিলেক্ট করা হচ্ছে...");
            clickByText(["use mobile number or email address"]);
            return;
        }

        // ২. OTP / Confirmation code পেজে থেমে যাওয়া
        if (bodyText.includes("confirmation code") || bodyText.includes("enter the code") || bodyText.includes("verify your email")) {
            waitingForOtp = true;
            status("📩 Gmail OTP দাও উপরের বক্সে এবং SUBMIT OTP চাপো!");
            return;
        }

        // ৩. Email ইনপুট বক্স পেলে Gmail বসানো
        const emailInput = document.querySelector("input[type='email'], input[name*='email'], input[placeholder*='email' i], input[placeholder*='Mobile number' i]");
        if (emailInput && !emailInput.value && currentEmail) {
            status("✍️ Gmail বসানো হচ্ছে...");
            setReactValue(emailInput, currentEmail);
            setTimeout(() => clickByText(["next", "continue", "submit"]), 600);
            return;
        }

        // ৪. Password ইনপুট বক্স পেলে Password বসানো
        const passInput = document.querySelector("input[type='password']");
        if (passInput && !passInput.value && currentPass) {
            status("🔑 Password বসানো হচ্ছে...");
            setReactValue(passInput, currentPass);
            setTimeout(() => clickByText(["next", "continue", "sign up", "confirm"]), 600);
            return;
        }

        // ৫. Account Center-এ Contact info / Phone number অ্যাড ও Gmail ডিলিট
        if (bodyText.includes("contact info") && bodyText.includes("personal details")) {
            status("📱 Contact info ওপেন করা হচ্ছে...");
            clickByText(["contact info"]);
            return;
        }

        if (bodyText.includes("add new contact")) {
            if (!currentNumber) {
                currentNumber = generateBDNumber();
                status("➕ নতুন নম্বর অ্যাড করা হচ্ছে: " + currentNumber);
                clickByText(["add new contact"]);
            } else if (currentEmail && bodyText.includes(currentEmail.toLowerCase())) {
                status("🗑 পুরোনো Gmail ডিলিট করা হচ্ছে...");
                clickByText([currentEmail]);
            }
            return;
        }

        // ৬. 2FA সেটআপ ডিটেক্ট
        if (bodyText.includes("two-factor authentication")) {
            current2FA = "ON";
            status("🔐 2FA চালু করা হচ্ছে...");
            clickByText(["turn on", "get started", "next", "done"]);
            return;
        }
    }

    // MainActivity.kt থেকে কল হওয়া ফাংশনগুলো
    window.__META_BOT_START = function (email, pass) {
        currentEmail = email || "";
        currentPass = pass || "Meta@12345";
        currentNumber = "";
        current2FA = "OFF";
        waitingForOtp = false;
        isRunning = true;

        status("🚀 বট কাজ শুরু করেছে...");
        clearInterval(loopTimer);
        loopTimer = setInterval(runStep, 1200);
    };

    window.__META_BOT_STOP = function () {
        isRunning = false;
        waitingForOtp = false;
        clearInterval(loopTimer);
        status("⏹ বট থামানো হয়েছে");
    };

    window.__META_BOT_SUBMIT_OTP = function (otp) {
        const otpInput = document.querySelector("input[type='text'], input[type='number'], input[type='tel']");
        if (otpInput) {
            setReactValue(otpInput, otp);
            waitingForOtp = false;
            status("✅ OTP সাবমিট করা হচ্ছে...");
            setTimeout(() => clickByText(["next", "continue", "confirm", "submit"]), 500);
        } else {
            status("⚠️ OTP বক্স পাওয়া যায়নি!");
        }
    };

    // ম্যানুয়ালি যেকোনো সময় TXT সেভ + ব্রাউজার ক্লিয়ার করতে চাইলে:
    window.__META_BOT_FINISH_AND_CLEAR = finishAndClear;
})();
