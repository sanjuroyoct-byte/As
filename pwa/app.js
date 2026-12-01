(() => {
  "use strict";

  const DEFAULT_ADMIN_PIN = "1234";
  const STUDENT_PIN = "0000";

  const STORAGE_KEYS = {
    TESTS: "medprep_tests_v1",
    ATTEMPTS: "medprep_attempts_v1",
    DELETED: "medprep_deleted_v1",
    SEEDED: "medprep_seeded_w4_v1",
    SYNC: "medprep_sync_cfg_v1",
    ADMIN_PIN: "medprep_admin_pin_v1"
  };

  const QUICK_SUBJECTS = [
    "ENT",
    "Ophthalmology",
    "PSM",
    "Forensic Medicine",
    "Medicine",
    "Surgery",
    "OBG",
    "Pediatrics",
    "Mixed"
  ];

  const SAMPLE_BULK_TEXT = `1. A 28-year-old female presents with progressive bilateral conductive hearing loss worsening during pregnancy. Otoscopy reveals a reddish blush over the promontory. What is the characteristic audiometric finding?
A) Dip at 4000 Hz (Boiler's notch)
B) Dip in bone conduction at 2000 Hz (Carhart's notch)
C) Low-frequency sensorineural loss
D) High-frequency sloping curve
Ans: B
Exp: Otosclerosis presents with Schwartze sign (flamingo-pink promontory) and a 2000 Hz bone-conduction dip called Carhart's notch.

2. Which stain is classically used to confirm amyloid deposits in tissue biopsy under polarized light microscopy?
A) Periodic acid-Schiff (PAS)
B) Masson trichrome
C) Congo red
D) Prussian blue
Ans: C
Exp: Congo red staining produces apple-green birefringence under polarized light, diagnostic for amyloidosis.`;

  const state = {
    tests: [],
    attempts: [],
    deletedTestIds: [],
    adminPin: DEFAULT_ADMIN_PIN,
    syncConfig: { url: "", autoSync: true, lastSyncedAt: 0 },
    role: null,
    screen: "login", // login | admin | admin_create | admin_preview | student | exam | breakdown
    adminTab: "tests", // tests | scorecards
    studentTab: "assigned", // assigned | results
    pinInput: "",
    pinError: "",
    editingTestId: null,
    draftTest: null,
    previewTestId: null,
    breakdownAttemptId: null,
    breakdownFilter: "all",
    exam: null,
    timerId: null,
    modal: null, // null | "sync" | "palette" | "submit_confirm" | "exit_confirm" | "delete_test" | "edit_question"
    modalData: null,
    syncStatus: { busy: false, msg: "", isError: false },
    deferredInstallPrompt: null,
    isInstalled: window.matchMedia && window.matchMedia("(display-mode: standalone)").matches
  };

  // ==================== UTILITIES ====================
  function esc(str) {
    return String(str ?? "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function uuid() {
    if (window.crypto && crypto.randomUUID) return crypto.randomUUID();
    return "id_" + Date.now() + "_" + Math.random().toString(36).slice(2, 9);
  }

  function formatSeconds(total) {
    const s = Math.max(0, Number(total) || 0);
    const m = Math.floor(s / 60);
    const rem = s % 60;
    return `${String(m).padStart(2, "0")}:${String(rem).padStart(2, "0")}`;
  }

  function formatDurationReadable(total) {
    const s = Math.max(0, Number(total) || 0);
    const m = Math.floor(s / 60);
    const rem = s % 60;
    return m > 0 ? `${m}m ${rem}s` : `${rem}s`;
  }

  function formatTimestamp(ms) {
    if (!ms) return "";
    try {
      return new Date(ms).toLocaleString(undefined, {
        day: "2-digit",
        month: "short",
        hour: "2-digit",
        minute: "2-digit"
      });
    } catch {
      return new Date(ms).toISOString();
    }
  }

  function showToast(msg) {
    const root = document.getElementById("toast-root");
    if (!root) return;
    root.innerHTML = `<div class="toast">${esc(msg)}</div>`;
    clearTimeout(showToast._t);
    showToast._t = setTimeout(() => {
      root.innerHTML = "";
    }, 2600);
  }

  // ==================== LOCAL STORAGE ====================
  function loadLocalState() {
    try {
      const testsRaw = localStorage.getItem(STORAGE_KEYS.TESTS);
      const attemptsRaw = localStorage.getItem(STORAGE_KEYS.ATTEMPTS);
      const deletedRaw = localStorage.getItem(STORAGE_KEYS.DELETED);
      const syncRaw = localStorage.getItem(STORAGE_KEYS.SYNC);
      const seeded = localStorage.getItem(STORAGE_KEYS.SEEDED);
      const savedPin = localStorage.getItem(STORAGE_KEYS.ADMIN_PIN);

      state.tests = testsRaw ? JSON.parse(testsRaw) : [];
      state.attempts = attemptsRaw ? JSON.parse(attemptsRaw) : [];
      state.deletedTestIds = deletedRaw ? JSON.parse(deletedRaw) : [];
      if (savedPin && /^\d{4}$/.test(savedPin) && savedPin !== STUDENT_PIN) {
        state.adminPin = savedPin;
      }
      if (syncRaw) state.syncConfig = { autoSync: true, lastSyncedAt: 0, url: "", ...JSON.parse(syncRaw) };

      if (!seeded && window.MEDPREP_WEEK4_TEST) {
        state.tests.unshift(JSON.parse(JSON.stringify(window.MEDPREP_WEEK4_TEST)));
        localStorage.setItem(STORAGE_KEYS.SEEDED, "true");
        saveLocalData();
      }
    } catch (e) {
      console.error("Storage load failed:", e);
    }
  }

  function saveLocalData() {
    localStorage.setItem(STORAGE_KEYS.TESTS, JSON.stringify(state.tests));
    localStorage.setItem(STORAGE_KEYS.ATTEMPTS, JSON.stringify(state.attempts));
    localStorage.setItem(STORAGE_KEYS.DELETED, JSON.stringify(state.deletedTestIds));
    localStorage.setItem(STORAGE_KEYS.SYNC, JSON.stringify(state.syncConfig));
    localStorage.setItem(STORAGE_KEYS.ADMIN_PIN, state.adminPin);
  }

  // ==================== FIREBASE RTDB SYNC ====================
  function buildRtdbEndpoint(rawUrl) {
    let trimmed = (rawUrl || "").trim();
    if (!trimmed) return "";
    if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
      trimmed = "https://" + trimmed;
    }
    trimmed = trimmed.replace(/\/+$/, "");
    if (trimmed.endsWith(".json")) return trimmed;
    return `${trimmed}/medprep_neetpg.json`;
  }

  async function pullFromCloud(overrideUrl) {
    const url = (overrideUrl || state.syncConfig.url || "").trim();
    const endpoint = buildRtdbEndpoint(url);
    if (!endpoint) throw new Error("Enter a valid Firebase Realtime Database URL.");

    const res = await fetch(endpoint, { method: "GET" });
    if (!res.ok) throw new Error(`HTTP ${res.status}: Check RTDB URL and read/write rules.`);
    const remote = await res.json();
    if (remote && typeof remote === "object") {
      const remoteTests = Array.isArray(remote.tests) ? remote.tests : [];
      const remoteAttempts = Array.isArray(remote.attempts) ? remote.attempts : [];
      const remoteDeleted = Array.isArray(remote.deletedTestIds) ? remote.deletedTestIds : [];

      const deletedSet = new Set([...state.deletedTestIds, ...remoteDeleted]);
      state.deletedTestIds = Array.from(deletedSet);

      const testMap = new Map();
      state.tests.forEach((t) => testMap.set(t.id, t));
      remoteTests.forEach((t) => testMap.set(t.id, t));
      state.tests = Array.from(testMap.values())
        .filter((t) => !deletedSet.has(t.id))
        .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));

      const attMap = new Map();
      state.attempts.forEach((a) => attMap.set(a.id, a));
      remoteAttempts.forEach((a) => attMap.set(a.id, a));
      state.attempts = Array.from(attMap.values())
        .sort((a, b) => (b.submittedAt || 0) - (a.submittedAt || 0));

      if (remote.adminPin && /^\d{4}$/.test(remote.adminPin) && remote.adminPin !== STUDENT_PIN) {
        state.adminPin = remote.adminPin;
      }
    }

    state.syncConfig.lastSyncedAt = Date.now();
    saveLocalData();
  }

  async function pushToCloud(overrideUrl) {
    const url = (overrideUrl || state.syncConfig.url || "").trim();
    const endpoint = buildRtdbEndpoint(url);
    if (!endpoint) throw new Error("Cloud Sync URL is empty.");

    const payload = {
      tests: state.tests,
      attempts: state.attempts,
      deletedTestIds: state.deletedTestIds,
      adminPin: state.adminPin,
      updatedAt: Date.now()
    };

    const res = await fetch(endpoint, {
      method: "PUT",
      headers: { "Content-Type": "application/json; charset=utf-8" },
      body: JSON.stringify(payload)
    });
    if (!res.ok) throw new Error(`Sync push failed (HTTP ${res.status}).`);
    state.syncConfig.lastSyncedAt = Date.now();
    saveLocalData();
  }

  async function maybeAutoSync() {
    if (state.syncConfig.autoSync && state.syncConfig.url.trim()) {
      try {
        await pullFromCloud(state.syncConfig.url);
        await pushToCloud(state.syncConfig.url);
        render();
      } catch (e) {
        console.warn("Auto-sync skipped:", e.message);
      }
    }
  }

  // ==================== BULK QUESTION PARSER ====================
  function parseBulkMcqs(rawInput, defaultSubject) {
    const lines = (rawInput || "").replace(/\r\n/g, "\n").split("\n");
    const qStartRe = /^(?:Q(?:uestion)?\s*\.?\s*)?(\d{1,3})\s*[.):\-]\s+(.+)$/i;
    const optRe = /^\(?([A-Da-d])\s*[.):\-]\s+(.+)$/;
    const ansRe = /^(?:Ans(?:wer)?|Correct(?:\s*Option|\s*Ans(?:wer)?)?|Key)\s*[:=\-]\s*\(?([A-Da-d1-4])\)?.*$/i;
    const expRe = /^(?:Exp(?:lanation)?|Solution|Rationale|Note)\s*[:=\-]\s*(.*)$/i;

    const drafts = [];
    let current = null;

    function commit() {
      if (current && (current.stemLines.length > 0 || Object.keys(current.options).length > 0)) {
        drafts.push(current);
      }
      current = null;
    }

    for (const rawLine of lines) {
      const line = rawLine.trim();
      if (!line) {
        if (
          current &&
          Object.keys(current.options).length === 4 &&
          current.inExplanation &&
          current.explanationLines.length > 0
        ) {
          commit();
        }
        continue;
      }

      const qMatch = line.match(qStartRe);
      if (qMatch) {
        if (!current || Object.keys(current.options).length > 0 || current.correctIndex !== null || current.inExplanation) {
          commit();
          current = { stemLines: [qMatch[2].trim()], options: {}, correctIndex: null, explanationLines: [], inExplanation: false };
          continue;
        }
      }

      const optMatch = line.match(optRe);
      if (optMatch) {
        if (!current) current = { stemLines: [], options: {}, correctIndex: null, explanationLines: [], inExplanation: false };
        const letter = optMatch[1].toUpperCase();
        const text = optMatch[2].trim();
        if (letter === "A" && current.options["A"] && Object.keys(current.options).length >= 2) {
          commit();
          current = { stemLines: [], options: { [letter]: text }, correctIndex: null, explanationLines: [], inExplanation: false };
        } else {
          current.inExplanation = false;
          current.options[letter] = text;
        }
        continue;
      }

      const ansMatch = line.match(ansRe);
      if (ansMatch) {
        if (!current) current = { stemLines: [], options: {}, correctIndex: null, explanationLines: [], inExplanation: false };
        current.inExplanation = false;
        const tok = ansMatch[1].toUpperCase();
        current.correctIndex = { A: 0, "1": 0, B: 1, "2": 1, C: 2, "3": 2, D: 3, "4": 3 }[tok] ?? null;
        continue;
      }

      const expMatch = line.match(expRe);
      if (expMatch) {
        if (!current) current = { stemLines: [], options: {}, correctIndex: null, explanationLines: [], inExplanation: false };
        current.inExplanation = true;
        if (expMatch[1].trim()) current.explanationLines.push(expMatch[1].trim());
        continue;
      }

      if (!current) {
        current = { stemLines: [line], options: {}, correctIndex: null, explanationLines: [], inExplanation: false };
      } else if (current.inExplanation) {
        current.explanationLines.push(line);
      } else if (Object.keys(current.options).length === 0) {
        current.stemLines.push(line);
      } else if (Object.keys(current.options).length === 4 && current.correctIndex !== null) {
        commit();
        current = { stemLines: [line], options: {}, correctIndex: null, explanationLines: [], inExplanation: false };
      } else {
        const keys = Object.keys(current.options);
        const lastKey = keys[keys.length - 1];
        if (lastKey) current.options[lastKey] += " " + line;
        else current.stemLines.push(line);
      }
    }
    commit();

    const questions = [];
    const warnings = [];
    drafts.forEach((d, idx) => {
      const qNum = idx + 1;
      const stem = d.stemLines.join(" ").trim();
      const opts = [d.options.A, d.options.B, d.options.C, d.options.D].map((o) => (o || "").trim());
      if (!stem) {
        warnings.push(`Item ${qNum} skipped: missing stem.`);
        return;
      }
      if (opts.some((o) => !o)) {
        warnings.push(`Q${qNum} skipped: requires all 4 options A–D.`);
        return;
      }
      let correctIndex = d.correctIndex;
      if (correctIndex === null) {
        correctIndex = 0;
        warnings.push(`Q${qNum}: 'Ans:' not specified — defaulted to A.`);
      }
      questions.push({
        id: uuid(),
        stem,
        options: opts,
        correctIndex,
        explanation: d.explanationLines.join(" ").trim(),
        subject: (defaultSubject || "").trim()
      });
    });

    return { questions, warnings };
  }

  // ==================== EXAM TIMER & SCORING ====================
  function startExam(test) {
    stopTimer();
    const totalSeconds = Math.max(1, Number(test.durationMinutes) || 60) * 60;
    state.exam = {
      test,
      currentIndex: 0,
      answers: {},
      marked: new Set(),
      visited: new Set([0]),
      remainingSeconds: totalSeconds,
      totalSeconds
    };
    state.screen = "exam";
    state.modal = null;

    state.timerId = setInterval(() => {
      if (!state.exam) return stopTimer();
      if (state.exam.remainingSeconds <= 1) {
        state.exam.remainingSeconds = 0;
        submitExam();
      } else {
        state.exam.remainingSeconds -= 1;
        const timerEl = document.getElementById("exam-timer-text");
        const pillEl = document.getElementById("exam-timer-pill");
        if (timerEl) timerEl.textContent = formatSeconds(state.exam.remainingSeconds);
        if (pillEl) {
          pillEl.className = "timer-pill" +
            (state.exam.remainingSeconds <= 60 ? " danger" : state.exam.remainingSeconds <= 300 ? " warn" : "");
        }
      }
    }, 1000);

    render();
  }

  function stopTimer() {
    if (state.timerId) {
      clearInterval(state.timerId);
      state.timerId = null;
    }
  }

  function submitExam() {
    const exam = state.exam;
    if (!exam) return;
    stopTimer();

    let correct = 0;
    let incorrect = 0;
    let unattempted = 0;

    exam.test.questions.forEach((q) => {
      const chosen = exam.answers[q.id];
      if (chosen === undefined || chosen === null) unattempted++;
      else if (chosen === q.correctIndex) correct++;
      else incorrect++;
    });

    const score = correct * 4 - incorrect;
    const maxScore = exam.test.questions.length * 4;
    const timeSpentSeconds = Math.max(0, exam.totalSeconds - exam.remainingSeconds);

    const attempt = {
      id: uuid(),
      testId: exam.test.id,
      testTitle: exam.test.title,
      subjectTag: exam.test.subjectTag,
      submittedAt: Date.now(),
      timeSpentSeconds,
      totalQuestions: exam.test.questions.length,
      correctCount: correct,
      incorrectCount: incorrect,
      unattemptedCount: unattempted,
      score,
      maxScore,
      answers: { ...exam.answers },
      markedForReview: Array.from(exam.marked),
      questionsSnapshot: exam.test.questions
    };

    state.attempts.unshift(attempt);
    saveLocalData();
    maybeAutoSync();

    state.exam = null;
    state.modal = null;
    state.breakdownAttemptId = attempt.id;
    state.breakdownFilter = "all";
    state.screen = "breakdown";
    render();
  }

  // ==================== RENDERING ====================
  function syncPillHtml() {
    const connected = Boolean(state.syncConfig.url && state.syncConfig.url.trim());
    return `<button class="sync-pill ${connected ? "connected" : ""}" data-action="open-sync">
      <span>${connected ? "☁️ Cloud Sync" : "💾 Local Only"}</span>
    </button>`;
  }

  function installBannerHtml() {
    if (state.isInstalled) return "";
    if (state.deferredInstallPrompt) {
      return `<div class="install-banner" style="margin-bottom:14px;">
        <div>
          <strong style="font-size:13px;">Install MedPrep on Android</strong>
          <div style="font-size:12px; opacity:0.85;">Add to Home screen for offline CBT access</div>
        </div>
        <button class="btn btn-primary btn-sm" data-action="trigger-install">Install App</button>
      </div>`;
    }
    return "";
  }

  function renderLogin() {
    const dots = [0, 1, 2, 3].map((idx) => {
      const filled = idx < state.pinInput.length;
      const err = Boolean(state.pinError);
      return `<div class="pin-dot-box ${filled ? "filled" : ""} ${err ? "error" : ""}">${filled ? "" : "•"}</div>`;
    }).join("");

    return `
      <div class="topbar">
        <div class="topbar-inner">
          <div class="topbar-left">
            <img src="./icons/icon-192.png" alt="MedPrep Logo" width="34" height="34" style="border-radius:10px;" />
            <div>
              <h1 class="topbar-title">MedPrep NEET-PG</h1>
              <p class="topbar-sub">Mobile CBT Platform</p>
            </div>
          </div>
          <div class="topbar-actions">
            ${syncPillHtml()}
          </div>
        </div>
      </div>

      <div class="container container-narrow">
        ${installBannerHtml()}
        <div class="hero-banner">
          <span class="hero-badge">CBT EXAM & PREP SUITE</span>
          <h2 class="hero-title">Dual-Role Access Portal</h2>
          <p class="hero-sub">Enter your 4-digit PIN to launch Admin or Student mode</p>
        </div>

        <div class="role-grid">
          <div class="role-card">
            <p class="role-card-title">Admin Portal</p>
            <p class="role-card-sub">Create & review</p>
            <span class="mono" style="font-size:12px; color:var(--primary); font-weight:700;">Private PIN</span>
          </div>
          <div class="role-card">
            <p class="role-card-title">Student Portal</p>
            <p class="role-card-sub">Take CBT tests</p>
            <span class="mono" style="font-size:12px; color:var(--primary); font-weight:700;">PIN 0000</span>
          </div>
        </div>

        <div style="text-align:center; font-size:11px; font-weight:700; letter-spacing:1px; color:var(--on-surface-muted);">
          ENTER 4-DIGIT ACCESS PIN
        </div>

        <div class="pin-dots">${dots}</div>
        ${state.pinError ? `<div class="error-text" style="text-align:center; margin-bottom:8px;">${esc(state.pinError)}</div>` : ""}

        <div class="keypad">
          ${[1, 2, 3, 4, 5, 6, 7, 8, 9].map((d) => `<button class="key-btn" data-action="pin-digit" data-digit="${d}">${d}</button>`).join("")}
          <button class="key-btn alt" data-action="pin-clear">Clear</button>
          <button class="key-btn" data-action="pin-digit" data-digit="0">0</button>
          <button class="key-btn alt" data-action="pin-back">⌫</button>
        </div>
      </div>
    `;
  }

  function renderAdmin() {
    const assignedCount = state.tests.filter((t) => t.isAssigned).length;
    const hasWeek4 = state.tests.some((t) => t.id === "neet_pg_cumulative_week_4");

    let bodyHtml = "";
    if (state.adminTab === "tests") {
      bodyHtml = `
        <div class="stats-row">
          <div class="stat-card"><div class="stat-val">${state.tests.length}</div><div class="stat-lbl">Total Tests</div></div>
          <div class="stat-card"><div class="stat-val">${assignedCount}</div><div class="stat-lbl">Assigned</div></div>
          <div class="stat-card"><div class="stat-val">${state.attempts.length}</div><div class="stat-lbl">Submissions</div></div>
        </div>

        ${!hasWeek4 ? `
          <div class="card row-between" style="background:var(--secondary-container); margin-bottom:12px;">
            <span style="font-size:13px; color:var(--on-secondary-container);">Week 4 (50-MCQ) test removed</span>
            <button class="btn btn-primary btn-sm" data-action="restore-week4">Restore</button>
          </div>
        ` : ""}

        <div class="stack-md">
          ${state.tests.length === 0 ? `
            <div class="card" style="text-align:center; padding:28px;">
              <strong>No MCQ tests yet</strong>
              <p class="muted">Tap + Create Test to build an exam or bulk-paste MCQs.</p>
            </div>
          ` : state.tests.map((t) => `
            <div class="card stack-sm">
              <div class="row-between" style="align-items:flex-start;">
                <div style="flex:1; min-width:0;">
                  <div class="row-gap" style="flex-wrap:wrap; margin-bottom:6px;">
                    <span class="chip chip-subject">${esc(t.subjectTag)}</span>
                    <span class="chip ${t.isAssigned ? "chip-assigned" : "chip-draft"}">${t.isAssigned ? "Assigned" : "Draft"}</span>
                  </div>
                  <strong style="font-family:var(--font-display); font-size:16px;">${esc(t.title)}</strong>
                </div>
                <label class="switch" title="Assign to Student">
                  <input type="checkbox" ${t.isAssigned ? "checked" : ""} data-action="toggle-assign" data-id="${esc(t.id)}" />
                  <span class="slider"></span>
                </label>
              </div>
              <div class="muted">${t.questions.length} MCQs • ${t.durationMinutes} mins • +4 / -1</div>
              <div class="row-gap">
                <button class="btn btn-outline btn-sm" style="flex:1;" data-action="preview-test" data-id="${esc(t.id)}">View Key</button>
                <button class="btn btn-outline btn-sm" style="flex:1;" data-action="edit-test" data-id="${esc(t.id)}">Edit</button>
                <button class="icon-btn" style="color:var(--crimson);" data-action="ask-delete-test" data-id="${esc(t.id)}" aria-label="Delete test">🗑</button>
              </div>
            </div>
          `).join("")}
        </div>
        <button class="fab" data-action="new-test">＋ Create Test</button>
      `;
    } else {
      bodyHtml = `
        <div class="stack-md">
          ${state.attempts.length === 0 ? `
            <div class="card" style="text-align:center; padding:28px;">
              <strong>No Student Submissions Yet</strong>
              <p class="muted">Completed student attempts and question-by-question breakdowns will appear here.</p>
            </div>
          ` : state.attempts.map((a) => renderAttemptCardHtml(a)).join("")}
        </div>
      `;
    }

    return `
      <div class="topbar">
        <div class="topbar-inner">
          <div class="topbar-left">
            <div>
              <h1 class="topbar-title">Admin Portal</h1>
              <p class="topbar-sub">Manage tests & student scorecards</p>
            </div>
          </div>
          <div class="topbar-actions">
            ${syncPillHtml()}
            <button class="icon-btn" data-action="open-change-pin" aria-label="Change Admin PIN" title="Change Admin PIN">🔑</button>
            <button class="icon-btn" data-action="logout" aria-label="Logout">⎋</button>
          </div>
        </div>
      </div>

      <div class="container">${bodyHtml}</div>

      <div class="bottom-nav">
        <div class="bottom-nav-inner">
          <button class="nav-item ${state.adminTab === "tests" ? "active" : ""}" data-action="admin-tab" data-tab="tests">
            <span>📋</span><span>Tests (${state.tests.length})</span>
          </button>
          <button class="nav-item ${state.adminTab === "scorecards" ? "active" : ""}" data-action="admin-tab" data-tab="scorecards">
            <span>📊</span><span>Scorecards (${state.attempts.length})</span>
          </button>
        </div>
      </div>
    `;
  }

  function renderAdminCreate() {
    const d = state.draftTest;
    const canSave = d.title.trim().length > 0 && d.questions.length > 0;

    return `
      <div class="topbar">
        <div class="topbar-inner">
          <div class="topbar-left">
            <button class="icon-btn" data-action="back-admin" aria-label="Back">←</button>
            <h1 class="topbar-title">${state.editingTestId ? "Edit MCQ Test" : "Create MCQ Test"}</h1>
          </div>
        </div>
      </div>

      <div class="container">
        <div class="card stack-sm" style="margin-bottom:14px;">
          <strong style="font-family:var(--font-display);">Test Details</strong>
          <div class="field">
            <label for="draft-title">Test Title *</label>
            <input id="draft-title" class="input" value="${esc(d.title)}" placeholder="e.g., ENT & Ophthal Grand Revision" data-bind="title" />
          </div>
          <div style="display:grid; grid-template-columns: 1.5fr 1fr; gap:10px;">
            <div class="field">
              <label for="draft-subject">Subject Tag</label>
              <input id="draft-subject" class="input" value="${esc(d.subjectTag)}" data-bind="subjectTag" />
            </div>
            <div class="field">
              <label for="draft-duration">Timer (min)</label>
              <input id="draft-duration" class="input" type="number" min="5" max="300" value="${esc(d.durationMinutes)}" data-bind="durationMinutes" />
            </div>
          </div>
          <div class="chip-scroll">
            ${QUICK_SUBJECTS.map((tag) => `
              <button class="filter-chip ${d.subjectTag.toLowerCase() === tag.toLowerCase() ? "active" : ""}" data-action="pick-subject" data-tag="${esc(tag)}">${esc(tag)}</button>
            `).join("")}
          </div>
          <div class="switch-row">
            <div>
              <strong style="font-size:14px;">Assign to Student Immediately</strong>
              <div class="muted">Visible in Student Portal when enabled</div>
            </div>
            <label class="switch">
              <input type="checkbox" ${d.isAssigned ? "checked" : ""} data-action="draft-assign-toggle" />
              <span class="slider"></span>
            </label>
          </div>
        </div>

        <div class="card stack-sm" style="margin-bottom:14px;">
          <div class="row-between">
            <div>
              <strong style="font-family:var(--font-display);">Bulk Question Paste Parser</strong>
              <div class="muted">Stem + options A–D + optional Ans: and Exp:</div>
            </div>
            <button class="btn btn-ghost btn-sm" data-action="load-sample">Load Sample</button>
          </div>

          <textarea id="bulk-textarea" class="textarea" placeholder="1. Question stem...\nA) Option 1\nB) Option 2\nC) Option 3\nD) Option 4\nAns: B\nExp: Clinical explanation...">${esc(d.bulkInput)}</textarea>

          <div class="row-gap">
            <button class="btn btn-primary" style="flex:1;" data-action="parse-bulk">✨ Parse & Append</button>
            <button class="btn btn-outline" data-action="add-single-q">＋ 1 MCQ</button>
          </div>

          ${d.parserMsg ? `<div class="chip chip-assigned" style="padding:10px 12px; display:block;">${esc(d.parserMsg)}</div>` : ""}
          ${d.warnings.length > 0 ? `
            <div style="background:var(--amber-container); color:var(--on-amber-container); padding:10px 12px; border-radius:10px; font-size:12px;">
              ${d.warnings.map((w) => `<div>• ${esc(w)}</div>`).join("")}
            </div>
          ` : ""}
        </div>

        <h3 style="font-family:var(--font-display); font-size:16px; margin:8px 0 10px;">Questions (${d.questions.length})</h3>
        <div class="stack-sm">
          ${d.questions.map((q, idx) => `
            <div class="card stack-sm">
              <div class="row-between">
                <span class="mono" style="color:var(--primary); font-weight:700; font-size:13px;">Q${idx + 1} • Ans: ${String.fromCharCode(65 + q.correctIndex)}</span>
                <div class="row-gap">
                  <button class="btn btn-outline btn-sm" data-action="edit-draft-q" data-idx="${idx}">Edit</button>
                  <button class="btn btn-outline btn-sm" style="color:var(--crimson);" data-action="remove-draft-q" data-idx="${idx}">Remove</button>
                </div>
              </div>
              <div style="font-size:14px; font-weight:600;">${esc(q.stem)}</div>
              <div class="stack-sm" style="gap:4px;">
                ${q.options.map((o, oi) => `
                  <div style="font-size:13px; color:${oi === q.correctIndex ? "var(--mint)" : "var(--on-surface-muted)"}; font-weight:${oi === q.correctIndex ? "700" : "400"};">
                    ${String.fromCharCode(65 + oi)}) ${esc(o)}
                  </div>
                `).join("")}
              </div>
              ${q.explanation ? `<div class="muted">Exp: ${esc(q.explanation)}</div>` : ""}
            </div>
          `).join("")}
        </div>
      </div>

      <div class="bottom-nav">
        <div class="bottom-nav-inner row-between" style="padding:4px 4px;">
          <div>
            <strong style="font-size:14px;">${d.questions.length} MCQs ready</strong>
            <div class="muted">${d.durationMinutes}m • ${d.isAssigned ? "Assigned" : "Draft"}</div>
          </div>
          <button class="btn btn-primary" ${canSave ? "" : "disabled"} data-action="save-draft-test">✓ Save Test</button>
        </div>
      </div>
    `;
  }

  function renderAdminPreview() {
    const test = state.tests.find((t) => t.id === state.previewTestId);
    return `
      <div class="topbar">
        <div class="topbar-inner">
          <div class="topbar-left">
            <button class="icon-btn" data-action="back-admin" aria-label="Back">←</button>
            <div>
              <h1 class="topbar-title">${esc(test ? test.title : "Test Preview")}</h1>
              <p class="topbar-sub">${test ? `${test.questions.length} MCQs • ${test.durationMinutes} mins` : ""}</p>
            </div>
          </div>
        </div>
      </div>
      <div class="container stack-md">
        ${!test ? `<div class="card">Test not found.</div>` : test.questions.map((q, idx) => `
          <div class="card stack-sm">
            <div class="row-between">
              <span class="mono" style="font-weight:700; color:var(--primary);">Question ${idx + 1}</span>
              ${q.subject ? `<span class="chip chip-subject">${esc(q.subject)}</span>` : ""}
            </div>
            <div style="font-size:14px; font-weight:600;">${esc(q.stem)}</div>
            <div>
              ${q.options.map((o, oi) => `
                <div class="option-card ${oi === q.correctIndex ? "correct" : ""}" style="cursor:default; margin-bottom:6px; padding:10px 12px; min-height:40px;">
                  <span>${String.fromCharCode(65 + oi)}) ${esc(o)}</span>
                </div>
              `).join("")}
            </div>
            ${q.explanation ? `<div class="explanation-box"><strong>Explanation:</strong> ${esc(q.explanation)}</div>` : ""}
          </div>
        `).join("")}
      </div>
    `;
  }

  function renderAttemptCardHtml(a) {
    const acc = a.correctCount + a.incorrectCount === 0
      ? 0
      : Math.round((a.correctCount * 100) / (a.correctCount + a.incorrectCount));
    return `
      <div class="card stack-sm" style="cursor:pointer;" data-action="open-breakdown" data-id="${esc(a.id)}">
        <div class="row-between" style="align-items:flex-start;">
          <div style="flex:1;">
            <span class="chip chip-subject" style="margin-bottom:6px;">${esc(a.subjectTag)}</span>
            <div style="font-family:var(--font-display); font-weight:700; font-size:16px;">${esc(a.testTitle)}</div>
            <div class="muted">${formatTimestamp(a.submittedAt)} • ${formatDurationReadable(a.timeSpentSeconds)}</div>
          </div>
          <div style="background:var(--primary-container); color:var(--on-primary-container); padding:8px 12px; border-radius:12px; text-align:right;">
            <div class="mono" style="font-weight:700; font-size:16px;">${a.score}/${a.maxScore}</div>
            <div style="font-size:11px;">${acc}% acc</div>
          </div>
        </div>
        <div class="row-gap" style="font-size:12px; font-weight:600;">
          <span style="color:var(--mint);">Correct: ${a.correctCount} (+${a.correctCount * 4})</span>
          <span style="color:var(--crimson);">Wrong: ${a.incorrectCount} (-${a.incorrectCount})</span>
          <span style="color:var(--on-surface-muted);">Skipped: ${a.unattemptedCount}</span>
        </div>
      </div>
    `;
  }

  function renderStudent() {
    const assigned = state.tests.filter((t) => t.isAssigned);
    const best = state.attempts.reduce((acc, a) => (!acc || a.score > acc.score ? a : acc), null);

    let bodyHtml = "";
    if (state.studentTab === "assigned") {
      bodyHtml = `
        ${installBannerHtml()}
        <div class="hero-banner" style="margin-bottom:14px;">
          <h2 class="hero-title">NEET-PG Exam Mode</h2>
          <p class="hero-sub">Marking scheme: +4 correct • -1 incorrect • 0 skipped</p>
          ${best ? `<div style="margin-top:8px;"><span class="hero-badge" style="margin:0;">🏆 Best: ${best.score}/${best.maxScore}</span></div>` : ""}
        </div>

        <div class="stack-md">
          ${assigned.length === 0 ? `
            <div class="card" style="text-align:center; padding:28px;">
              <strong>No Assigned Tests</strong>
              <p class="muted">Ask Admin to assign a test or tap Cloud Sync to pull updates.</p>
            </div>
          ` : assigned.map((t) => {
            const latest = state.attempts.find((a) => a.testId === t.id);
            return `
              <div class="card stack-sm">
                <div class="row-between">
                  <span class="chip chip-subject">${esc(t.subjectTag)}</span>
                  ${latest ? `<span class="chip chip-assigned">Last: ${latest.score}/${latest.maxScore}</span>` : ""}
                </div>
                <strong style="font-family:var(--font-display); font-size:17px;">${esc(t.title)}</strong>
                <div class="muted">📝 ${t.questions.length} Questions &nbsp;•&nbsp; ⏱ ${t.durationMinutes} Minutes</div>
                <button class="btn btn-primary btn-block" data-action="start-exam" data-id="${esc(t.id)}">
                  ▶ ${latest ? "Retake CBT Exam" : "Start CBT Exam"}
                </button>
              </div>
            `;
          }).join("")}
        </div>
      `;
    } else {
      bodyHtml = `
        <div class="stack-md">
          ${state.attempts.length === 0 ? `
            <div class="card" style="text-align:center; padding:28px;">
              <strong>No Completed Tests Yet</strong>
              <p class="muted">Take an assigned test to see your +4/-1 score and clinical explanations.</p>
            </div>
          ` : state.attempts.map((a) => renderAttemptCardHtml(a)).join("")}
        </div>
      `;
    }

    return `
      <div class="topbar">
        <div class="topbar-inner">
          <div class="topbar-left">
            <div>
              <h1 class="topbar-title">Student Portal</h1>
              <p class="topbar-sub">NEET-PG CBT Practice</p>
            </div>
          </div>
          <div class="topbar-actions">
            ${syncPillHtml()}
            <button class="icon-btn" data-action="logout" aria-label="Logout">⎋</button>
          </div>
        </div>
      </div>

      <div class="container">${bodyHtml}</div>

      <div class="bottom-nav">
        <div class="bottom-nav-inner">
          <button class="nav-item ${state.studentTab === "assigned" ? "active" : ""}" data-action="student-tab" data-tab="assigned">
            <span>📋</span><span>Assigned (${assigned.length})</span>
          </button>
          <button class="nav-item ${state.studentTab === "results" ? "active" : ""}" data-action="student-tab" data-tab="results">
            <span>📈</span><span>My Results (${state.attempts.length})</span>
          </button>
        </div>
      </div>
    `;
  }

  function renderExam() {
    const exam = state.exam;
    if (!exam) return "";
    const q = exam.test.questions[exam.currentIndex];
    const total = exam.test.questions.length;
    const chosen = exam.answers[q.id];
    const isMarked = exam.marked.has(q.id);
    const answeredCount = Object.keys(exam.answers).length;
    const isLast = exam.currentIndex >= total - 1;
    const timerCls = exam.remainingSeconds <= 60 ? "danger" : exam.remainingSeconds <= 300 ? "warn" : "";

    return `
      <div class="topbar">
        <div class="topbar-inner" style="flex-direction:column; align-items:stretch; gap:8px;">
          <div class="row-between">
            <div style="font-weight:700; font-size:14px; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; flex:1;">
              ${esc(exam.test.title)}
            </div>
            <div class="row-gap">
              <div id="exam-timer-pill" class="timer-pill ${timerCls}">
                <span>⏱</span><span id="exam-timer-text">${formatSeconds(exam.remainingSeconds)}</span>
              </div>
              <button class="btn btn-primary btn-sm" data-action="ask-submit-exam">Submit</button>
            </div>
          </div>
          <div class="row-between">
            <div class="row-gap">
              <span class="mono" style="font-weight:700; font-size:14px; color:var(--primary);">Q ${exam.currentIndex + 1}/${total}</span>
              <span class="chip chip-subject">${esc(q.subject || exam.test.subjectTag)}</span>
            </div>
            <div class="row-gap">
              <button class="btn btn-ghost btn-sm" data-action="ask-exit-exam" style="min-height:30px; padding:2px 8px;">Exit</button>
              <span class="mono muted" style="font-size:11px;">+4 / -1</span>
            </div>
          </div>
        </div>
      </div>

      <div class="container">
        <div class="card stack-sm" style="margin-bottom:14px;">
          ${isMarked ? `<div><span class="chip chip-review">🔖 Marked for Review</span></div>` : ""}
          <div style="font-size:16px; line-height:1.5; font-weight:500;">${esc(q.stem)}</div>
        </div>

        <div>
          ${q.options.map((opt, idx) => `
            <button class="option-card ${chosen === idx ? "selected" : ""}" data-action="select-option" data-idx="${idx}">
              <span class="option-badge">${String.fromCharCode(65 + idx)}</span>
              <span style="flex:1;">${esc(opt)}</span>
            </button>
          `).join("")}
        </div>

        <div class="row-gap" style="margin-top:8px;">
          <button class="btn btn-outline" style="flex:1; ${isMarked ? "background:var(--violet-container); color:var(--on-violet-container); border-color:var(--violet);" : "color:var(--violet);"}" data-action="toggle-mark">
            ${isMarked ? "🔖 Marked" : "🏷 Mark for Review"}
          </button>
          <button class="btn btn-outline" style="flex:1;" ${chosen === undefined ? "disabled" : ""} data-action="clear-response">
            ⌫ Clear Response
          </button>
        </div>
      </div>

      <div class="bottom-nav">
        <div class="bottom-nav-inner">
          <button class="btn btn-outline" style="flex:1;" ${exam.currentIndex === 0 ? "disabled" : ""} data-action="prev-q">← Prev</button>
          <button class="btn btn-outline" style="flex:1;" data-action="open-palette">⊞ ${answeredCount}/${total}</button>
          <button class="btn btn-primary" style="flex:1.3;" data-action="${isLast ? "ask-submit-exam" : "next-q"}">
            ${isLast ? "✓ Finish" : "Save & Next →"}
          </button>
        </div>
      </div>
    `;
  }

  function renderBreakdown() {
    const a = state.attempts.find((item) => item.id === state.breakdownAttemptId);
    if (!a) {
      return `
        <div class="topbar"><div class="topbar-inner"><button class="icon-btn" data-action="back-home">←</button><h1 class="topbar-title">Scorecard</h1></div></div>
        <div class="container"><div class="card">Scorecard not found.</div></div>
      `;
    }

    const markedSet = new Set(a.markedForReview || []);
    const acc = a.correctCount + a.incorrectCount === 0
      ? 0
      : Math.round((a.correctCount * 100) / (a.correctCount + a.incorrectCount));

    const filtered = a.questionsSnapshot
      .map((q, idx) => ({ q, idx }))
      .filter(({ q }) => {
        const chosen = a.answers[q.id];
        if (state.breakdownFilter === "correct") return chosen === q.correctIndex;
        if (state.breakdownFilter === "incorrect") return chosen !== undefined && chosen !== q.correctIndex;
        if (state.breakdownFilter === "skipped") return chosen === undefined;
        if (state.breakdownFilter === "marked") return markedSet.has(q.id);
        return true;
      });

    return `
      <div class="topbar">
        <div class="topbar-inner">
          <div class="topbar-left">
            <button class="icon-btn" data-action="back-home" aria-label="Back">←</button>
            <div style="min-width:0;">
              <h1 class="topbar-title">Scorecard & Key</h1>
              <p class="topbar-sub" style="white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${esc(a.testTitle)}</p>
            </div>
          </div>
        </div>
      </div>

      <div class="container">
        <div class="hero-banner stack-sm" style="margin-bottom:14px;">
          <div class="row-between">
            <div>
              <div style="font-size:11px; opacity:0.85; font-weight:700;">NET NEET-PG SCORE</div>
              <div class="mono" style="font-size:32px; font-weight:700;">${a.score} / ${a.maxScore}</div>
            </div>
            <div style="background:rgba(255,255,255,0.18); padding:8px 14px; border-radius:14px; text-align:right;">
              <div class="mono" style="font-size:20px; font-weight:700;">${acc}%</div>
              <div style="font-size:11px; opacity:0.9;">Accuracy</div>
            </div>
          </div>
          <div style="font-size:12px; opacity:0.9;">Submitted ${formatTimestamp(a.submittedAt)} • Time: ${formatDurationReadable(a.timeSpentSeconds)}</div>
          <div class="stats-row" style="margin:4px 0 0;">
            <div style="background:rgba(255,255,255,0.16); padding:8px 10px; border-radius:12px;">
              <div style="font-size:11px; opacity:0.85;">Correct (+4)</div>
              <div class="mono" style="font-weight:700;">${a.correctCount} (+${a.correctCount * 4})</div>
            </div>
            <div style="background:rgba(255,255,255,0.16); padding:8px 10px; border-radius:12px;">
              <div style="font-size:11px; opacity:0.85;">Wrong (-1)</div>
              <div class="mono" style="font-weight:700;">${a.incorrectCount} (-${a.incorrectCount})</div>
            </div>
            <div style="background:rgba(255,255,255,0.16); padding:8px 10px; border-radius:12px;">
              <div style="font-size:11px; opacity:0.85;">Skipped (0)</div>
              <div class="mono" style="font-weight:700;">${a.unattemptedCount}</div>
            </div>
          </div>
        </div>

        <div class="chip-scroll">
          ${[
            ["all", `All (${a.totalQuestions})`],
            ["incorrect", `Incorrect (${a.incorrectCount})`],
            ["correct", `Correct (${a.correctCount})`],
            ["skipped", `Skipped (${a.unattemptedCount})`],
            ["marked", `Marked (${markedSet.size})`]
          ].map(([key, label]) => `
            <button class="filter-chip ${state.breakdownFilter === key ? "active" : ""}" data-action="breakdown-filter" data-filter="${key}">${label}</button>
          `).join("")}
        </div>

        <div class="stack-md">
          ${filtered.length === 0 ? `<div class="card muted">No questions match this filter.</div>` : filtered.map(({ q, idx }) => {
            const chosen = a.answers[q.id];
            const isCorrect = chosen === q.correctIndex;
            const isWrong = chosen !== undefined && chosen !== q.correctIndex;
            const chipCls = isCorrect ? "chip-assigned" : isWrong ? "chip-wrong" : "chip-draft";
            const chipTxt = isCorrect ? "+4 Correct" : isWrong ? "-1 Incorrect" : "0 Unattempted";

            return `
              <div class="card stack-sm">
                <div class="row-between">
                  <div class="row-gap" style="flex-wrap:wrap;">
                    <span class="mono" style="font-weight:700; color:var(--primary);">Q${idx + 1}</span>
                    ${q.subject ? `<span class="chip chip-subject">${esc(q.subject)}</span>` : ""}
                    ${markedSet.has(q.id) ? `<span class="chip chip-review">Marked</span>` : ""}
                  </div>
                  <span class="chip ${chipCls} mono">${chipTxt}</span>
                </div>
                <div style="font-size:14px; font-weight:600;">${esc(q.stem)}</div>
                <div>
                  ${q.options.map((o, oi) => {
                    const cls = oi === q.correctIndex ? "correct" : oi === chosen ? "wrong" : "";
                    const mark = oi === q.correctIndex ? "✓" : oi === chosen ? "✕" : "";
                    return `
                      <div class="option-card ${cls}" style="cursor:default; margin-bottom:6px; padding:10px 12px; min-height:42px;">
                        <span style="flex:1;">${String.fromCharCode(65 + oi)}) ${esc(o)}</span>
                        ${mark ? `<strong>${mark}</strong>` : ""}
                      </div>
                    `;
                  }).join("")}
                </div>
                ${q.explanation ? `<div class="explanation-box"><strong>Clinical Explanation:</strong><br/>${esc(q.explanation)}</div>` : ""}
              </div>
            `;
          }).join("")}
        </div>
      </div>
    `;
  }

  function renderModal() {
    const root = document.getElementById("modal-root");
    if (!root) return;
    if (!state.modal) {
      root.innerHTML = "";
      return;
    }

    if (state.modal === "sync") {
      const cfg = state.syncConfig;
      const st = state.syncStatus;
      root.innerHTML = `
        <div class="modal-backdrop" data-action="close-modal-backdrop">
          <div class="modal-sheet stack-sm">
            <div class="row-between">
              <div>
                <h2 style="font-family:var(--font-display); font-size:18px; margin:0;">Firebase Cloud Sync</h2>
                <div class="muted">Optional Realtime Database URL</div>
              </div>
              <button class="icon-btn" data-action="close-modal" aria-label="Close">✕</button>
            </div>
            <p class="muted" style="margin:0;">
              By default, MedPrep saves all tests and scorecards in browser localStorage. Paste the same Firebase Realtime Database URL on both phones to sync tests and results across devices.
            </p>
            <div class="field" style="margin:0;">
              <label for="rtdb-url-input">Firebase RTDB URL</label>
              <input id="rtdb-url-input" class="input" placeholder="https://your-app-default-rtdb.firebaseio.com" value="${esc(cfg.url)}" />
            </div>
            <div class="switch-row">
              <div>
                <strong style="font-size:14px;">Auto-Sync on Changes</strong>
                <div class="muted">Sync when saving tests or submitting exams</div>
              </div>
              <label class="switch">
                <input id="rtdb-auto-toggle" type="checkbox" ${cfg.autoSync ? "checked" : ""} />
                <span class="slider"></span>
              </label>
            </div>
            ${cfg.lastSyncedAt ? `<div class="muted">Last synced: ${formatTimestamp(cfg.lastSyncedAt)}</div>` : ""}
            ${st.msg ? `<div class="chip ${st.isError ? "chip-wrong" : "chip-assigned"}" style="padding:10px 12px; display:block;">${esc(st.msg)}</div>` : ""}
            <button class="btn btn-primary btn-block" ${st.busy ? "disabled" : ""} data-action="sync-connect">
              ${st.busy ? "Syncing..." : "Connect & Sync Now"}
            </button>
            ${cfg.url ? `
              <div class="row-gap">
                <button class="btn btn-outline" style="flex:1;" ${st.busy ? "disabled" : ""} data-action="sync-pull">⬇ Pull</button>
                <button class="btn btn-outline" style="flex:1;" ${st.busy ? "disabled" : ""} data-action="sync-push">⬆ Push</button>
              </div>
              <button class="btn btn-ghost" style="color:var(--crimson);" data-action="sync-disconnect">Disconnect Cloud Sync</button>
            ` : ""}
          </div>
        </div>
      `;
      return;
    }

    if (state.modal === "palette" && state.exam) {
      const exam = state.exam;
      const answeredCount = Object.keys(exam.answers).length;
      root.innerHTML = `
        <div class="modal-backdrop" data-action="close-modal-backdrop">
          <div class="modal-sheet stack-sm">
            <div class="row-between">
              <strong style="font-family:var(--font-display);">Question Palette (${exam.test.questions.length} MCQs)</strong>
              <button class="icon-btn" data-action="close-modal" aria-label="Close">✕</button>
            </div>
            <div class="muted">Answered: ${answeredCount} • Marked: ${exam.marked.size}</div>
            <div class="row-gap" style="flex-wrap:wrap; font-size:11px;">
              <span class="chip chip-assigned">Answered</span>
              <span class="chip chip-review">Marked</span>
              <span class="chip" style="background:var(--amber-container); color:var(--on-amber-container);">Skipped</span>
              <span class="chip chip-draft">Not Visited</span>
            </div>
            <div class="palette-grid">
              ${exam.test.questions.map((q, idx) => {
                const ans = exam.answers[q.id] !== undefined;
                const mk = exam.marked.has(q.id);
                const vis = exam.visited.has(idx);
                const cur = idx === exam.currentIndex;
                const cls = [
                  "palette-cell",
                  mk ? "marked" : ans ? "answered" : vis ? "skipped" : "",
                  cur ? "current" : ""
                ].join(" ");
                return `<button class="${cls}" data-action="jump-q" data-idx="${idx}">
                  ${idx + 1}
                  ${ans && mk ? `<span class="palette-dot"></span>` : ""}
                </button>`;
              }).join("")}
            </div>
          </div>
        </div>
      `;
      return;
    }

    if (state.modal === "submit_confirm" && state.exam) {
      const exam = state.exam;
      const total = exam.test.questions.length;
      const answered = Object.keys(exam.answers).length;
      root.innerHTML = `
        <div class="modal-backdrop" data-action="close-modal-backdrop">
          <div class="modal-sheet stack-sm">
            <h2 style="font-family:var(--font-display); font-size:18px; margin:0;">Submit Exam?</h2>
            <div class="stack-sm" style="font-size:14px;">
              <div>Time remaining: <strong class="mono">${formatSeconds(exam.remainingSeconds)}</strong></div>
              <div>Answered: <strong>${answered} / ${total}</strong></div>
              <div>Unattempted: <strong>${total - answered}</strong></div>
              <div>Marked for Review: <strong>${exam.marked.size}</strong></div>
            </div>
            <div class="row-gap" style="margin-top:8px;">
              <button class="btn btn-outline" style="flex:1;" data-action="close-modal">Continue</button>
              <button class="btn btn-primary" style="flex:1;" data-action="confirm-submit-exam">Submit Now</button>
            </div>
          </div>
        </div>
      `;
      return;
    }

    if (state.modal === "exit_confirm") {
      root.innerHTML = `
        <div class="modal-backdrop" data-action="close-modal-backdrop">
          <div class="modal-sheet stack-sm">
            <h2 style="font-family:var(--font-display); font-size:18px; margin:0;">Exit Exam?</h2>
            <p class="muted" style="margin:0;">If you exit without submitting, your current answers will not be saved.</p>
            <div class="row-gap">
              <button class="btn btn-outline" style="flex:1;" data-action="close-modal">Resume</button>
              <button class="btn btn-danger" style="flex:1;" data-action="confirm-exit-exam">Exit Exam</button>
            </div>
          </div>
        </div>
      `;
      return;
    }

    if (state.modal === "delete_test") {
      const t = state.tests.find((item) => item.id === state.modalData);
      root.innerHTML = `
        <div class="modal-backdrop" data-action="close-modal-backdrop">
          <div class="modal-sheet stack-sm">
            <h2 style="font-family:var(--font-display); font-size:18px; margin:0;">Delete Test?</h2>
            <p class="muted" style="margin:0;">Delete "${esc(t ? t.title : "")}"? Existing student scorecards will be preserved.</p>
            <div class="row-gap">
              <button class="btn btn-outline" style="flex:1;" data-action="close-modal">Cancel</button>
              <button class="btn btn-danger" style="flex:1;" data-action="confirm-delete-test">Delete</button>
            </div>
          </div>
        </div>
      `;
      return;
    }

    if (state.modal === "edit_question") {
      const idx = state.modalData;
      const existing = idx !== null && idx !== undefined ? state.draftTest.questions[idx] : null;
      const q = existing || { stem: "", options: ["", "", "", ""], correctIndex: 0, explanation: "" };
      root.innerHTML = `
        <div class="modal-backdrop" data-action="close-modal-backdrop">
          <div class="modal-sheet stack-sm">
            <div class="row-between">
              <h2 style="font-family:var(--font-display); font-size:18px; margin:0;">${existing ? "Edit MCQ" : "Add MCQ"}</h2>
              <button class="icon-btn" data-action="close-modal">✕</button>
            </div>
            <div class="field"><label>Question Stem *</label><textarea id="q-stem" class="textarea" style="min-height:80px;">${esc(q.stem)}</textarea></div>
            <div class="field"><label>Option A *</label><input id="q-a" class="input" value="${esc(q.options[0] || "")}" /></div>
            <div class="field"><label>Option B *</label><input id="q-b" class="input" value="${esc(q.options[1] || "")}" /></div>
            <div class="field"><label>Option C *</label><input id="q-c" class="input" value="${esc(q.options[2] || "")}" /></div>
            <div class="field"><label>Option D *</label><input id="q-d" class="input" value="${esc(q.options[3] || "")}" /></div>
            <div class="field">
              <label>Correct Answer</label>
              <select id="q-ans" class="input">
                <option value="0" ${q.correctIndex === 0 ? "selected" : ""}>Option A</option>
                <option value="1" ${q.correctIndex === 1 ? "selected" : ""}>Option B</option>
                <option value="2" ${q.correctIndex === 2 ? "selected" : ""}>Option C</option>
                <option value="3" ${q.correctIndex === 3 ? "selected" : ""}>Option D</option>
              </select>
            </div>
            <div class="field"><label>Clinical Explanation (Optional)</label><textarea id="q-exp" class="textarea" style="min-height:70px;">${esc(q.explanation || "")}</textarea></div>
            <button class="btn btn-primary btn-block" data-action="save-modal-q">Save Question</button>
          </div>
        </div>
      `;
      return;
    }

    if (state.modal === "change_pin") {
      const err = state.modalData || "";
      root.innerHTML = `
        <div class="modal-backdrop" data-action="close-modal-backdrop">
          <div class="modal-sheet stack-sm">
            <div class="row-between">
              <div>
                <h2 style="font-family:var(--font-display); font-size:18px; margin:0;">Change Admin PIN</h2>
                <div class="muted">Protect answer keys from students</div>
              </div>
              <button class="icon-btn" data-action="close-modal">✕</button>
            </div>
            <div class="field"><label>Current Admin PIN</label><input id="pin-curr" class="input" type="password" inputmode="numeric" maxlength="4" /></div>
            <div class="field"><label>New 4-Digit Admin PIN</label><input id="pin-new" class="input" type="password" inputmode="numeric" maxlength="4" /></div>
            <div class="field"><label>Confirm New PIN</label><input id="pin-confirm" class="input" type="password" inputmode="numeric" maxlength="4" /></div>
            ${err ? `<div class="error-text">${esc(err)}</div>` : ""}
            <button class="btn btn-primary btn-block" data-action="save-admin-pin">Save New PIN</button>
          </div>
        </div>
      `;
    }
  }

  function render() {
    const app = document.getElementById("app");
    if (!app) return;

    let html = "";
    if (state.screen === "login") html = renderLogin();
    else if (state.screen === "admin") html = renderAdmin();
    else if (state.screen === "admin_create") html = renderAdminCreate();
    else if (state.screen === "admin_preview") html = renderAdminPreview();
    else if (state.screen === "student") html = renderStudent();
    else if (state.screen === "exam") html = renderExam();
    else if (state.screen === "breakdown") html = renderBreakdown();

    app.innerHTML = html;
    renderModal();
  }

  // ==================== EVENT DELEGATION ====================
  function syncDraftInputs() {
    if (!state.draftTest) return;
    const titleEl = document.getElementById("draft-title");
    const subjEl = document.getElementById("draft-subject");
    const durEl = document.getElementById("draft-duration");
    const bulkEl = document.getElementById("bulk-textarea");
    if (titleEl) state.draftTest.title = titleEl.value;
    if (subjEl) state.draftTest.subjectTag = subjEl.value;
    if (durEl) state.draftTest.durationMinutes = Math.max(5, Math.min(300, parseInt(durEl.value, 10) || 60));
    if (bulkEl) state.draftTest.bulkInput = bulkEl.value;
  }

  document.addEventListener("input", (e) => {
    const bind = e.target.getAttribute("data-bind");
    if (bind && state.draftTest) {
      if (bind === "durationMinutes") {
        state.draftTest.durationMinutes = Math.max(5, Math.min(300, parseInt(e.target.value, 10) || 60));
      } else {
        state.draftTest[bind] = e.target.value;
      }
    }
    if (e.target.id === "bulk-textarea" && state.draftTest) {
      state.draftTest.bulkInput = e.target.value;
    }
  });

  document.addEventListener("change", (e) => {
    const action = e.target.getAttribute("data-action");
    if (action === "toggle-assign") {
      const id = e.target.getAttribute("data-id");
      const target = state.tests.find((t) => t.id === id);
      if (target) {
        target.isAssigned = e.target.checked;
        saveLocalData();
        maybeAutoSync();
        render();
      }
    } else if (action === "draft-assign-toggle" && state.draftTest) {
      state.draftTest.isAssigned = e.target.checked;
    }
  });

  document.addEventListener("click", async (e) => {
    const el = e.target.closest("[data-action]");
    if (!el) return;
    const action = el.getAttribute("data-action");

    if (action === "close-modal-backdrop" && e.target !== el) return;
    if (action === "close-modal" || action === "close-modal-backdrop") {
      state.modal = null;
      renderModal();
      return;
    }

    if (action === "trigger-install" && state.deferredInstallPrompt) {
      state.deferredInstallPrompt.prompt();
      const choice = await state.deferredInstallPrompt.userChoice;
      if (choice.outcome === "accepted") {
        state.deferredInstallPrompt = null;
      }
      render();
      return;
    }

    // PIN Keypad
    if (action === "pin-digit") {
      if (state.pinInput.length >= 4) return;
      state.pinError = "";
      state.pinInput += el.getAttribute("data-digit");
      if (state.pinInput.length === 4) {
        if (state.pinInput === state.adminPin) {
          state.role = "admin";
          state.screen = "admin";
          state.pinInput = "";
          if (state.syncConfig.autoSync && state.syncConfig.url) {
            pullFromCloud().then(render).catch(() => {});
          }
        } else if (state.pinInput === STUDENT_PIN) {
          state.role = "student";
          state.screen = "student";
          state.pinInput = "";
          if (state.syncConfig.autoSync && state.syncConfig.url) {
            pullFromCloud().then(render).catch(() => {});
          }
        } else {
          state.pinError = "Invalid PIN. Please enter your 4-digit Admin or Student PIN.";
          state.pinInput = "";
        }
      }
      render();
      return;
    }

    if (action === "pin-back") {
      state.pinError = "";
      state.pinInput = state.pinInput.slice(0, -1);
      render();
      return;
    }

    if (action === "pin-clear") {
      state.pinError = "";
      state.pinInput = "";
      render();
      return;
    }

    if (action === "logout") {
      stopTimer();
      state.exam = null;
      state.role = null;
      state.screen = "login";
      state.pinInput = "";
      state.pinError = "";
      render();
      return;
    }

    // Cloud Sync Modal
    if (action === "open-change-pin") {
      state.modalData = "";
      state.modal = "change_pin";
      renderModal();
      return;
    }

    if (action === "save-admin-pin") {
      const curr = (document.getElementById("pin-curr").value || "").trim();
      const next = (document.getElementById("pin-new").value || "").trim();
      const conf = (document.getElementById("pin-confirm").value || "").trim();
      if (curr !== state.adminPin) {
        state.modalData = "Current Admin PIN is incorrect.";
        renderModal();
        return;
      }
      if (!/^\d{4}$/.test(next)) {
        state.modalData = "New PIN must be exactly 4 digits.";
        renderModal();
        return;
      }
      if (next === STUDENT_PIN) {
        state.modalData = "Admin PIN cannot be 0000 (Student PIN).";
        renderModal();
        return;
      }
      if (next !== conf) {
        state.modalData = "New PIN and confirmation do not match.";
        renderModal();
        return;
      }
      state.adminPin = next;
      state.modal = null;
      saveLocalData();
      maybeAutoSync();
      showToast("Admin PIN updated");
      render();
      return;
    }

    if (action === "open-sync") {
      state.syncStatus = { busy: false, msg: "", isError: false };
      state.modal = "sync";
      renderModal();
      return;
    }

    if (action === "sync-connect") {
      const url = document.getElementById("rtdb-url-input").value.trim();
      const auto = document.getElementById("rtdb-auto-toggle").checked;
      state.syncStatus = { busy: true, msg: "", isError: false };
      renderModal();
      try {
        state.syncConfig.url = url;
        state.syncConfig.autoSync = auto;
        await pullFromCloud(url);
        await pushToCloud(url);
        state.syncStatus = { busy: false, msg: "Connected and synced with Firebase RTDB.", isError: false };
      } catch (err) {
        state.syncStatus = { busy: false, msg: err.message, isError: true };
      }
      render();
      return;
    }

    if (action === "sync-pull") {
      const url = document.getElementById("rtdb-url-input").value.trim();
      state.syncStatus = { busy: true, msg: "", isError: false };
      renderModal();
      try {
        await pullFromCloud(url);
        state.syncStatus = { busy: false, msg: "Pulled latest tests & results.", isError: false };
      } catch (err) {
        state.syncStatus = { busy: false, msg: err.message, isError: true };
      }
      render();
      return;
    }

    if (action === "sync-push") {
      const url = document.getElementById("rtdb-url-input").value.trim();
      state.syncStatus = { busy: true, msg: "", isError: false };
      renderModal();
      try {
        await pushToCloud(url);
        state.syncStatus = { busy: false, msg: "Pushed local tests & scorecards.", isError: false };
      } catch (err) {
        state.syncStatus = { busy: false, msg: err.message, isError: true };
      }
      render();
      return;
    }

    if (action === "sync-disconnect") {
      state.syncConfig = { url: "", autoSync: true, lastSyncedAt: 0 };
      saveLocalData();
      state.syncStatus = { busy: false, msg: "Disconnected. Using localStorage only.", isError: false };
      render();
      return;
    }

    // Admin Tabs & Actions
    if (action === "admin-tab") {
      state.adminTab = el.getAttribute("data-tab");
      render();
      return;
    }

    if (action === "new-test") {
      state.editingTestId = null;
      state.draftTest = {
        title: "",
        subjectTag: "Mixed",
        durationMinutes: 60,
        isAssigned: true,
        bulkInput: "",
        parserMsg: "",
        warnings: [],
        questions: []
      };
      state.screen = "admin_create";
      render();
      return;
    }

    if (action === "edit-test") {
      const id = el.getAttribute("data-id");
      const t = state.tests.find((item) => item.id === id);
      if (!t) return;
      state.editingTestId = t.id;
      state.draftTest = {
        title: t.title,
        subjectTag: t.subjectTag,
        durationMinutes: t.durationMinutes,
        isAssigned: t.isAssigned,
        bulkInput: "",
        parserMsg: "",
        warnings: [],
        questions: JSON.parse(JSON.stringify(t.questions))
      };
      state.screen = "admin_create";
      render();
      return;
    }

    if (action === "preview-test") {
      state.previewTestId = el.getAttribute("data-id");
      state.screen = "admin_preview";
      render();
      return;
    }

    if (action === "back-admin") {
      state.screen = "admin";
      render();
      return;
    }

    if (action === "ask-delete-test") {
      state.modalData = el.getAttribute("data-id");
      state.modal = "delete_test";
      renderModal();
      return;
    }

    if (action === "confirm-delete-test") {
      const id = state.modalData;
      state.tests = state.tests.filter((t) => t.id !== id);
      if (id && !state.deletedTestIds.includes(id)) state.deletedTestIds.push(id);
      state.modal = null;
      saveLocalData();
      maybeAutoSync();
      showToast("Test deleted");
      render();
      return;
    }

    if (action === "restore-week4" && window.MEDPREP_WEEK4_TEST) {
      state.deletedTestIds = state.deletedTestIds.filter((id) => id !== "neet_pg_cumulative_week_4");
      state.tests.unshift(JSON.parse(JSON.stringify(window.MEDPREP_WEEK4_TEST)));
      saveLocalData();
      maybeAutoSync();
      showToast("Week 4 test restored");
      render();
      return;
    }

    // Create/Edit Test Actions
    if (action === "pick-subject" && state.draftTest) {
      syncDraftInputs();
      state.draftTest.subjectTag = el.getAttribute("data-tag");
      render();
      return;
    }

    if (action === "load-sample" && state.draftTest) {
      syncDraftInputs();
      state.draftTest.bulkInput = SAMPLE_BULK_TEXT;
      render();
      return;
    }

    if (action === "parse-bulk" && state.draftTest) {
      syncDraftInputs();
      const res = parseBulkMcqs(state.draftTest.bulkInput, state.draftTest.subjectTag);
      if (res.questions.length > 0) {
        state.draftTest.questions.push(...res.questions);
        state.draftTest.bulkInput = "";
        state.draftTest.parserMsg = `Added ${res.questions.length} parsed MCQs.`;
      } else {
        state.draftTest.parserMsg = "No complete MCQs found. Check format (stem + A–D).";
      }
      state.draftTest.warnings = res.warnings;
      render();
      return;
    }

    if (action === "add-single-q" && state.draftTest) {
      syncDraftInputs();
      state.modalData = null;
      state.modal = "edit_question";
      renderModal();
      return;
    }

    if (action === "edit-draft-q" && state.draftTest) {
      syncDraftInputs();
      state.modalData = parseInt(el.getAttribute("data-idx"), 10);
      state.modal = "edit_question";
      renderModal();
      return;
    }

    if (action === "remove-draft-q" && state.draftTest) {
      syncDraftInputs();
      const idx = parseInt(el.getAttribute("data-idx"), 10);
      state.draftTest.questions.splice(idx, 1);
      render();
      return;
    }

    if (action === "save-modal-q" && state.draftTest) {
      const stem = document.getElementById("q-stem").value.trim();
      const optA = document.getElementById("q-a").value.trim();
      const optB = document.getElementById("q-b").value.trim();
      const optC = document.getElementById("q-c").value.trim();
      const optD = document.getElementById("q-d").value.trim();
      const ans = parseInt(document.getElementById("q-ans").value, 10) || 0;
      const exp = document.getElementById("q-exp").value.trim();

      if (!stem || !optA || !optB || !optC || !optD) {
        showToast("Stem and all 4 options A–D are required");
        return;
      }

      const idx = state.modalData;
      const newQ = {
        id: idx !== null && idx !== undefined ? state.draftTest.questions[idx].id : uuid(),
        stem,
        options: [optA, optB, optC, optD],
        correctIndex: ans,
        explanation: exp,
        subject: state.draftTest.subjectTag
      };
      if (idx !== null && idx !== undefined) state.draftTest.questions[idx] = newQ;
      else state.draftTest.questions.push(newQ);
      state.modal = null;
      render();
      return;
    }

    if (action === "save-draft-test" && state.draftTest) {
      syncDraftInputs();
      const d = state.draftTest;
      if (!d.title.trim() || d.questions.length === 0) return;

      const testObj = {
        id: state.editingTestId || uuid(),
        title: d.title.trim(),
        subjectTag: d.subjectTag.trim() || "Mixed",
        durationMinutes: Math.max(5, Math.min(300, Number(d.durationMinutes) || 60)),
        isAssigned: Boolean(d.isAssigned),
        createdAt: Date.now(),
        questions: d.questions
      };

      state.deletedTestIds = state.deletedTestIds.filter((id) => id !== testObj.id);
      const existingIdx = state.tests.findIndex((t) => t.id === testObj.id);
      if (existingIdx >= 0) state.tests[existingIdx] = testObj;
      else state.tests.unshift(testObj);

      saveLocalData();
      maybeAutoSync();
      state.draftTest = null;
      state.editingTestId = null;
      state.screen = "admin";
      showToast(`Saved "${testObj.title}"`);
      render();
      return;
    }

    // Student & Exam Actions
    if (action === "student-tab") {
      state.studentTab = el.getAttribute("data-tab");
      render();
      return;
    }

    if (action === "start-exam") {
      const id = el.getAttribute("data-id");
      const test = state.tests.find((t) => t.id === id);
      if (test) startExam(test);
      return;
    }

    if (action === "select-option" && state.exam) {
      const q = state.exam.test.questions[state.exam.currentIndex];
      const idx = parseInt(el.getAttribute("data-idx"), 10);
      state.exam.answers[q.id] = idx;
      render();
      return;
    }

    if (action === "clear-response" && state.exam) {
      const q = state.exam.test.questions[state.exam.currentIndex];
      delete state.exam.answers[q.id];
      render();
      return;
    }

    if (action === "toggle-mark" && state.exam) {
      const q = state.exam.test.questions[state.exam.currentIndex];
      if (state.exam.marked.has(q.id)) state.exam.marked.delete(q.id);
      else state.exam.marked.add(q.id);
      render();
      return;
    }

    if (action === "prev-q" && state.exam && state.exam.currentIndex > 0) {
      state.exam.currentIndex -= 1;
      state.exam.visited.add(state.exam.currentIndex);
      render();
      return;
    }

    if (action === "next-q" && state.exam && state.exam.currentIndex < state.exam.test.questions.length - 1) {
      state.exam.currentIndex += 1;
      state.exam.visited.add(state.exam.currentIndex);
      render();
      return;
    }

    if (action === "open-palette" && state.exam) {
      state.modal = "palette";
      renderModal();
      return;
    }

    if (action === "jump-q" && state.exam) {
      const idx = parseInt(el.getAttribute("data-idx"), 10);
      state.exam.currentIndex = idx;
      state.exam.visited.add(idx);
      state.modal = null;
      render();
      return;
    }

    if (action === "ask-submit-exam" && state.exam) {
      state.modal = "submit_confirm";
      renderModal();
      return;
    }

    if (action === "confirm-submit-exam") {
      submitExam();
      return;
    }

    if (action === "ask-exit-exam") {
      state.modal = "exit_confirm";
      renderModal();
      return;
    }

    if (action === "confirm-exit-exam") {
      stopTimer();
      state.exam = null;
      state.modal = null;
      state.screen = "student";
      render();
      return;
    }

    // Breakdown Navigation
    if (action === "open-breakdown") {
      state.breakdownAttemptId = el.getAttribute("data-id");
      state.breakdownFilter = "all";
      state.screen = "breakdown";
      render();
      return;
    }

    if (action === "breakdown-filter") {
      state.breakdownFilter = el.getAttribute("data-filter");
      render();
      return;
    }

    if (action === "back-home") {
      state.screen = state.role === "admin" ? "admin" : "student";
      render();
    }
  });

  // PWA Install Prompt & Service Worker Registration
  window.addEventListener("beforeinstallprompt", (e) => {
    e.preventDefault();
    state.deferredInstallPrompt = e;
    render();
  });

  window.addEventListener("appinstalled", () => {
    state.deferredInstallPrompt = null;
    state.isInstalled = true;
    showToast("MedPrep installed on device");
    render();
  });

  if ("serviceWorker" in navigator) {
    window.addEventListener("load", () => {
      navigator.serviceWorker.register("./sw.js").catch((err) => {
        console.warn("SW registration failed:", err);
      });
    });
  }

  loadLocalState();
  render();
})();
