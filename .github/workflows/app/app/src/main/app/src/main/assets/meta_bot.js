(() => {
  "use strict";
  if (window.__metaBotInjected) return;
  window.__metaBotInjected = true;

  let running = false;
  let generation = 0;

  const log = msg => {
    try { window.AndroidBot?.log(msg); } catch {}
  };
  const setStatus = (t, c = "#10B981") => {
    try { window.AndroidBot?.setStatus(t, c); } catch {}
  };
  const setProgress = (p, t) => {
    try { window.AndroidBot?.setProgress(p, t); } catch {}
  };
  const sleep = ms => new Promise(r => setTimeout(r, ms));
  const normDigits = s => (s || "").replace(/\D/g, "");

  function visible(el) {
    if (!el) return false;
    const r = el.getBoundingClientRect();
    const s = getComputedStyle(el);
    return r.width > 5 && r.height > 5 && s.visibility !== "hidden" && s.display !== "none" && s.opacity !== "0";
  }

  function getClickableParent(el) {
    return el.closest('a, button, [role="button"], [role="link"], [role="radio"], label') || el;
  }

  function fireRealClick(target) {
    const rect = target.getBoundingClientRect();
    const opts = { bubbles: true, cancelable: true, view: window, clientX: rect.left + rect.width / 2, clientY: rect.top + rect.height / 2 };
    target.dispatchEvent(new PointerEvent("pointerdown", opts));
    target.dispatchEvent(new MouseEvent("mousedown", opts));
    target.dispatchEvent(new PointerEvent("pointerup", opts));
    target.dispatchEvent(new MouseEvent("mouseup", opts));
    target.click();
  }

  function findText(text, exact = false) {
    const lower = text.toLowerCase();
    const primary = [...document.querySelectorAll('a, button, [role="button"], [role="link"], [role="radio"], label')].find(el => {
      if (!visible(el) || el.disabled || el.getAttribute("aria-disabled") === "true") return false;
      const t = (el.innerText || "").trim().toLowerCase();
      const a = (el.getAttribute("aria-label") || "").trim().toLowerCase();
      return exact ? (t === lower || a === lower) : (t === lower || a === lower || (t.includes(lower) && t.length < lower.length + 28));
    });
    if (primary) return primary;
    const fb = [...document.querySelectorAll('span, div')].find(el => {
      if (!visible(el) || el.children.length > 2) return false;
      const t = (el.innerText || "").trim().toLowerCase();
      return exact ? t === lower : (t === lower || (t.includes(lower) && t.length < lower.length + 20));
    });
    return fb ? getClickableParent(fb) : null;
  }

  async function waitFor(fn, token, timeout = 15000) {
    const start = Date.now();
    while (Date.now() - start < timeout) {
      if (!running || token !== generation) throw new Error("Stopped");
      const res = fn();
      if (res) return res;
      await sleep(250);
    }
    throw new Error("Timeout");
  }

  async function clickEl(el, label) {
    const t = getClickableParent(el);
    t.scrollIntoView({ behavior: "smooth", block: "center" });
    await sleep(150);
    fireRealClick(t);
    log("[CLICK] " + label);
  }

  async function fillNoKb(el, value, label, isDigits = false) {
    el.setAttribute("inputmode", "none");
    el.setAttribute("readonly", "readonly");
    for (let i = 0; i < 3; i++) {
      const tracker = el._valueTracker;
      if (tracker) tracker.setValue("");
      const setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, "value")?.set;
      if (setter) setter.call(el, value); else el.value = value;
      el.dispatchEvent(new InputEvent("input", { bubbles: true, inputType: "insertText", data: value }));
      el.dispatchEvent(new Event("change", { bubbles: true }));
      el.blur();
      await sleep(250);
      if (isDigits ? normDigits(el.value) === normDigits(value) : el.value === value) {
        log("[OK] " + label + " set");
        return true;
      }
    }
    return false;
  }

  function findContinueBtn() {
    return [...document.querySelectorAll('div[role="button"], button, a')].find(el =>
      visible(el) && !el.disabled && el.getAttribute("aria-disabled") !== "true" && (el.innerText || "").trim().toLowerCase() === "continue"
    ) || null;
  }

  function passwordField() {
    return [...document.querySelectorAll('input')].find(el => visible(el) && (el.type === "password" || /password/i.test(el.placeholder || "")));
  }

  function generatePhone(c) {
    const r = n => Array.from({ length: n }, () => Math.floor(Math.random() * 10)).join("");
    if (c === "BD") return "880" + ["13", "14", "15", "16", "17", "18", "19"][Math.floor(Math.random() * 7)] + r(8);
    if (c === "IN") return "91" + ["6", "7", "8", "9"][Math.floor(Math.random() * 4)] + r(9);
    return "1" + Math.floor(200 + Math.random() * 799) + Math.floor(200 + Math.random() * 799) + r(4);
  }

  function randomName() {
    const f = ["Arman", "Rafi", "Tanvir", "Sakib", "Nabil", "Fahim", "Rohan", "Sajib"];
    const l = ["Khan", "Ahmed", "Islam", "Hossain", "Rahman", "Hasan"];
    return { first: f[Math.floor(Math.random() * f.length)], last: l[Math.floor(Math.random() * l.length)] };
  }

  window.mbSubmitOtp = async (code) => {
    log("[OTP] Filling " + code);
    const inp = [...document.querySelectorAll('input')].find(el => visible(el));
    if (inp) {
      await fillNoKb(inp, code, "OTP Code", true);
      await sleep(400);
      const cont = findContinueBtn() || findText("Next", true);
      if (cont) await clickEl(cont, "Continue (OTP)");
    }
  };

  window.mbStop = () => {
    generation++;
    running = false;
    setStatus("STOPPED", "#F59E0B");
    setProgress(0, "Stopped");
    log("[STOP]");
  };

  window.mbStart = async (cfg) => {
    if (running) return;
    running = true;
    const token = ++generation;
    setStatus("RUNNING", "#38BDF8");

    try {
      const host = location.hostname.toLowerCase();
      if (host.includes("auth.meta.com")) {
        setProgress(10, "Signup");
        log("[START] Signup flow");
        if (findText("Use mobile number or email address")) {
          await clickEl(findText("Use mobile number or email address"), "Use email");
          await sleep(800);
        }
        const eInp = await waitFor(() => [...document.querySelectorAll('input')].find(el => visible(el) && el.type !== "password"), token, 8000).catch(() => null);
        if (eInp && document.body.innerText.toLowerCase().includes("mobile number or email")) {
          setProgress(25, "Email");
          await fillNoKb(eInp, cfg.email, "Email");
          await clickEl(await waitFor(findContinueBtn, token), "Continue");
          await sleep(1000);
        }
        if (findText("Get started")) {
          await clickEl(findText("Get started"), "Get started");
          await sleep(1000);
        }
        if (document.body.innerText.toLowerCase().includes("what's your name?")) {
          setProgress(45, "Name");
          const ins = [...document.querySelectorAll('input')].filter(visible);
          const nm = randomName();
          if (ins[0]) await fillNoKb(ins[0], nm.first, "First name");
          if (ins[1]) await fillNoKb(ins[1], nm.last, "Surname");
          await clickEl(await waitFor(findContinueBtn, token), "Continue");
          await sleep(1000);
        }
        if (document.body.innerText.toLowerCase().includes("date of birth")) {
          setProgress(60, "DOB");
          const yr = String(Math.floor(1990 + Math.random() * 10));
          const sel = [...document.querySelectorAll('select')].find(s => [...s.options].some(o => o.value === "1995"));
          if (sel) {
            sel.value = yr;
            sel.dispatchEvent(new Event("change", { bubbles: true }));
          }
          await clickEl(await waitFor(findContinueBtn, token), "Continue");
          await sleep(1000);
        }
        const pBox = await waitFor(passwordField, token, 8000).catch(() => null);
        if (pBox && document.body.innerText.toLowerCase().includes("create a password")) {
          setProgress(75, "Password");
          await fillNoKb(pBox, cfg.pass, "Password");
          await clickEl(await waitFor(findContinueBtn, token), "Continue");
          await sleep(1000);
        }
        const nn = await waitFor(() => findText("Not now", true), token, 6000).catch(() => null);
        if (nn) { await clickEl(nn, "Not now"); await sleep(1000); }
        const ag = await waitFor(() => findText("I agree", true), token, 6000).catch(() => null);
        if (ag) { await clickEl(ag, "I agree"); await sleep(1200); }

        setProgress(90, "Wait OTP");
        log("[WAIT] Enter OTP in top panel!");
        window.AndroidBot?.requestOtp();
      } else {
        const phone = generatePhone(cfg.country || "BD");
        log("[START] AC | +" + phone);
        setProgress(20, "Security");
        const pBox = passwordField();
        if (pBox && cfg.pass) {
          await fillNoKb(pBox, cfg.pass, "Password");
          await clickEl(await waitFor(findContinueBtn, token), "Continue");
        }
        setProgress(100, "Done");
        setStatus("DONE", "#10B981");
        log("[DONE] Ready on Accounts Center");
      }
    } catch (e) {
      setStatus("ERROR", "#EF4444");
      log("[ERR] " + e.message);
    } finally {
      running = false;
    }
  };
})();
