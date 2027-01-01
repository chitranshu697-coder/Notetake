(() => {
  const cfg = window.MORPH_CONFIG;
  const SESSION_KEY = "morph_web_session";
  const THEME_KEY = "morph_web_theme";
  const SOUND_KEY = "morph_web_sound";

  // --- Subtle Web Audio Liquid Droplet Sound (zero external files) ---
  let audioCtx = null;
  let soundEnabled = localStorage.getItem(SOUND_KEY) !== "off";

  function playDroplet() {
    if (!soundEnabled) return;
    try {
      const Ctx = window.AudioContext || window.webkitAudioContext;
      if (!Ctx) return;
      if (!audioCtx) audioCtx = new Ctx();
      if (audioCtx.state === "suspended") audioCtx.resume();

      const now = audioCtx.currentTime;
      const osc = audioCtx.createOscillator();
      const gain = audioCtx.createGain();

      osc.type = "sine";
      osc.frequency.setValueAtTime(320, now);
      osc.frequency.exponentialRampToValueAtTime(680, now + 0.08);

      gain.gain.setValueAtTime(0.0001, now);
      gain.gain.linearRampToValueAtTime(0.08, now + 0.014);
      gain.gain.exponentialRampToValueAtTime(0.0001, now + 0.14);

      osc.connect(gain);
      gain.connect(audioCtx.destination);
      osc.start(now);
      osc.stop(now + 0.15);
    } catch (_) {
      // Audio is purely optional
    }
  }

  // --- Theme Mode (System / Dark / Light) ---
  const themeOrder = ["system", "dark", "light"];
  const root = document.documentElement;
  const savedTheme = localStorage.getItem(THEME_KEY) || "system";
  root.setAttribute("data-theme", savedTheme);

  const themeToggle = document.getElementById("themeToggle");
  themeToggle?.addEventListener("click", () => {
    const current = root.getAttribute("data-theme") || "system";
    const next = themeOrder[(themeOrder.indexOf(current) + 1) % themeOrder.length];
    root.setAttribute("data-theme", next);
    localStorage.setItem(THEME_KEY, next);
    themeToggle.title = `Theme: ${next.charAt(0).toUpperCase() + next.slice(1)}`;
    playDroplet();
  });

  // --- Sound Toggle ---
  const soundToggle = document.getElementById("soundToggle");
  function updateSoundUi() {
    if (!soundToggle) return;
    soundToggle.style.opacity = soundEnabled ? "1" : "0.45";
    soundToggle.title = soundEnabled ? "UI sound: On" : "UI sound: Off";
  }
  updateSoundUi();
  soundToggle?.addEventListener("click", () => {
    soundEnabled = !soundEnabled;
    localStorage.setItem(SOUND_KEY, soundEnabled ? "on" : "off");
    updateSoundUi();
    if (soundEnabled) playDroplet();
  });

  // --- Flight Scroll Progress Hairline ---
  const progressBar = document.getElementById("flightProgressBar");
  function updateProgress() {
    if (!progressBar) return;
    const max = document.documentElement.scrollHeight - window.innerHeight;
    const pct = max > 0 ? Math.min(100, Math.max(0, (window.scrollY / max) * 100)) : 0;
    progressBar.style.width = `${pct}%`;
  }
  window.addEventListener("scroll", updateProgress, { passive: true });
  updateProgress();

  // --- Smooth Chapter Reveal Observer ---
  const reveals = document.querySelectorAll(".reveal");
  const observer = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add("visible");
          observer.unobserve(entry.target);
        }
      });
    },
    { threshold: 0.14 }
  );
  reveals.forEach((el) => observer.observe(el));

  // --- Interactive Hero Glass Phone Preview ---
  const dockButtons = document.querySelectorAll(".dock-btn");
  const phoneViews = document.querySelectorAll(".phone-view");
  dockButtons.forEach((btn) => {
    btn.addEventListener("click", () => {
      const target = btn.getAttribute("data-target");
      dockButtons.forEach((b) => {
        const active = b === btn;
        b.classList.toggle("active", active);
        b.setAttribute("aria-selected", String(active));
      });
      phoneViews.forEach((v) => {
        v.classList.toggle("active", v.getAttribute("data-view") === target);
      });
      playDroplet();
    });
  });

  // --- Interactive Live Pomodoro Demo Ring ---
  const RING_CIRCUMFERENCE = 578;
  const TOTAL_DEMO_SEC = 25 * 60;
  let demoRemaining = TOTAL_DEMO_SEC;
  let demoInterval = null;

  const demoDisplay = document.getElementById("demoTimerDisplay");
  const demoProgress = document.getElementById("demoRingProgress");
  const demoToggle = document.getElementById("demoTimerToggle");
  const demoReset = document.getElementById("demoTimerReset");

  function renderDemoTimer() {
    const m = String(Math.floor(demoRemaining / 60)).padStart(2, "0");
    const s = String(demoRemaining % 60).padStart(2, "0");
    if (demoDisplay) demoDisplay.textContent = `${m}:${s}`;
    if (demoProgress) {
      const pct = 1 - demoRemaining / TOTAL_DEMO_SEC;
      demoProgress.style.strokeDashoffset = String(RING_CIRCUMFERENCE * (1 - pct));
    }
  }
  renderDemoTimer();

  demoToggle?.addEventListener("click", () => {
    playDroplet();
    if (demoInterval) {
      clearInterval(demoInterval);
      demoInterval = null;
      demoToggle.textContent = "Resume";
      return;
    }
    demoToggle.textContent = "Pause";
    demoInterval = setInterval(() => {
      if (demoRemaining > 0) {
        demoRemaining -= 1;
        renderDemoTimer();
      } else {
        clearInterval(demoInterval);
        demoInterval = null;
        demoToggle.textContent = "Start";
      }
    }, 1000);
  });

  demoReset?.addEventListener("click", () => {
    playDroplet();
    if (demoInterval) clearInterval(demoInterval);
    demoInterval = null;
    demoRemaining = TOTAL_DEMO_SEC;
    if (demoToggle) demoToggle.textContent = "Start";
    renderDemoTimer();
  });

  // --- Interactive Calendar Week Strip ---
  const sampleAgenda = {
    "28": [
      { title: "Weekly planning", time: "09:00 – 09:30" },
      { title: "Deep focus block", time: "10:00 – 12:00" }
    ],
    "29": [
      { title: "Notes cleanup & review", time: "11:00 – 11:45" },
      { title: "Evening walk reminder", time: "18:30" }
    ],
    "30": [
      { title: "Project check-in", time: "14:00 – 14:45" }
    ],
    "31": [
      { title: "Year-end reflection", time: "10:00 – 11:00" },
      { title: "Set January goals", time: "16:00 – 17:00" }
    ],
    "1": [
      { title: "Fresh start checklist", time: "09:30 – 10:00" }
    ],
    "2": [
      { title: "Reading session", time: "15:00 – 16:00" }
    ],
    "3": [
      { title: "Plan next week", time: "19:00 – 19:30" }
    ]
  };

  const dayPills = document.querySelectorAll(".day-pill");
  const agendaBox = document.getElementById("demoAgenda");

  function renderAgenda(day) {
    if (!agendaBox) return;
    const items = sampleAgenda[day] || [];
    agendaBox.innerHTML = items
      .map(
        (item) =>
          `<div class="agenda-item"><strong>${item.title}</strong><span>${item.time}</span></div>`
      )
      .join("");
  }
  renderAgenda("31");

  dayPills.forEach((pill) => {
    pill.addEventListener("click", () => {
      dayPills.forEach((p) => p.classList.remove("active"));
      pill.classList.add("active");
      renderAgenda(pill.getAttribute("data-day"));
      playDroplet();
    });
  });

  // --- Supabase Auth & Private APK Download Gate ---
  let authMode = "signup";
  let currentSession = loadSession();

  const tabSignUp = document.getElementById("tabSignUp");
  const tabSignIn = document.getElementById("tabSignIn");
  const nameFieldGroup = document.getElementById("nameFieldGroup");
  const fullNameInput = document.getElementById("fullNameInput");
  const emailInput = document.getElementById("emailInput");
  const passwordInput = document.getElementById("passwordInput");
  const authForm = document.getElementById("authForm");
  const authSubmitBtn = document.getElementById("authSubmitBtn");
  const authMessage = document.getElementById("authMessage");

  const authGateView = document.getElementById("authGateView");
  const unlockedView = document.getElementById("unlockedView");
  const welcomeUserText = document.getElementById("welcomeUserText");
  const welcomeUserEmail = document.getElementById("welcomeUserEmail");
  const welcomeIntentionText = document.getElementById("welcomeIntentionText");
  const intentionBlock = document.getElementById("intentionBlock");
  const intentionChips = document.querySelectorAll(".intention-chip");
  const apkVersionLabel = document.getElementById("apkVersionLabel");
  const downloadApkBtn = document.getElementById("downloadApkBtn");
  const downloadMessage = document.getElementById("downloadMessage");
  const signOutBtn = document.getElementById("signOutBtn");

  let selectedIntention = "Focus";
  intentionChips.forEach((chip) => {
    chip.addEventListener("click", () => {
      selectedIntention = chip.getAttribute("data-intention") || "Focus";
      intentionChips.forEach((c) => c.classList.toggle("active", c === chip));
      if (navigator.vibrate) navigator.vibrate(8);
      playDroplet();
    });
  });

  if (apkVersionLabel) apkVersionLabel.textContent = `v${cfg.APP_VERSION}`;

  function loadSession() {
    try {
      const raw = localStorage.getItem(SESSION_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch (_) {
      return null;
    }
  }

  function saveSession(session) {
    currentSession = session;
    if (session) localStorage.setItem(SESSION_KEY, JSON.stringify(session));
    else localStorage.removeItem(SESSION_KEY);
    renderAuthState();
  }

  function renderAuthState() {
    const signedIn = Boolean(currentSession && currentSession.access_token);
    authGateView?.classList.toggle("hidden", signedIn);
    unlockedView?.classList.toggle("hidden", !signedIn);
    if (signedIn && currentSession) {
      const name = currentSession.full_name || "aboard";
      if (welcomeUserText) {
        welcomeUserText.textContent =
          name === "aboard" ? "Welcome aboard" : `Welcome, ${name}`;
      }
      if (welcomeUserEmail) {
        welcomeUserEmail.textContent = currentSession.email || "";
      }
      if (welcomeIntentionText) {
        const intent = currentSession.first_intention || selectedIntention;
        welcomeIntentionText.textContent = `First shift: ${intent}. Every small touch counts.`;
      }
    }
  }

  function setAuthMode(mode) {
    authMode = mode;
    const isSignUp = mode === "signup";
    tabSignUp?.classList.toggle("primary", isSignUp);
    tabSignUp?.classList.toggle("secondary", !isSignUp);
    tabSignUp?.setAttribute("aria-selected", String(isSignUp));
    tabSignIn?.classList.toggle("primary", !isSignUp);
    tabSignIn?.classList.toggle("secondary", isSignUp);
    tabSignIn?.setAttribute("aria-selected", String(!isSignUp));
    nameFieldGroup?.classList.toggle("hidden", !isSignUp);
    intentionBlock?.classList.toggle("hidden", !isSignUp);
    if (authSubmitBtn) {
      authSubmitBtn.textContent = isSignUp
        ? "Initiate Change & Download"
        : "Sign In & Continue";
    }
    if (authMessage) authMessage.textContent = "";
    playDroplet();
  }

  tabSignUp?.addEventListener("click", () => setAuthMode("signup"));
  tabSignIn?.addEventListener("click", () => setAuthMode("signin"));

  const googleSignInBtn = document.getElementById("googleSignInBtn");
  const inAppBrowserHint = document.getElementById("inAppBrowserHint");
  const defaultGoogleBtnHtml = googleSignInBtn ? googleSignInBtn.innerHTML : "";
  let googleSlowTimer = null;

  function isInAppBrowser() {
    const ua = navigator.userAgent || "";
    return /Instagram|FBAN|FBAV|FB_IAB|Messenger|Line\/|Twitter|Snapchat/i.test(ua);
  }

  function resetGoogleButton() {
    if (googleSlowTimer) {
      clearTimeout(googleSlowTimer);
      googleSlowTimer = null;
    }
    if (googleSignInBtn) {
      googleSignInBtn.disabled = false;
      googleSignInBtn.innerHTML = defaultGoogleBtnHtml;
    }
  }

  if (inAppBrowserHint && isInAppBrowser()) {
    inAppBrowserHint.textContent =
      "Opened inside an app? Tap ⋮ → Open in Chrome for faster Google sign-in.";
    inAppBrowserHint.classList.remove("hidden");
  }

  window.addEventListener("pageshow", () => {
    resetGoogleButton();
  });

  googleSignInBtn?.addEventListener("click", () => {
    if (googleSignInBtn.disabled) return;
    playDroplet();
    if (navigator.vibrate) navigator.vibrate(8);

    googleSignInBtn.disabled = true;
    googleSignInBtn.innerHTML =
      '<span class="google-spinner" aria-hidden="true"></span><span>Connecting to Google...</span>';
    if (authMessage) authMessage.textContent = "";

    googleSlowTimer = setTimeout(() => {
      if (authMessage) {
        authMessage.textContent =
          "Taking longer than usual. If you're in an app browser, tap ⋮ → Open in Chrome.";
      }
    }, 6000);

    const redirectTo = encodeURIComponent(cfg.AUTH_REDIRECT_URL);
    window.location.assign(
      `${cfg.SUPABASE_URL}/auth/v1/authorize?provider=google&redirect_to=${redirectTo}`
    );
  });

  function decodeJwtPayload(token) {
    try {
      const part = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
      const json = decodeURIComponent(
        atob(part)
          .split("")
          .map((c) => "%" + ("00" + c.charCodeAt(0).toString(16)).slice(-2))
          .join("")
      );
      return JSON.parse(json);
    } catch (_) {
      return null;
    }
  }

  // Surface OAuth errors returned in hash or query string instead of failing silently
  const searchParams = new URLSearchParams(window.location.search || "");
  const hashParams = new URLSearchParams(
    window.location.hash ? window.location.hash.slice(1) : ""
  );
  const oauthErrorDesc =
    hashParams.get("error_description") ||
    searchParams.get("error_description") ||
    hashParams.get("error") ||
    searchParams.get("error");

  if (oauthErrorDesc) {
    resetGoogleButton();
    if (authMessage) {
      authMessage.textContent = decodeURIComponent(oauthErrorDesc.replace(/\+/g, " "));
    }
    window.history.replaceState({}, document.title, window.location.pathname + "#download");
    document.getElementById("download")?.scrollIntoView({ behavior: "smooth" });
  }

  // Handle Google OAuth and email confirmation redirect back to this page
  if (window.location.hash && window.location.hash.includes("access_token=")) {
    const access = hashParams.get("access_token");
    const refresh = hashParams.get("refresh_token");
    const payload = access ? decodeJwtPayload(access) : null;
    if (access && payload?.sub) {
      const oauthSession = {
        access_token: access,
        refresh_token: refresh || "",
        user_id: payload.sub,
        email: payload.email || "",
        full_name: payload.user_metadata?.full_name || payload.user_metadata?.name || "",
        first_intention: payload.user_metadata?.first_intention || selectedIntention
      };
      saveSession(oauthSession);
      upsertLead(oauthSession, false);
      window.history.replaceState({}, document.title, window.location.pathname + "#download");
      document.getElementById("download")?.scrollIntoView({ behavior: "smooth" });
    }
  }

  async function upsertLead(session, incrementDownload = false) {
    try {
      const headers = {
        apikey: cfg.SUPABASE_PUBLISHABLE_KEY,
        Authorization: `Bearer ${session.access_token}`,
        "Content-Type": "application/json",
        Prefer: "resolution=merge-duplicates,return=minimal"
      };

      let count = 0;
      if (incrementDownload) {
        const res = await fetch(
          `${cfg.SUPABASE_URL}/rest/v1/download_leads?user_id=eq.${session.user_id}&select=download_count`,
          { headers }
        );
        if (res.ok) {
          const rows = await res.json();
          if (rows[0]?.download_count) count = Number(rows[0].download_count);
        }
        count += 1;
      }

      await fetch(`${cfg.SUPABASE_URL}/rest/v1/download_leads`, {
        method: "POST",
        headers,
        body: JSON.stringify({
          user_id: session.user_id,
          full_name: session.full_name || "",
          email: session.email || "",
          app_version: cfg.APP_VERSION,
          ...(incrementDownload
            ? { download_count: count, last_downloaded_at: new Date().toISOString() }
            : {})
        })
      });
    } catch (_) {
      // Lead logging never blocks UX if table hasn't been created yet
    }
  }

  authForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    playDroplet();

    const fullName = fullNameInput?.value.trim() || "";
    const email = emailInput?.value.trim() || "";
    const password = passwordInput?.value || "";

    if (!email.includes("@")) {
      authMessage.textContent = "Please enter a valid email address.";
      return;
    }
    if (password.length < 6) {
      authMessage.textContent = "Password must be at least 6 characters.";
      return;
    }

    authSubmitBtn.disabled = true;
    authMessage.textContent = authMode === "signup" ? "Creating your account..." : "Signing you in...";

    try {
      const endpoint =
        authMode === "signup"
          ? `${cfg.SUPABASE_URL}/auth/v1/signup?redirect_to=${encodeURIComponent(cfg.AUTH_REDIRECT_URL)}`
          : `${cfg.SUPABASE_URL}/auth/v1/token?grant_type=password`;

      const payload =
        authMode === "signup"
          ? { email, password, data: { full_name: fullName, first_intention: selectedIntention } }
          : { email, password };

      const res = await fetch(endpoint, {
        method: "POST",
        headers: {
          apikey: cfg.SUPABASE_PUBLISHABLE_KEY,
          "Content-Type": "application/json"
        },
        body: JSON.stringify(payload)
      });

      const data = await res.json();
      if (!res.ok) {
        authMessage.textContent =
          data.msg || data.error_description || data.message || "Could not complete request.";
        authSubmitBtn.disabled = false;
        return;
      }

      if (data.access_token && data.user?.id) {
        const session = {
          access_token: data.access_token,
          refresh_token: data.refresh_token || "",
          user_id: data.user.id,
          email: data.user.email || email,
          full_name: data.user.user_metadata?.full_name || fullName,
          first_intention: data.user.user_metadata?.first_intention || selectedIntention
        };
        saveSession(session);
        await upsertLead(session, false);
        authMessage.textContent = "";
      } else {
        authMessage.textContent =
          "Account created! Check your email to confirm, then your download will unlock automatically.";
      }
    } catch (_) {
      authMessage.textContent = "Network error. Please check your internet and try again.";
    } finally {
      authSubmitBtn.disabled = false;
    }
  });

  downloadApkBtn?.addEventListener("click", async () => {
    if (!currentSession) return;
    playDroplet();
    downloadApkBtn.disabled = true;
    downloadMessage.textContent = "Preparing your private download link...";

    try {
      const signUrl = `${cfg.SUPABASE_URL}/storage/v1/object/sign/${cfg.STORAGE_BUCKET}/${cfg.APK_PATH}`;
      const res = await fetch(signUrl, {
        method: "POST",
        headers: {
          apikey: cfg.SUPABASE_PUBLISHABLE_KEY,
          Authorization: `Bearer ${currentSession.access_token}`,
          "Content-Type": "application/json"
        },
        body: JSON.stringify({ expiresIn: 60 })
      });

      const data = await res.json();
      if (!res.ok || !data.signedURL) {
        downloadMessage.textContent =
          data.message || "The installer is not available yet. Please check back shortly.";
        downloadApkBtn.disabled = false;
        return;
      }

      const fullDownloadUrl = data.signedURL.startsWith("http")
        ? data.signedURL
        : `${cfg.SUPABASE_URL}/storage/v1${data.signedURL}`;

      await upsertLead(currentSession, true);

      downloadMessage.textContent = "Your secure download is starting...";
      window.location.href = fullDownloadUrl;
    } catch (_) {
      downloadMessage.textContent = "Could not reach the server. Please try again.";
    } finally {
      downloadApkBtn.disabled = false;
    }
  });

  signOutBtn?.addEventListener("click", async () => {
    playDroplet();
    try {
      if (currentSession?.access_token) {
        await fetch(`${cfg.SUPABASE_URL}/auth/v1/logout`, {
          method: "POST",
          headers: {
            apikey: cfg.SUPABASE_PUBLISHABLE_KEY,
            Authorization: `Bearer ${currentSession.access_token}`
          }
        });
      }
    } catch (_) {
      // Ignore logout network issues
    }
    saveSession(null);
    if (downloadMessage) downloadMessage.textContent = "";
  });

  // --- Immensely Sensitive Touch Aura, Ripples, Tilt & Momentum Whispers ---
  const touchAura = document.getElementById("touchAura");
  const whisperLine = document.getElementById("whisperLine");
  const whispers = [
    "Small shifts outlast loud resolutions.",
    "Start before you feel ready.",
    "Attention is where change begins.",
    "One quiet session reshapes a whole day.",
    "Momentum is built gently, one tap at a time.",
    "Calm focus is your sharpest advantage."
  ];
  let whisperIdx = 0;
  let lastWhisperAt = 0;

  function cycleWhisper() {
    if (!whisperLine) return;
    const now = Date.now();
    if (now - lastWhisperAt < 1800) return;
    lastWhisperAt = now;
    whisperIdx = (whisperIdx + 1) % whispers.length;
    whisperLine.classList.add("switching");
    setTimeout(() => {
      whisperLine.textContent = whispers[whisperIdx];
      whisperLine.classList.remove("switching");
    }, 320);
  }

  function moveAura(x, y) {
    if (!touchAura) return;
    touchAura.style.left = `${x}px`;
    touchAura.style.top = `${y}px`;
    touchAura.classList.add("active");
  }

  function spawnRipple(x, y) {
    const ripple = document.createElement("div");
    ripple.className = "touch-ripple";
    ripple.style.left = `${x}px`;
    ripple.style.top = `${y}px`;
    document.body.appendChild(ripple);
    setTimeout(() => ripple.remove(), 700);
  }

  window.addEventListener("pointermove", (e) => {
    moveAura(e.clientX, e.clientY);
  }, { passive: true });

  window.addEventListener("pointerleave", () => {
    touchAura?.classList.remove("active");
  });

  window.addEventListener("pointerdown", (e) => {
    moveAura(e.clientX, e.clientY);
    spawnRipple(e.clientX, e.clientY);
    if (navigator.vibrate) navigator.vibrate(6);
    cycleWhisper();
  }, { passive: true });

  // Subtle specular reflection & gentle 3D tilt on every glass surface
  document.querySelectorAll(".glass-card, .glass-elevated").forEach((card) => {
    card.addEventListener("pointermove", (e) => {
      const rect = card.getBoundingClientRect();
      const px = e.clientX - rect.left;
      const py = e.clientY - rect.top;
      card.style.setProperty("--mx", `${px}px`);
      card.style.setProperty("--my", `${py}px`);

      const rx = ((py / rect.height) - 0.5) * -4;
      const ry = ((px / rect.width) - 0.5) * 4;
      card.style.transform = `perspective(900px) rotateX(${rx.toFixed(2)}deg) rotateY(${ry.toFixed(2)}deg)`;
      card.classList.add("is-touched");
    }, { passive: true });

    card.addEventListener("pointerleave", () => {
      card.style.transform = "";
      card.classList.remove("is-touched");
    });
  });

  renderAuthState();
})();
