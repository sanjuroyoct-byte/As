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
    ADMIN_PIN: "medprep_admin_pin_v1",
    PROFILE: "medprep_student_profile_v1",
    CHECKLIST: "medprep_schedule_checklist_v1"
  };

  const TEST_CATEGORY = {
    DAILY: "DAILY",
    WEEKEND: "WEEKEND",
    MONTHLY: "MONTHLY",
    GRAND: "GRAND"
  };

  const TEST_CATEGORY_LABELS = {
    DAILY: "Daily Test",
    WEEKEND: "Weekend Test",
    MONTHLY: "Monthly Checkpoint",
    GRAND: "Grand / Final"
  };

  const INDIAN_STATES = [
    "Andhra Pradesh", "Arunachal Pradesh", "Assam", "Bihar", "Chandigarh",
    "Chhattisgarh", "Delhi", "Goa", "Gujarat", "Haryana", "Himachal Pradesh",
    "Jammu & Kashmir", "Jharkhand", "Karnataka", "Kerala", "Madhya Pradesh",
    "Maharashtra", "Manipur", "Meghalaya", "Mizoram", "Nagaland", "Odisha",
    "Puducherry", "Punjab", "Rajasthan", "Sikkim", "Tamil Nadu", "Telangana",
    "Tripura", "Uttar Pradesh", "Uttarakhand", "West Bengal"
  ];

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
    studentProfile: {
      studentId: "",
      name: "",
      section: "",
      state: "",
      rollNumber: "",
      photoBase64: ""
    },
    profileDraft: null,
    completedChecklist: [],
    scheduleFilter: "next", // next | weekend | daily | all
    expandedWeeks: {},
    schedulePickerTab: "tests", // tests | all
    role: null,
    screen: "login", // login | admin | admin_create | admin_preview | student | exam | breakdown
    adminTab: "tests", // tests | scorecards
    studentTab: "assigned", // assigned | schedule | progress | results
    pinInput: "",
    pinError: "",
    editingTestId: null,
    draftTest: null,
    previewTestId: null,
    breakdownAttemptId: null,
    breakdownFilter: "all",
    exam: null,
    timerId: null,
    modal: null, // null | "sync" | "palette" | "submit_confirm" | "exit_confirm" | "delete_test" | "edit_question" | "change_pin" | "profile" | "schedule_picker"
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

  const RESULT_VISIBILITY = {
    HIDDEN: "HIDDEN",
    MARKS_ONLY: "MARKS_ONLY",
    FULL_KEY: "FULL_KEY"
  };

  function normalizeVisibility(v) {
    const raw = String(v || "").toUpperCase();
    if (raw === "MARKS_ONLY" || raw === "MARKS") return RESULT_VISIBILITY.MARKS_ONLY;
    if (raw === "FULL_KEY" || raw === "FULL") return RESULT_VISIBILITY.FULL_KEY;
    return RESULT_VISIBILITY.HIDDEN;
  }

  function visibilityLabel(v) {
    const norm = normalizeVisibility(v);
    if (norm === RESULT_VISIBILITY.MARKS_ONLY) return "Marks Only";
    if (norm === RESULT_VISIBILITY.FULL_KEY) return "Marks + Answer Key";
    return "Hold (Admin Releases)";
  }

  function normalizeCategory(c) {
    const raw = String(c || "").toUpperCase();
    if (raw === "DAILY" || raw === "DAILY_STUDY") return TEST_CATEGORY.DAILY;
    if (raw === "MONTHLY") return TEST_CATEGORY.MONTHLY;
    if (raw === "GRAND" || raw === "FINAL") return TEST_CATEGORY.GRAND;
    return TEST_CATEGORY.WEEKEND;
  }

  function categoryLabel(c) {
    return TEST_CATEGORY_LABELS[normalizeCategory(c)] || "Weekend Test";
  }

  function isProfileComplete(p) {
    return Boolean(p && (p.name || "").trim() && (p.section || "").trim() && (p.state || "").trim());
  }

  function getInitials(name) {
    const parts = String(name || "").trim().split(/\s+/).filter(Boolean);
    if (parts.length >= 2) return (parts[0][0] + parts[1][0]).toUpperCase();
    if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
    return "MD";
  }

  function avatarHtml(name, photoBase64, sizeCls = "") {
    const clean = String(photoBase64 || "").trim();
    if (clean) {
      const src = clean.startsWith("data:") ? clean : `data:image/jpeg;base64,${clean}`;
      return `<div class="avatar ${sizeCls}"><img src="${esc(src)}" alt="${esc(name || "Candidate")}" /></div>`;
    }
    return `<div class="avatar ${sizeCls}">${esc(getInitials(name))}</div>`;
  }

  async function resizeImageToBase64(file) {
    const dataUrl = await new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => resolve(reader.result);
      reader.onerror = () => reject(new Error("Could not read image file."));
      reader.readAsDataURL(file);
    });
    const img = await new Promise((resolve, reject) => {
      const i = new Image();
      i.onload = () => resolve(i);
      i.onerror = () => reject(new Error("Unsupported image format."));
      i.src = dataUrl;
    });
    const side = Math.min(img.width, img.height) || 1;
    const sx = (img.width - side) / 2;
    const sy = (img.height - side) / 2;
    const canvas = document.createElement("canvas");
    canvas.width = 160;
    canvas.height = 160;
    const ctx = canvas.getContext("2d");
    ctx.drawImage(img, sx, sy, side, side, 0, 0, 160, 160);
    const out = canvas.toDataURL("image/jpeg", 0.78);
    return out.replace(/^data:image\/[a-zA-Z+]+;base64,/, "");
  }

  // ==================== SCHEDULE & ANALYTICS HELPERS ====================
  function todayIso() {
    const d = new Date();
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, "0");
    const day = String(d.getDate()).padStart(2, "0");
    return `${y}-${m}-${day}`;
  }

  function daysBetweenIso(fromIso, toIso) {
    if (!fromIso || !toIso) return null;
    const parseUtc = (iso) => {
      const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(iso).trim());
      if (!m) return null;
      return Date.UTC(Number(m[1]), Number(m[2]) - 1, Number(m[3]));
    };
    const start = parseUtc(fromIso);
    const end = parseUtc(toIso);
    if (start === null || end === null) return null;
    return Math.round((end - start) / 86400000);
  }

  function formatTestKindLabel(kind) {
    const k = String(kind || "").toUpperCase();
    if (k === "BASELINE") return "Baseline Test";
    if (k === "WEEKEND") return "Weekend Test";
    if (k === "MONTHLY") return "Monthly Checkpoint";
    if (k === "FINAL") return "Final Grand Test";
    return "Daily Study";
  }

  function checklistItemKey(dateIso, idx) {
    return `${dateIso}_${idx}`;
  }

  function findTodayOrNextStudyDay(schedule, refIso) {
    const days = (schedule && schedule.weeks ? schedule.weeks : []).flatMap((w) => w.days || []);
    return days.find((d) => d.dateIso === refIso) ||
      days.find((d) => d.dateIso >= refIso) ||
      days[days.length - 1] || null;
  }

  function findNextTestDay(schedule, refIso) {
    const testDays = (schedule && schedule.weeks ? schedule.weeks : [])
      .flatMap((w) => w.days || [])
      .filter((d) => d.isTestDay);
    return testDays.find((d) => d.dateIso >= refIso) || testDays[testDays.length - 1] || null;
  }

  function attemptScorePercent(a) {
    if (!a || !a.maxScore || a.maxScore <= 0) return 0;
    return Math.round((Math.max(0, Number(a.score) || 0) * 100) / a.maxScore);
  }

  function attemptAccuracyPercent(a) {
    const attempted = (Number(a.correctCount) || 0) + (Number(a.incorrectCount) || 0);
    if (attempted <= 0) return 0;
    return Math.round(((Number(a.correctCount) || 0) * 100) / attempted);
  }

  function scoreBand(scorePercent) {
    if (scorePercent >= 85) return { label: "Top 1% Target Band", desc: "Clinical mastery benchmark (85%+ score)" };
    if (scorePercent >= 75) return { label: "Top 5% Target Band", desc: "Strong MD/MS selection pace (75–84%)" };
    if (scorePercent >= 65) return { label: "Top 15% Target Band", desc: "Solid competitive rank zone (65–74%)" };
    if (scorePercent >= 50) return { label: "Qualifying Pace Band", desc: "Above cut-off pace — refine negative marking (50–64%)" };
    return { label: "Foundation Building Band", desc: "Focus on high-yield errors & daily recall (<50%)" };
  }

  function isStrictlyAhead(candidate, target) {
    return candidate.score > target.score ||
      (candidate.score === target.score && (candidate.timeSpentSeconds || 0) < (target.timeSpentSeconds || 0));
  }

  function computeRankSummary(attempt, allAttempts) {
    const sameTest = (allAttempts || []).filter((a) => a.testId === attempt.testId);
    const currentKey = String(attempt.studentId || "").trim() || attempt.id;

    const otherGroups = new Map();
    sameTest.forEach((a) => {
      const k = String(a.studentId || "").trim() || a.id;
      if (k === currentKey) return;
      const existing = otherGroups.get(k);
      if (!existing ||
        a.score > existing.score ||
        (a.score === existing.score && (a.timeSpentSeconds || 0) < (existing.timeSpentSeconds || 0)) ||
        (a.score === existing.score && a.timeSpentSeconds === existing.timeSpentSeconds && (a.submittedAt || 0) < (existing.submittedAt || 0))) {
        otherGroups.set(k, a);
      }
    });

    const leaderboard = [...otherGroups.values(), attempt];
    const cohortRank = 1 + leaderboard.filter((other) => other.id !== attempt.id && isStrictlyAhead(other, attempt)).length;

    const stateName = String(attempt.studentState || "").trim();
    const statePeers = stateName
      ? leaderboard.filter((a) => String(a.studentState || "").trim().toLowerCase() === stateName.toLowerCase())
      : [];
    const stateRank = stateName && statePeers.length > 0
      ? 1 + statePeers.filter((other) => other.id !== attempt.id && isStrictlyAhead(other, attempt)).length
      : null;

    const sectionName = String(attempt.studentSection || "").trim();
    const sectionPeers = sectionName
      ? leaderboard.filter((a) => String(a.studentSection || "").trim().toLowerCase() === sectionName.toLowerCase())
      : [];
    const sectionRank = sectionName && sectionPeers.length > 0
      ? 1 + sectionPeers.filter((other) => other.id !== attempt.id && isStrictlyAhead(other, attempt)).length
      : null;

    const band = scoreBand(attemptScorePercent(attempt));
    return {
      cohortRank,
      cohortTotal: Math.max(1, leaderboard.length),
      stateRank,
      stateTotal: statePeers.length,
      stateName,
      sectionRank,
      sectionTotal: sectionPeers.length,
      sectionName,
      bandLabel: band.label,
      bandDescription: band.desc
    };
  }

  function computeStudentProgress(allAttempts, currentStudentId) {
    const personal = currentStudentId
      ? (allAttempts || []).filter((a) => !a.studentId || a.studentId === currentStudentId)
      : (allAttempts || []);

    const releasedAsc = personal
      .filter((a) => normalizeVisibility(a.resultVisibility) !== RESULT_VISIBILITY.HIDDEN)
      .slice()
      .sort((a, b) => (a.submittedAt || 0) - (b.submittedAt || 0));

    const points = releasedAsc.map((a, idx) => ({
      attemptId: a.id,
      label: `T${idx + 1}`,
      testTitle: a.testTitle,
      scorePercent: attemptScorePercent(a),
      accuracyPercent: attemptAccuracyPercent(a),
      score: a.score,
      maxScore: a.maxScore,
      submittedAt: a.submittedAt
    }));

    const avgScore = points.length === 0 ? 0 : Math.floor(points.reduce((s, p) => s + p.scorePercent, 0) / points.length);
    const avgAcc = points.length === 0 ? 0 : Math.floor(points.reduce((s, p) => s + p.accuracyPercent, 0) / points.length);
    const delta = points.length >= 2 ? points[points.length - 1].scorePercent - points[points.length - 2].scorePercent : null;

    const subjectMap = new Map();
    releasedAsc.forEach((attempt) => {
      (attempt.questionsSnapshot || []).forEach((q) => {
        let subj = String(q.subject || "").trim();
        if (!subj) {
          const tag = String(attempt.subjectTag || "").trim();
          subj = tag.includes("•") ? "Mixed" : (tag || "General");
        }
        if (!subjectMap.has(subj)) subjectMap.set(subj, { total: 0, correct: 0, wrong: 0, skip: 0 });
        const tally = subjectMap.get(subj);
        tally.total++;
        const chosen = (attempt.answers || {})[q.id];
        if (chosen === undefined || chosen === null) tally.skip++;
        else if (chosen === q.correctIndex) tally.correct++;
        else tally.wrong++;
      });
    });

    const subjectStats = Array.from(subjectMap.entries())
      .map(([subject, t]) => {
        const attempted = t.correct + t.wrong;
        return {
          subject,
          totalQuestions: t.total,
          correctCount: t.correct,
          incorrectCount: t.wrong,
          unattemptedCount: t.skip,
          accuracyPercent: attempted === 0 ? 0 : Math.floor((t.correct * 100) / attempted)
        };
      })
      .sort((a, b) => b.totalQuestions - a.totalQuestions);

    const fullKeyAttempts = releasedAsc.filter((a) => normalizeVisibility(a.resultVisibility) === RESULT_VISIBILITY.FULL_KEY);
    const releasedWrongCount = fullKeyAttempts.reduce((s, a) => s + (Number(a.incorrectCount) || 0), 0);
    const withWrong = fullKeyAttempts.filter((a) => (Number(a.incorrectCount) || 0) > 0);
    const latestWrongAttemptId = withWrong.length > 0 ? withWrong[withWrong.length - 1].id : null;

    return {
      totalSubmittedCount: personal.length,
      releasedCount: releasedAsc.length,
      averageScorePercent: avgScore,
      averageAccuracyPercent: avgAcc,
      latestDeltaPercent: delta,
      points,
      subjectStats,
      releasedWrongCount,
      latestWrongAttemptId
    };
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

  async function ensurePdfJsLoaded() {
    if (window.pdfjsLib) return window.pdfjsLib;
    await new Promise((resolve, reject) => {
      const script = document.createElement("script");
      script.src = "https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.min.js";
      script.onload = resolve;
      script.onerror = () => reject(new Error("Could not load PDF reader (check internet connection or copy-paste PDF text directly)."));
      document.head.appendChild(script);
    });
    if (window.pdfjsLib && window.pdfjsLib.GlobalWorkerOptions) {
      window.pdfjsLib.GlobalWorkerOptions.workerSrc =
        "https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.worker.min.js";
    }
    return window.pdfjsLib;
  }

  async function extractTextFromFile(file) {
    const isPdf = file.type === "application/pdf" || /\.pdf$/i.test(file.name);
    if (!isPdf) {
      return await file.text();
    }
    const pdfjsLib = await ensurePdfJsLoaded();
    const buffer = await file.arrayBuffer();
    const pdf = await pdfjsLib.getDocument({ data: buffer }).promise;
    const pagesText = [];
    for (let p = 1; p <= pdf.numPages; p++) {
      const page = await pdf.getPage(p);
      const content = await page.getTextContent();
      let lastY = null;
      let line = "";
      const lines = [];
      for (const item of content.items) {
        const y = item.transform ? Math.round(item.transform[5]) : null;
        if (lastY !== null && y !== null && Math.abs(y - lastY) > 4) {
          if (line.trim()) lines.push(line.trim());
          line = item.str || "";
        } else {
          line += (line && item.str ? " " : "") + (item.str || "");
        }
        if (y !== null) lastY = y;
      }
      if (line.trim()) lines.push(line.trim());
      pagesText.push(lines.join("\n"));
    }
    return pagesText.join("\n\n");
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
      const profileRaw = localStorage.getItem(STORAGE_KEYS.PROFILE);
      const checklistRaw = localStorage.getItem(STORAGE_KEYS.CHECKLIST);

      state.tests = testsRaw ? JSON.parse(testsRaw) : [];
      state.attempts = attemptsRaw ? JSON.parse(attemptsRaw) : [];
      state.deletedTestIds = deletedRaw ? JSON.parse(deletedRaw) : [];
      if (savedPin && /^\d{4}$/.test(savedPin) && savedPin !== STUDENT_PIN) {
        state.adminPin = savedPin;
      }
      if (syncRaw) state.syncConfig = { autoSync: true, lastSyncedAt: 0, url: "", ...JSON.parse(syncRaw) };
      if (profileRaw) {
        state.studentProfile = {
          studentId: "",
          name: "",
          section: "",
          state: "",
          rollNumber: "",
          photoBase64: "",
          ...JSON.parse(profileRaw)
        };
      }
      if (!state.studentProfile.studentId) {
        state.studentProfile.studentId = uuid();
      }
      state.completedChecklist = checklistRaw ? JSON.parse(checklistRaw) : [];

      if (!seeded && window.MEDPREP_WEEK4_TEST) {
        state.tests.unshift(JSON.parse(JSON.stringify(window.MEDPREP_WEEK4_TEST)));
        localStorage.setItem(STORAGE_KEYS.SEEDED, "true");
      } else {
        // Upgrade legacy seeded Week 4 test metadata if missing
        const w4 = state.tests.find((t) => t.id === "neet_pg_cumulative_week_4");
        if (w4 && !w4.scheduledDate) {
          w4.testCategory = "WEEKEND";
          w4.scheduledDate = "2026-11-22";
          w4.syllabusNotes = w4.syllabusNotes || "Weeks 1–4 Cumulative (ENT, Ophthalmology, PSM, FMT)";
        }
      }
      saveLocalData();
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
    localStorage.setItem(STORAGE_KEYS.PROFILE, JSON.stringify(state.studentProfile));
    localStorage.setItem(STORAGE_KEYS.CHECKLIST, JSON.stringify(state.completedChecklist));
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

  async function maybeAutoSync(reapplyFn) {
    if (state.syncConfig.autoSync && state.syncConfig.url.trim()) {
      try {
        await pullFromCloud(state.syncConfig.url);
        if (typeof reapplyFn === "function") {
          reapplyFn();
          saveLocalData();
        }
        await pushToCloud(state.syncConfig.url);
        render();
      } catch (e) {
        console.warn("Auto-sync skipped:", e.message);
      }
    }
  }

  // ==================== BULK QUESTION PARSER ====================
  function tokenToIndex(ch) {
    const c = String(ch || "").toUpperCase();
    return { A: 0, "1": 0, B: 1, "2": 1, C: 2, "3": 2, D: 3, "4": 3 }[c] ?? null;
  }

  function expandInlineOptions(lines, optRe) {
    const splitRe = /(?=(?:^|\s)\(?[A-Da-d]\s*[.):\-]\s+)/;
    const result = [];
    for (const raw of lines) {
      const trimmed = raw.trim();
      if (!trimmed) {
        result.push("");
        continue;
      }
      const parts = trimmed.split(splitRe).map((p) => p.trim()).filter(Boolean);
      const hits = parts.filter((p) => optRe.test(p)).length;
      if (hits >= 2) result.push(...parts);
      else result.push(trimmed);
    }
    return result;
  }

  function parseBulkMcqs(rawInput, defaultSubject) {
    const pageNoiseRe = /^(?:page\s*\d+(?:\s*of\s*\d+)?|\d{1,3}|[-_=]{3,})$/i;
    const keyHeaderRe = /^(?:answer\s*key|answers?|key|solutions?)\s*[:\-]?$/i;
    const keyPairRe = /(?:Q(?:uestion)?\s*\.?\s*)?(\d{1,3})\s*[.):\-]\s*\(?([A-Da-d1-4])\)?/gi;
    const qStartRe = /^(?:Q(?:uestion)?\s*\.?\s*)?(\d{1,3})\s*[.):\-]\s+(.+)$/i;
    const optRe = /^\(?([A-Da-d])\s*[.):\-]\s+(.+)$/;
    const ansRe = /^(?:Ans(?:wer)?|Correct(?:\s*Option|\s*Ans(?:wer)?)?|Key)\s*[:=\-]\s*\(?([A-Da-d1-4])\)?.*$/i;
    const expRe = /^(?:Exp(?:lanation)?|Solution|Rationale|Note)\s*[:=\-]\s*(.*)$/i;

    const rawLines = (rawInput || "").replace(/\r\n/g, "\n").split("\n");
    const lines = expandInlineOptions(rawLines, optRe);
    const drafts = [];
    const endKeyMap = {};
    let current = null;
    let inAnswerKeySection = false;

    function commit() {
      if (current && (current.stemLines.length > 0 || Object.keys(current.options).length > 0)) {
        drafts.push(current);
      }
      current = null;
    }

    for (const line of lines) {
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

      if (pageNoiseRe.test(line)) continue;

      if (keyHeaderRe.test(line)) {
        commit();
        inAnswerKeySection = true;
        continue;
      }

      if (inAnswerKeySection) {
        const matches = Array.from(line.matchAll(keyPairRe));
        if (matches.length > 0) {
          for (const m of matches) {
            const qNum = parseInt(m[1], 10);
            const idx = tokenToIndex(m[2]);
            if (!Number.isNaN(qNum) && idx !== null) {
              endKeyMap[qNum] = idx;
            }
          }
          continue;
        }
      }

      const qMatch = line.match(qStartRe);
      if (qMatch) {
        if (!current || Object.keys(current.options).length > 0 || current.correctIndex !== null || current.inExplanation) {
          commit();
          inAnswerKeySection = false;
          current = {
            number: parseInt(qMatch[1], 10) || null,
            stemLines: [qMatch[2].trim()],
            options: {},
            correctIndex: null,
            explanationLines: [],
            inExplanation: false
          };
          continue;
        }
      }

      const optMatch = line.match(optRe);
      if (optMatch) {
        if (!current) current = { number: null, stemLines: [], options: {}, correctIndex: null, explanationLines: [], inExplanation: false };
        const letter = optMatch[1].toUpperCase();
        const text = optMatch[2].trim();
        if (letter === "A" && current.options["A"] && Object.keys(current.options).length >= 2) {
          commit();
          current = { number: null, stemLines: [], options: { [letter]: text }, correctIndex: null, explanationLines: [], inExplanation: false };
        } else {
          current.inExplanation = false;
          current.options[letter] = text;
        }
        continue;
      }

      const ansMatch = line.match(ansRe);
      if (ansMatch) {
        if (!current) current = { number: null, stemLines: [], options: {}, correctIndex: null, explanationLines: [], inExplanation: false };
        current.inExplanation = false;
        current.correctIndex = tokenToIndex(ansMatch[1]);
        continue;
      }

      const expMatch = line.match(expRe);
      if (expMatch) {
        if (!current) current = { number: null, stemLines: [], options: {}, correctIndex: null, explanationLines: [], inExplanation: false };
        current.inExplanation = true;
        if (expMatch[1].trim()) current.explanationLines.push(expMatch[1].trim());
        continue;
      }

      if (!current) {
        current = { number: null, stemLines: [line], options: {}, correctIndex: null, explanationLines: [], inExplanation: false };
      } else if (current.inExplanation) {
        current.explanationLines.push(line);
      } else if (Object.keys(current.options).length === 0) {
        current.stemLines.push(line);
      } else if (Object.keys(current.options).length === 4 && current.correctIndex !== null) {
        commit();
        current = { number: null, stemLines: [line], options: {}, correctIndex: null, explanationLines: [], inExplanation: false };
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
      const qNum = d.number || idx + 1;
      const stem = d.stemLines.join(" ").trim();
      const opts = [d.options.A, d.options.B, d.options.C, d.options.D].map((o) => (o || "").trim());
      if (!stem) {
        warnings.push(`Item ${idx + 1} skipped: missing stem.`);
        return;
      }
      if (opts.some((o) => !o)) {
        warnings.push(`Q${qNum} skipped: requires all 4 options A–D.`);
        return;
      }
      const keyFromEnd = endKeyMap[qNum] ?? endKeyMap[idx + 1] ?? null;
      let correctIndex = d.correctIndex !== null ? d.correctIndex : keyFromEnd;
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

    if (!state.studentProfile.studentId) {
      state.studentProfile.studentId = uuid();
    }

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
      questionsSnapshot: exam.test.questions,
      resultVisibility: normalizeVisibility(exam.test.resultVisibility),
      studentId: state.studentProfile.studentId,
      studentName: (state.studentProfile.name || "").trim(),
      studentSection: (state.studentProfile.section || "").trim(),
      studentState: (state.studentProfile.state || "").trim(),
      studentRollNumber: (state.studentProfile.rollNumber || "").trim(),
      studentPhotoBase64: state.studentProfile.photoBase64 || ""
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
            <span class="mono" style="font-size:12px; color:var(--primary); font-weight:700;">Student PIN</span>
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
                    <span class="chip chip-category">${esc(categoryLabel(t.testCategory))}</span>
                    <span class="chip ${t.isAssigned ? "chip-assigned" : "chip-draft"}">${t.isAssigned ? "Assigned" : "Draft"}</span>
                    ${t.scheduledDate ? `<span class="chip chip-draft">📅 ${esc(t.scheduledDate)}</span>` : ""}
                  </div>
                  <strong style="font-family:var(--font-display); font-size:16px;">${esc(t.title)}</strong>
                  ${t.syllabusNotes ? `<div class="muted" style="font-size:12px; margin-top:2px;">Syllabus: ${esc(t.syllabusNotes)}</div>` : ""}
                </div>
                <label class="switch" title="Assign to Student">
                  <input type="checkbox" ${t.isAssigned ? "checked" : ""} data-action="toggle-assign" data-id="${esc(t.id)}" />
                  <span class="slider"></span>
                </label>
              </div>
              <div class="muted">
                ${t.questions.length} MCQs • ${t.durationMinutes} mins • +4 / -1 •
                <span style="color:var(--primary); font-weight:600;">${esc(visibilityLabel(t.resultVisibility))}</span>
              </div>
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
          ` : state.attempts.map((a) => renderAttemptCardHtml(a, true)).join("")}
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
          <div class="row-between">
            <strong style="font-family:var(--font-display);">Test Details</strong>
            <button class="btn btn-secondary btn-sm" data-action="open-schedule-picker">📅 Fill from 6-Mo Plan</button>
          </div>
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
          <div>
            <strong style="font-size:13px;">Schedule Category</strong>
            <div class="chip-scroll" style="margin-top:6px;">
              ${Object.entries(TEST_CATEGORY_LABELS).map(([cat, lbl]) => `
                <button class="filter-chip ${normalizeCategory(d.testCategory) === cat ? "active" : ""}" data-action="pick-category" data-cat="${cat}">${lbl}</button>
              `).join("")}
            </div>
          </div>
          <div style="display:grid; grid-template-columns: 1fr 1.35fr; gap:10px;">
            <div class="field" style="margin-bottom:4px;">
              <label for="draft-date">Exam Date</label>
              <input id="draft-date" class="input" type="date" value="${esc(d.scheduledDate || "")}" data-bind="scheduledDate" />
            </div>
            <div class="field" style="margin-bottom:4px;">
              <label for="draft-syllabus">Next-Test Syllabus</label>
              <input id="draft-syllabus" class="input" value="${esc(d.syllabusNotes || "")}" placeholder="e.g., CSOM + Refraction" data-bind="syllabusNotes" />
            </div>
          </div>
          <div class="switch-row" style="margin-bottom:10px;">
            <div>
              <strong style="font-size:14px;">Assign to Student Immediately</strong>
              <div class="muted">Visible in Student Portal when enabled</div>
            </div>
            <label class="switch">
              <input type="checkbox" ${d.isAssigned ? "checked" : ""} data-action="draft-assign-toggle" />
              <span class="slider"></span>
            </label>
          </div>
          <div>
            <strong style="font-size:14px;">Student Result Release</strong>
            <div class="muted" style="margin-bottom:8px;">Reveal marks only, full answer key, or hold until Admin releases</div>
            <div class="chip-scroll" style="margin-bottom:0;">
              ${[
                [RESULT_VISIBILITY.HIDDEN, "Hold (Admin Releases)"],
                [RESULT_VISIBILITY.MARKS_ONLY, "Marks Only"],
                [RESULT_VISIBILITY.FULL_KEY, "Marks + Answer Key"]
              ].map(([vis, label]) => `
                <button class="filter-chip ${normalizeVisibility(d.resultVisibility) === vis ? "active" : ""}" data-action="pick-visibility" data-vis="${vis}">${label}</button>
              `).join("")}
            </div>
          </div>
        </div>

        <div class="card stack-sm" style="margin-bottom:14px;">
          <div class="row-between" style="align-items:flex-start;">
            <div style="flex:1;">
              <strong style="font-family:var(--font-display);">Bulk Paste / PDF Paper Parser</strong>
              <div class="muted">Import a PDF/TXT paper or paste MCQs (supports inline A)..B).. options &amp; end Answer Key)</div>
            </div>
            <button class="btn btn-ghost btn-sm" data-action="load-sample">Sample</button>
          </div>

          <input id="pdf-upload-input" type="file" accept=".pdf,.txt,application/pdf,text/plain" style="display:none;" />
          <div class="row-gap">
            <button class="btn btn-secondary btn-sm" style="flex:1;" data-action="trigger-pdf-upload">📄 Import PDF / TXT File</button>
          </div>

          <textarea id="bulk-textarea" class="textarea" placeholder="1. Question stem...\nA) Option 1  B) Option 2\nC) Option 3  D) Option 4\nAns: B\nExp: Clinical explanation...\n\nOr put an 'Answer Key' section at the bottom: 1. B  2. C">${esc(d.bulkInput)}</textarea>

          <div class="row-gap">
            <button class="btn btn-primary" style="flex:1;" data-action="parse-bulk">✨ Parse & Append</button>
            <button class="btn btn-outline" data-action="add-single-q">＋ Type 1 MCQ</button>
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

  function candidateMetaText(a) {
    const parts = [];
    if (a.studentSection) parts.push(`Sec ${a.studentSection}`);
    if (a.studentState) parts.push(a.studentState);
    if (a.studentRollNumber) parts.push(`#${a.studentRollNumber}`);
    return parts.join(" • ");
  }

  function renderAttemptCardHtml(a, isAdmin) {
    const vis = normalizeVisibility(a.resultVisibility);
    const showMarks = isAdmin || vis !== RESULT_VISIBILITY.HIDDEN;
    const acc = attemptAccuracyPercent(a);
    const hasCandidate = Boolean(a.studentName || a.studentSection || a.studentState || a.studentRollNumber);

    return `
      <div class="card stack-sm" style="cursor:pointer;" data-action="open-breakdown" data-id="${esc(a.id)}">
        ${hasCandidate ? `
          <div class="row-gap" style="padding-bottom:8px; border-bottom:1px solid var(--outline-variant);">
            ${avatarHtml(a.studentName || "Candidate", a.studentPhotoBase64, "avatar-sm")}
            <div style="min-width:0; flex:1;">
              <div style="font-weight:700; font-size:13px;">${esc(a.studentName || "Candidate")}</div>
              ${candidateMetaText(a) ? `<div class="muted" style="font-size:11px;">${esc(candidateMetaText(a))}</div>` : ""}
            </div>
          </div>
        ` : ""}
        <div class="row-between" style="align-items:flex-start;">
          <div style="flex:1;">
            <span class="chip chip-subject" style="margin-bottom:6px;">${esc(a.subjectTag)}</span>
            <div style="font-family:var(--font-display); font-weight:700; font-size:16px;">${esc(a.testTitle)}</div>
            <div class="muted">${formatTimestamp(a.submittedAt)} • ${formatDurationReadable(a.timeSpentSeconds)}</div>
          </div>
          ${showMarks ? `
            <div style="background:var(--primary-container); color:var(--on-primary-container); padding:8px 12px; border-radius:12px; text-align:right;">
              <div class="mono" style="font-weight:700; font-size:16px;">${a.score}/${a.maxScore}</div>
              <div style="font-size:11px;">${acc}% acc</div>
            </div>
          ` : `
            <div style="background:var(--surface-variant); color:var(--on-surface-muted); padding:8px 12px; border-radius:12px; text-align:right;">
              <div style="font-weight:700; font-size:13px;">Pending</div>
              <div style="font-size:11px;">Admin Hold</div>
            </div>
          `}
        </div>
        ${showMarks ? `
          <div class="row-between" style="flex-wrap:wrap; font-size:12px; font-weight:600;">
            <div class="row-gap" style="flex-wrap:wrap;">
              <span style="color:var(--mint);">Correct: ${a.correctCount} (+${a.correctCount * 4})</span>
              <span style="color:var(--crimson);">Wrong: ${a.incorrectCount} (-${a.incorrectCount})</span>
              <span style="color:var(--on-surface-muted);">Skipped: ${a.unattemptedCount}</span>
            </div>
            ${!isAdmin ? `<span style="color:var(--primary); font-size:11px;">${vis === RESULT_VISIBILITY.MARKS_ONLY ? "Key Held" : "Key Released"}</span>` : ""}
          </div>
        ` : `
          <div class="muted">${a.totalQuestions} Questions • Marks &amp; answer key held by Admin</div>
        `}
        ${isAdmin ? `
          <div style="padding-top:4px; border-top:1px solid var(--outline-variant);">
            <div class="muted" style="font-size:11px; margin-bottom:6px;">Student Visibility:</div>
            <div class="chip-scroll" style="margin-bottom:0;">
              ${[
                [RESULT_VISIBILITY.HIDDEN, "Hidden"],
                [RESULT_VISIBILITY.MARKS_ONLY, "Marks Only"],
                [RESULT_VISIBILITY.FULL_KEY, "Full Key"]
              ].map(([mode, lbl]) => `
                <button class="filter-chip ${vis === mode ? "active" : ""}" data-action="set-attempt-vis" data-id="${esc(a.id)}" data-vis="${mode}">${lbl}</button>
              `).join("")}
            </div>
          </div>
        ` : ""}
      </div>
    `;
  }

  function renderRankCardHtml(attempt, rank, profileState, showSetupBtn) {
    return `
      <div class="card stack-sm" style="margin-bottom:14px;">
        <div>
          <strong style="font-family:var(--font-display); font-size:16px;">🌐 State vs National / Cohort Rank</strong>
          <div class="muted">Paper: ${esc(attempt.testTitle)}</div>
        </div>
        <div class="rank-grid">
          <div class="rank-box cohort">
            <div style="font-size:11px; font-weight:700;">All-Cohort Rank</div>
            <div class="mono" style="font-size:22px; font-weight:700; margin:2px 0;">#${rank.cohortRank} / ${rank.cohortTotal}</div>
            <div style="font-size:11px; opacity:0.85;">${rank.cohortTotal === 1 ? "Only you synced so far" : "Synced candidates"}</div>
          </div>
          <div class="rank-box state">
            <div style="font-size:11px; font-weight:700;">${esc(rank.stateName ? `${rank.stateName} Rank` : "State Rank")}</div>
            <div class="mono" style="font-size:22px; font-weight:700; margin:2px 0;">${rank.stateRank ? `#${rank.stateRank} / ${rank.stateTotal}` : "Set State"}</div>
            <div style="font-size:11px; opacity:0.85;">${rank.stateName ? "Within-state peers" : "Edit Profile to track"}</div>
          </div>
        </div>
        ${rank.sectionRank ? `
          <div class="muted" style="font-size:12px;">Section Rank (Sec ${esc(rank.sectionName)}): <strong>#${rank.sectionRank} / ${rank.sectionTotal}</strong></div>
        ` : ""}
        <div class="badge-tier">
          <span style="font-size:20px;">🏆</span>
          <div>
            <div style="font-weight:700; font-size:13px;">NEET-PG Benchmark: ${esc(rank.bandLabel)}</div>
            <div style="font-size:12px; opacity:0.88;">${esc(rank.bandDescription)}</div>
          </div>
        </div>
        ${rank.cohortTotal === 1 ? `<div class="muted" style="font-size:12px;">Tip: Connect Firebase Cloud Sync across batchmates to compare real State vs All-Cohort ranks on this paper.</div>` : ""}
        ${showSetupBtn && !String(profileState || "").trim() ? `
          <button class="btn btn-primary btn-sm btn-block" data-action="open-profile">Set Your State in Official Profile</button>
        ` : ""}
      </div>
    `;
  }

  function renderStudentSchedule(assigned) {
    const schedule = window.MEDPREP_STUDY_SCHEDULE || { weeks: [] };
    const refIso = todayIso();
    const nextScheduleTest = findNextTestDay(schedule, refIso);
    const todayStudy = findTodayOrNextStudyDay(schedule, refIso);
    const nextAssigned = assigned
      .filter((t) => t.scheduledDate && t.scheduledDate >= refIso)
      .slice()
      .sort((a, b) => a.scheduledDate.localeCompare(b.scheduledDate))[0] || null;

    let targetDate = "";
    if (nextAssigned && nextScheduleTest) targetDate = nextAssigned.scheduledDate <= nextScheduleTest.dateIso ? nextAssigned.scheduledDate : nextScheduleTest.dateIso;
    else if (nextAssigned) targetDate = nextAssigned.scheduledDate;
    else if (nextScheduleTest) targetDate = nextScheduleTest.dateIso;

    const daysLeft = daysBetweenIso(refIso, targetDate);
    let countdownLabel = "6-Month Plan";
    if (daysLeft !== null) {
      if (daysLeft < 0) countdownLabel = "Completed Plan";
      else if (daysLeft === 0) countdownLabel = "TEST TODAY";
      else if (daysLeft === 1) countdownLabel = "TOMORROW (1 Day Left)";
      else countdownLabel = `IN ${daysLeft} DAYS`;
    }

    const useAssignedNext = Boolean(nextAssigned && (!nextScheduleTest || nextAssigned.scheduledDate <= nextScheduleTest.dateIso));
    const nextTitle = useAssignedNext
      ? nextAssigned.title
      : nextScheduleTest
        ? `${formatTestKindLabel(nextScheduleTest.testKind)}: ${nextScheduleTest.dateLabel}`
        : "6-Month NEET-PG Study Plan";
    const nextSyllabus = useAssignedNext
      ? (nextAssigned.syllabusNotes || nextAssigned.subjectTag)
      : (nextScheduleTest ? nextScheduleTest.mainTopic : "");

    const readyTest = nextAssigned || (nextScheduleTest ? assigned.find((t) => t.scheduledDate === nextScheduleTest.dateIso) : null);
    const doneSet = new Set(state.completedChecklist || []);
    const totalSubtopics = (schedule.weeks || []).reduce((acc, w) => acc + (w.days || []).reduce((s, d) => s + (d.subtopics || []).length, 0), 0);

    let visibleWeeks = schedule.weeks || [];
    if (state.scheduleFilter === "weekend") {
      visibleWeeks = visibleWeeks
        .map((w) => ({ ...w, days: (w.days || []).filter((d) => d.isTestDay) }))
        .filter((w) => w.days.length > 0);
    } else if (state.scheduleFilter === "daily") {
      visibleWeeks = visibleWeeks
        .map((w) => ({ ...w, days: (w.days || []).filter((d) => !d.isTestDay) }))
        .filter((w) => w.days.length > 0);
    } else if (state.scheduleFilter === "next") {
      const target = todayStudy ? todayStudy.dateIso : refIso;
      const upcoming = visibleWeeks.filter((w) => w.endDate >= target);
      visibleWeeks = (upcoming.length > 0 ? upcoming : visibleWeeks).slice(0, 3);
    }

    return `
      <div class="stack-md">
        <div class="countdown-banner">
          <div class="row-between">
            <span class="hero-badge" style="margin:0;">⏱ ${esc(countdownLabel)}</span>
            ${totalSubtopics > 0 ? `<span style="font-size:12px; opacity:0.9;">${doneSet.size} / ${totalSubtopics} checklist</span>` : ""}
          </div>
          <h2 class="hero-title" style="margin:0;">${esc(nextTitle)}</h2>
          ${nextSyllabus ? `<div style="font-size:13px; opacity:0.94;"><strong>Next Test Syllabus:</strong> ${esc(nextSyllabus)}</div>` : ""}
          ${todayStudy ? `
            <div style="background:rgba(255,255,255,0.14); border-radius:12px; padding:10px 12px;">
              <div style="font-size:11px; font-weight:700; color:#FDE68A;">Today / Next Session (${esc(todayStudy.dateLabel)} • ${esc(todayStudy.subject)})</div>
              <div style="font-size:13px; margin-top:2px;">${esc(todayStudy.mainTopic)}</div>
            </div>
          ` : ""}
          ${readyTest ? `
            <button class="btn btn-outline btn-block" style="background:#FFFFFF; color:#0D5C63; border:none;" data-action="start-exam" data-id="${esc(readyTest.id)}">
              ▶ Start Assigned Test (${readyTest.questions.length} MCQs)
            </button>
          ` : ""}
        </div>

        <div class="chip-scroll" style="margin-bottom:0;">
          ${[
            ["next", "Today & Next"],
            ["weekend", "Weekend & Monthly"],
            ["daily", "Daily Topics"],
            ["all", "All 26 Weeks"]
          ].map(([k, lbl]) => `
            <button class="filter-chip ${state.scheduleFilter === k ? "active" : ""}" data-action="schedule-filter" data-filter="${k}">${lbl}</button>
          `).join("")}
        </div>

        ${visibleWeeks.map((week, wIdx) => {
          const hasStored = Object.prototype.hasOwnProperty.call(state.expandedWeeks, week.weekNumber);
          const isExpanded = hasStored
            ? Boolean(state.expandedWeeks[week.weekNumber])
            : (state.scheduleFilter === "next" && wIdx === 0);
          const weekTotal = (week.days || []).reduce((s, d) => s + (d.subtopics || []).length, 0);
          const weekDone = (week.days || []).reduce((s, d) =>
            s + (d.subtopics || []).filter((_, i) => doneSet.has(checklistItemKey(d.dateIso, i))).length, 0);

          return `
            <div class="schedule-week stack-sm">
              <button class="schedule-week-btn" data-action="toggle-week" data-week="${week.weekNumber}" data-expanded="${isExpanded ? "1" : "0"}">
                <div style="flex:1; min-width:0;">
                  <strong style="font-family:var(--font-display); font-size:14px;">${esc(week.label)}</strong>
                  <div class="muted" style="font-size:12px;">${weekDone} / ${weekTotal} subtopics completed</div>
                </div>
                <span style="font-weight:700; color:var(--primary); font-size:14px;">${isExpanded ? "▲" : "▼"}</span>
              </button>
              ${isExpanded ? `
                <div class="stack-sm">
                  ${(week.days || []).map((day) => {
                    const matched = assigned.find((t) => t.scheduledDate && t.scheduledDate === day.dateIso);
                    return `
                      <div class="schedule-day-block">
                        <div class="row-between" style="flex-wrap:wrap;">
                          <div class="row-gap" style="flex-wrap:wrap;">
                            <strong style="font-size:13px;">📅 ${esc(day.dateLabel)} (${esc(day.dayOfWeek.slice(0, 3))})</strong>
                            ${day.dateIso === refIso ? `<span class="chip chip-assigned">TODAY</span>` : ""}
                          </div>
                          <div class="row-gap" style="flex-wrap:wrap;">
                            <span class="chip chip-subject">${esc(day.subject)}</span>
                            ${day.isTestDay || day.plannedMcqs > 0 ? `<span class="chip ${day.isTestDay ? "chip-review" : "chip-category"}">${day.plannedMcqs > 0 ? `${day.plannedMcqs} MCQs` : esc(formatTestKindLabel(day.testKind))}</span>` : ""}
                          </div>
                        </div>
                        <div style="font-size:14px; font-weight:600;">${esc(day.mainTopic)}</div>
                        <div>
                          ${(day.subtopics || []).map((sub, idx) => {
                            const key = checklistItemKey(day.dateIso, idx);
                            const checked = doneSet.has(key);
                            return `
                              <label class="checklist-row ${checked ? "done" : ""}">
                                <input type="checkbox" ${checked ? "checked" : ""} data-action="toggle-checklist" data-key="${esc(key)}" />
                                <span>${esc(sub)}</span>
                              </label>
                            `;
                          }).join("")}
                        </div>
                        ${matched ? `
                          <button class="btn btn-primary btn-sm btn-block" data-action="start-exam" data-id="${esc(matched.id)}">
                            ▶ Start Assigned: ${esc(matched.title)}
                          </button>
                        ` : ""}
                      </div>
                    `;
                  }).join("")}
                </div>
              ` : ""}
            </div>
          `;
        }).join("")}
      </div>
    `;
  }

  function renderProgressionSvgChart(points) {
    if (!points || points.length === 0) return "";
    const W = 320;
    const H = 130;
    const padX = 18;
    const padY = 14;
    const w = W - padX * 2;
    const h = H - padY * 2;
    const coords = points.map((p, idx) => {
      const x = points.length === 1 ? padX + w / 2 : padX + (idx * w) / (points.length - 1);
      const pct = Math.max(0, Math.min(100, p.scorePercent));
      const y = padY + h * (1 - pct / 100);
      return { x: Number(x.toFixed(1)), y: Number(y.toFixed(1)), p };
    });

    const gridLines = [0.25, 0.5, 0.75, 1].map((f) => {
      const y = (padY + h * (1 - f)).toFixed(1);
      return `<line x1="${padX}" y1="${y}" x2="${W - padX}" y2="${y}" stroke="var(--outline-variant)" stroke-width="1" />`;
    }).join("");

    const linePts = coords.map((c) => `${c.x},${c.y}`).join(" ");
    const areaPts = coords.length >= 2
      ? `${coords[0].x},${padY + h} ${linePts} ${coords[coords.length - 1].x},${padY + h}`
      : "";

    return `
      <div class="chart-wrap">
        <svg viewBox="0 0 ${W} ${H}" style="width:100%; height:auto; display:block;" role="img" aria-label="Score progression chart">
          ${gridLines}
          ${areaPts ? `<polygon points="${areaPts}" fill="var(--primary)" fill-opacity="0.14" />` : ""}
          ${coords.length >= 2 ? `<polyline points="${linePts}" fill="none" stroke="var(--primary)" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" />` : ""}
          ${coords.map((c) => `
            <circle cx="${c.x}" cy="${c.y}" r="5.5" fill="var(--surface)" stroke="var(--mint)" stroke-width="2.5" />
          `).join("")}
        </svg>
      </div>
      <div class="row-between" style="flex-wrap:wrap; font-size:11px; color:var(--on-surface-muted); margin-top:4px;">
        ${points.slice(-6).map((p) => `<span class="mono">${esc(p.label)}: ${p.scorePercent}%</span>`).join("")}
      </div>
    `;
  }

  function renderStudentProgress(personalAttempts) {
    const progress = computeStudentProgress(state.attempts, state.studentProfile.studentId);
    const latestReleased = personalAttempts
      .filter((a) => normalizeVisibility(a.resultVisibility) !== RESULT_VISIBILITY.HIDDEN)
      .slice()
      .sort((a, b) => (b.submittedAt || 0) - (a.submittedAt || 0))[0] || null;
    const latestRank = latestReleased ? computeRankSummary(latestReleased, state.attempts) : null;

    if (progress.releasedCount === 0) {
      return `
        <div class="card stack-sm" style="text-align:center; padding:28px;">
          <div style="font-size:32px;">📈</div>
          <strong>${progress.totalSubmittedCount > 0 ? "Results Held by Admin" : "No Released Progress Data Yet"}</strong>
          <p class="muted" style="margin:0;">
            ${progress.totalSubmittedCount > 0
              ? `You have ${progress.totalSubmittedCount} submitted test(s). Your score progression, subject mastery, and State/Cohort ranks will appear once Admin releases marks.`
              : "Complete an assigned test and once Admin releases marks, your score progression, subject accuracy, and State/Cohort ranks will appear here."}
          </p>
        </div>
      `;
    }

    const delta = progress.latestDeltaPercent;
    const deltaText = delta === null ? "Baseline" : (delta > 0 ? `+${delta}%` : `${delta}%`);
    const deltaColor = delta === null ? "var(--primary)" : (delta >= 0 ? "var(--mint)" : "var(--crimson)");

    return `
      <div class="stack-md">
        <div class="stats-row" style="margin-bottom:0;">
          <div class="stat-card">
            <div class="stat-lbl">Avg Score</div>
            <div class="stat-val">${progress.averageScorePercent}%</div>
            <div class="stat-lbl">${progress.releasedCount} released</div>
          </div>
          <div class="stat-card">
            <div class="stat-lbl">Avg Accuracy</div>
            <div class="stat-val">${progress.averageAccuracyPercent}%</div>
            <div class="stat-lbl">Attempted Qs</div>
          </div>
          <div class="stat-card">
            <div class="stat-lbl">Score Trend</div>
            <div class="stat-val" style="color:${deltaColor};">${deltaText}</div>
            <div class="stat-lbl">${delta === null ? "Need 2+ tests" : "vs previous"}</div>
          </div>
        </div>

        <div class="card stack-sm">
          <div class="row-between">
            <div>
              <strong style="font-family:var(--font-display); font-size:16px;">Score Progression (%)</strong>
              <div class="muted">${progress.points.length} released test(s)</div>
            </div>
            <span class="chip chip-assigned mono">Latest ${progress.points[progress.points.length - 1].scorePercent}%</span>
          </div>
          ${renderProgressionSvgChart(progress.points)}
        </div>

        ${progress.latestWrongAttemptId && progress.releasedWrongCount > 0 ? `
          <div class="card stack-sm" style="background:var(--crimson-container); border-color:rgba(198,40,40,0.3);">
            <strong style="color:var(--on-crimson-container); font-family:var(--font-display);">📖 Learn from Wrong Answers</strong>
            <div style="font-size:13px; color:var(--on-crimson-container);">
              You have ${progress.releasedWrongCount} wrong answer(s) across released papers with full clinical explanations.
            </div>
            <button class="btn btn-danger btn-block" data-action="review-wrong-answers" data-id="${esc(progress.latestWrongAttemptId)}">
              Review Wrong Answers &amp; Explanations
            </button>
          </div>
        ` : ""}

        ${latestRank && latestReleased ? renderRankCardHtml(latestReleased, latestRank, state.studentProfile.state, true) : ""}

        ${progress.subjectStats.length > 0 ? `
          <div class="stack-sm">
            <strong style="font-family:var(--font-display); font-size:16px;">Subject-Wise Accuracy</strong>
            ${progress.subjectStats.map((s) => {
              const needsFocus = s.accuracyPercent < 60 && (s.correctCount + s.incorrectCount) > 0;
              return `
                <div class="card stack-sm">
                  <div class="row-between">
                    <div class="row-gap" style="flex-wrap:wrap;">
                      <strong style="font-size:14px;">${esc(s.subject)}</strong>
                      ${needsFocus ? `<span class="chip chip-wrong">Needs Revision</span>` : ""}
                    </div>
                    <span class="mono" style="font-weight:700; color:${s.accuracyPercent >= 70 ? "var(--mint)" : "var(--primary)"};">${s.accuracyPercent}%</span>
                  </div>
                  <div class="progress-track">
                    <div class="progress-fill ${s.accuracyPercent >= 70 ? "good" : ""}" style="width:${Math.max(0, Math.min(100, s.accuracyPercent))}%;"></div>
                  </div>
                  <div class="muted" style="font-size:12px;">Correct: ${s.correctCount} • Wrong: ${s.incorrectCount} • Skipped: ${s.unattemptedCount} (${s.totalQuestions} MCQs)</div>
                </div>
              `;
            }).join("")}
          </div>
        ` : ""}
      </div>
    `;
  }

  function renderStudent() {
    const p = state.studentProfile;
    const assigned = state.tests.filter((t) => t.isAssigned);
    const personalAttempts = state.attempts.filter((a) => !p.studentId || !a.studentId || a.studentId === p.studentId);
    const releasedAttempts = personalAttempts.filter((a) => normalizeVisibility(a.resultVisibility) !== RESULT_VISIBILITY.HIDDEN);
    const best = releasedAttempts.reduce((acc, a) => (!acc || a.score > acc.score ? a : acc), null);
    const meta = [p.section ? `Sec ${p.section}` : "", p.state || "", p.rollNumber ? `Roll #${p.rollNumber}` : ""].filter(Boolean).join(" • ");

    let bodyHtml = "";
    if (state.studentTab === "assigned") {
      bodyHtml = `
        ${installBannerHtml()}
        <button class="id-card ${isProfileComplete(p) ? "" : "incomplete"}" style="margin-bottom:14px;" data-action="open-profile">
          ${avatarHtml(p.name, p.photoBase64, "")}
          <div style="flex:1; min-width:0;">
            <div style="font-family:var(--font-display); font-weight:700; font-size:15px;">
              ${esc(p.name || "Set Official Candidate Profile")} ${isProfileComplete(p) ? "✓" : ""}
            </div>
            <div class="muted" style="font-size:12px;">
              ${esc(meta || "Add Name, Section, State & Photo for official scorecards & ranks")}
            </div>
          </div>
          <span class="chip ${isProfileComplete(p) ? "chip-assigned" : "chip-subject"}">${isProfileComplete(p) ? "Edit" : "Setup"}</span>
        </button>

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
            const latest = personalAttempts.find((a) => a.testId === t.id);
            const latestHidden = latest && normalizeVisibility(latest.resultVisibility) === RESULT_VISIBILITY.HIDDEN;
            return `
              <div class="card stack-sm">
                <div class="row-between" style="flex-wrap:wrap;">
                  <div class="row-gap" style="flex-wrap:wrap;">
                    <span class="chip chip-subject">${esc(t.subjectTag)}</span>
                    <span class="chip chip-category">${esc(categoryLabel(t.testCategory))}</span>
                  </div>
                  ${latest ? `<span class="chip ${latestHidden ? "chip-draft" : "chip-assigned"}">${latestHidden ? "Submitted • Pending" : `Last: ${latest.score}/${latest.maxScore}`}</span>` : ""}
                </div>
                <strong style="font-family:var(--font-display); font-size:17px;">${esc(t.title)}</strong>
                ${t.syllabusNotes ? `<div class="muted" style="font-size:12px;">Syllabus: ${esc(t.syllabusNotes)}</div>` : ""}
                <div class="muted">📝 ${t.questions.length} MCQs • ⏱ ${t.durationMinutes} min${t.scheduledDate ? ` • 📅 ${esc(t.scheduledDate)}` : ""}</div>
                <button class="btn btn-primary btn-block" data-action="start-exam" data-id="${esc(t.id)}">
                  ▶ ${latest ? "Retake CBT Exam" : "Start CBT Exam"}
                </button>
              </div>
            `;
          }).join("")}
        </div>
      `;
    } else if (state.studentTab === "schedule") {
      bodyHtml = renderStudentSchedule(assigned);
    } else if (state.studentTab === "progress") {
      bodyHtml = renderStudentProgress(personalAttempts);
    } else {
      bodyHtml = `
        <div class="stack-md">
          ${personalAttempts.length === 0 ? `
            <div class="card" style="text-align:center; padding:28px;">
              <strong>No Completed Tests Yet</strong>
              <p class="muted">Take an assigned test to see your +4/-1 score and clinical explanations.</p>
            </div>
          ` : personalAttempts.map((a) => renderAttemptCardHtml(a, false)).join("")}
        </div>
      `;
    }

    return `
      <div class="topbar">
        <div class="topbar-inner">
          <div class="topbar-left">
            <button style="background:none; border:none; padding:0; cursor:pointer;" data-action="open-profile" aria-label="Candidate Profile">
              ${avatarHtml(p.name, p.photoBase64, "avatar-sm")}
            </button>
            <div style="min-width:0;">
              <h1 class="topbar-title">Student Portal</h1>
              <p class="topbar-sub" style="white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">
                ${esc(p.name ? `${p.name}${p.section ? ` (${p.section})` : ""}` : "Tap avatar to set Profile")}
              </p>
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
            <span>📋</span><span>Tests (${assigned.length})</span>
          </button>
          <button class="nav-item ${state.studentTab === "schedule" ? "active" : ""}" data-action="student-tab" data-tab="schedule">
            <span>📅</span><span>Schedule</span>
          </button>
          <button class="nav-item ${state.studentTab === "progress" ? "active" : ""}" data-action="student-tab" data-tab="progress">
            <span>📊</span><span>Progress</span>
          </button>
          <button class="nav-item ${state.studentTab === "results" ? "active" : ""}" data-action="student-tab" data-tab="results">
            <span>📈</span><span>Results (${personalAttempts.length})</span>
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

    const isAdmin = state.role === "admin";
    const vis = normalizeVisibility(a.resultVisibility);
    const showMarks = isAdmin || vis !== RESULT_VISIBILITY.HIDDEN;
    const showKey = isAdmin || vis === RESULT_VISIBILITY.FULL_KEY;

    const headerTitle = !showMarks ? "Submission Receipt" : !showKey ? "Score Summary" : "Scorecard & Key";

    if (!showMarks) {
      return `
        <div class="topbar">
          <div class="topbar-inner">
            <div class="topbar-left">
              <button class="icon-btn" data-action="back-home" aria-label="Back">←</button>
              <div style="min-width:0;">
                <h1 class="topbar-title">${headerTitle}</h1>
                <p class="topbar-sub" style="white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${esc(a.testTitle)}</p>
              </div>
            </div>
          </div>
        </div>
        <div class="container">
          <div class="card stack-sm" style="text-align:center; padding:26px;">
            <div style="font-size:32px;">🔒</div>
            <strong style="font-family:var(--font-display); font-size:20px;">Test Submitted Successfully</strong>
            <div><span class="chip chip-subject">${esc(a.subjectTag)}</span></div>
            <div class="muted">${a.totalQuestions} Questions • Submitted ${formatTimestamp(a.submittedAt)}</div>
            <div class="muted">Time taken: ${formatDurationReadable(a.timeSpentSeconds)}</div>
            <div class="explanation-box" style="text-align:left;">
              Your answers are saved. Marks and the answer key are currently held by the Admin and will appear here once released.
            </div>
          </div>
        </div>
      `;
    }

    const markedSet = new Set(a.markedForReview || []);
    const acc = a.correctCount + a.incorrectCount === 0
      ? 0
      : Math.round((a.correctCount * 100) / (a.correctCount + a.incorrectCount));

    const filtered = showKey
      ? a.questionsSnapshot
          .map((q, idx) => ({ q, idx }))
          .filter(({ q }) => {
            const chosen = a.answers[q.id];
            if (state.breakdownFilter === "correct") return chosen === q.correctIndex;
            if (state.breakdownFilter === "incorrect") return chosen !== undefined && chosen !== q.correctIndex;
            if (state.breakdownFilter === "skipped") return chosen === undefined;
            if (state.breakdownFilter === "marked") return markedSet.has(q.id);
            return true;
          })
      : [];

    const rankSummary = showMarks ? computeRankSummary(a, state.attempts) : null;
    const hasCandidate = Boolean(a.studentName || a.studentSection || a.studentState || a.studentRollNumber);

    return `
      <div class="topbar">
        <div class="topbar-inner">
          <div class="topbar-left">
            <button class="icon-btn" data-action="back-home" aria-label="Back">←</button>
            <div style="min-width:0;">
              <h1 class="topbar-title">${headerTitle}</h1>
              <p class="topbar-sub" style="white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${esc(a.testTitle)}</p>
            </div>
          </div>
        </div>
      </div>

      <div class="container">
        ${hasCandidate ? `
          <div class="card row-gap" style="margin-bottom:14px;">
            ${avatarHtml(a.studentName || "Candidate", a.studentPhotoBase64, "")}
            <div style="flex:1; min-width:0;">
              <div style="font-weight:700; font-size:15px;">${esc(a.studentName || "Candidate")}</div>
              ${candidateMetaText(a) ? `<div class="muted">${esc(candidateMetaText(a))}</div>` : ""}
            </div>
          </div>
        ` : ""}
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

        ${rankSummary ? renderRankCardHtml(a, rankSummary, state.studentProfile.state, false) : ""}

        ${!showKey ? `
          <div class="card stack-sm">
            <strong style="font-family:var(--font-display); font-size:16px;">🔒 Answer Key &amp; Explanations Held</strong>
            <div class="muted">
              Your Admin has released your marks only. Individual questions, right/wrong answers, and clinical explanations are hidden until Admin releases the Full Key.
            </div>
          </div>
        ` : `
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
        `}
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
      return;
    }

    if (state.modal === "profile") {
      const p = state.profileDraft || state.studentProfile;
      root.innerHTML = `
        <div class="modal-backdrop" data-action="close-modal-backdrop">
          <div class="modal-sheet stack-sm">
            <div class="row-between">
              <div>
                <h2 style="font-family:var(--font-display); font-size:18px; margin:0;">Official Candidate Profile</h2>
                <div class="muted">Shown on exam papers &amp; State/National ranks</div>
              </div>
              <button class="icon-btn" data-action="close-modal" aria-label="Close">✕</button>
            </div>
            <div class="row-gap" style="margin:4px 0;">
              ${avatarHtml(p.name, p.photoBase64, "avatar-lg")}
              <div class="stack-sm" style="gap:6px;">
                <input id="profile-photo-input" type="file" accept="image/*" style="display:none;" />
                <button class="btn btn-outline btn-sm" data-action="trigger-photo-upload">📷 ${p.photoBase64 ? "Change Photo" : "Upload Photo"}</button>
                ${p.photoBase64 ? `<button class="btn btn-ghost btn-sm" style="justify-content:flex-start; padding-left:4px; color:var(--crimson);" data-action="remove-photo">Remove Photo</button>` : ""}
              </div>
            </div>
            <div class="field"><label for="prof-name">Student Full Name *</label><input id="prof-name" class="input" placeholder="e.g., Dr. Ananya Sharma" value="${esc(p.name)}" /></div>
            <div style="display:grid; grid-template-columns: 1fr 1fr; gap:10px;">
              <div class="field"><label for="prof-section">Section / Batch *</label><input id="prof-section" class="input" placeholder="e.g., Batch A" value="${esc(p.section)}" /></div>
              <div class="field"><label for="prof-roll">Roll No.</label><input id="prof-roll" class="input" placeholder="e.g., 3104" value="${esc(p.rollNumber)}" /></div>
            </div>
            <div class="field">
              <label for="prof-state">State / UT (for State Rank) *</label>
              <input id="prof-state" class="input" list="indian-states-list" placeholder="Select or type state" value="${esc(p.state)}" />
              <datalist id="indian-states-list">
                ${INDIAN_STATES.map((st) => `<option value="${esc(st)}"></option>`).join("")}
              </datalist>
            </div>
            <div class="row-gap">
              <button class="btn btn-outline" style="flex:1;" data-action="close-modal">Cancel</button>
              <button class="btn btn-primary" style="flex:1.4;" data-action="save-profile">Save Profile</button>
            </div>
          </div>
        </div>
      `;
      return;
    }

    if (state.modal === "schedule_picker") {
      const schedule = window.MEDPREP_STUDY_SCHEDULE || { weeks: [] };
      const allDays = (schedule.weeks || []).flatMap((w) => w.days || []);
      const filteredDays = state.schedulePickerTab === "tests" ? allDays.filter((d) => d.isTestDay) : allDays;
      root.innerHTML = `
        <div class="modal-backdrop" data-action="close-modal-backdrop">
          <div class="modal-sheet stack-sm">
            <div class="row-between">
              <div>
                <h2 style="font-family:var(--font-display); font-size:18px; margin:0;">Fill from 6-Month Schedule</h2>
                <div class="muted">Tap a day to pre-fill date, category &amp; syllabus</div>
              </div>
              <button class="icon-btn" data-action="close-modal" aria-label="Close">✕</button>
            </div>
            <div class="chip-scroll" style="margin-bottom:4px;">
              <button class="filter-chip ${state.schedulePickerTab === "tests" ? "active" : ""}" data-action="schedule-picker-tab" data-tab="tests">Weekend / Grand Tests</button>
              <button class="filter-chip ${state.schedulePickerTab === "all" ? "active" : ""}" data-action="schedule-picker-tab" data-tab="all">All ${allDays.length} Days</button>
            </div>
            <div class="stack-sm" style="max-height:52dvh; overflow-y:auto;">
              ${filteredDays.map((day) => `
                <button class="card stack-sm" style="text-align:left; cursor:pointer; padding:12px;" data-action="apply-schedule-day" data-iso="${esc(day.dateIso)}">
                  <div class="row-between">
                    <strong style="font-size:13px;">${esc(day.dateLabel)} (${esc(day.dayOfWeek.slice(0, 3))})</strong>
                    <span class="chip ${day.isTestDay ? "chip-review" : "chip-subject"}">${esc(formatTestKindLabel(day.testKind))}</span>
                  </div>
                  <div style="font-size:13px; font-weight:600;">${esc(day.subject)}: ${esc(day.mainTopic)}</div>
                  ${day.plannedMcqs > 0 ? `<div class="muted" style="font-size:11px;">Planned: ${day.plannedMcqs} MCQs</div>` : ""}
                </button>
              `).join("")}
            </div>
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
    const dateEl = document.getElementById("draft-date");
    const sylEl = document.getElementById("draft-syllabus");
    const bulkEl = document.getElementById("bulk-textarea");
    if (titleEl) state.draftTest.title = titleEl.value;
    if (subjEl) state.draftTest.subjectTag = subjEl.value;
    if (durEl) state.draftTest.durationMinutes = Math.max(5, Math.min(300, parseInt(durEl.value, 10) || 60));
    if (dateEl) state.draftTest.scheduledDate = dateEl.value;
    if (sylEl) state.draftTest.syllabusNotes = sylEl.value;
    if (bulkEl) state.draftTest.bulkInput = bulkEl.value;
  }

  function syncProfileModalInputs() {
    if (!state.profileDraft) return;
    const n = document.getElementById("prof-name");
    const sec = document.getElementById("prof-section");
    const roll = document.getElementById("prof-roll");
    const st = document.getElementById("prof-state");
    if (n) state.profileDraft.name = n.value;
    if (sec) state.profileDraft.section = sec.value;
    if (roll) state.profileDraft.rollNumber = roll.value;
    if (st) state.profileDraft.state = st.value;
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

  document.addEventListener("change", async (e) => {
    if (e.target.id === "profile-photo-input") {
      const file = e.target.files && e.target.files[0];
      if (!file) return;
      try {
        syncProfileModalInputs();
        const encoded = await resizeImageToBase64(file);
        if (state.profileDraft) state.profileDraft.photoBase64 = encoded;
        renderModal();
        showToast("Photo attached");
      } catch (err) {
        showToast(err.message || "Could not process photo");
      }
      e.target.value = "";
      return;
    }

    if (e.target.id === "pdf-upload-input" && state.draftTest) {
      const file = e.target.files && e.target.files[0];
      if (!file) return;
      try {
        showToast(`Reading ${file.name}...`);
        const extracted = await extractTextFromFile(file);
        syncDraftInputs();
        state.draftTest.bulkInput = extracted;
        const res = parseBulkMcqs(extracted, state.draftTest.subjectTag);
        if (res.questions.length > 0) {
          state.draftTest.questions.push(...res.questions);
          state.draftTest.bulkInput = "";
          state.draftTest.parserMsg = `Imported ${res.questions.length} MCQs from ${file.name}.`;
        } else {
          state.draftTest.parserMsg = `Loaded text from ${file.name}. Review & tap Parse & Append.`;
        }
        state.draftTest.warnings = res.warnings;
        render();
      } catch (err) {
        showToast(err.message || "Failed to read file");
      }
      e.target.value = "";
      return;
    }

    const action = e.target.getAttribute("data-action");
    if (action === "toggle-assign") {
      const id = e.target.getAttribute("data-id");
      const assigned = e.target.checked;
      const target = state.tests.find((t) => t.id === id);
      if (target) {
        target.isAssigned = assigned;
        saveLocalData();
        maybeAutoSync(() => {
          const item = state.tests.find((t) => t.id === id);
          if (item) item.isAssigned = assigned;
        });
        render();
      }
    } else if (action === "draft-assign-toggle" && state.draftTest) {
      state.draftTest.isAssigned = e.target.checked;
    } else if (action === "toggle-checklist") {
      const key = e.target.getAttribute("data-key");
      const set = new Set(state.completedChecklist || []);
      if (e.target.checked) set.add(key);
      else set.delete(key);
      state.completedChecklist = Array.from(set);
      saveLocalData();
      render();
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
      maybeAutoSync(() => {
        state.adminPin = next;
      });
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
        resultVisibility: RESULT_VISIBILITY.HIDDEN,
        testCategory: TEST_CATEGORY.WEEKEND,
        scheduledDate: "",
        syllabusNotes: "",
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
        resultVisibility: normalizeVisibility(t.resultVisibility),
        testCategory: normalizeCategory(t.testCategory),
        scheduledDate: t.scheduledDate || "",
        syllabusNotes: t.syllabusNotes || "",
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

    if (action === "pick-category" && state.draftTest) {
      syncDraftInputs();
      state.draftTest.testCategory = normalizeCategory(el.getAttribute("data-cat"));
      render();
      return;
    }

    if (action === "open-schedule-picker" && state.draftTest) {
      syncDraftInputs();
      state.schedulePickerTab = "tests";
      state.modal = "schedule_picker";
      renderModal();
      return;
    }

    if (action === "schedule-picker-tab") {
      state.schedulePickerTab = el.getAttribute("data-tab");
      renderModal();
      return;
    }

    if (action === "apply-schedule-day" && state.draftTest) {
      const iso = el.getAttribute("data-iso");
      const schedule = window.MEDPREP_STUDY_SCHEDULE || { weeks: [] };
      const day = (schedule.weeks || []).flatMap((w) => w.days || []).find((d) => d.dateIso === iso);
      if (day) {
        const k = String(day.testKind || "").toUpperCase();
        const cat = k === "MONTHLY" ? TEST_CATEGORY.MONTHLY
          : k === "FINAL" ? TEST_CATEGORY.GRAND
          : (k === "WEEKEND" || k === "BASELINE") ? TEST_CATEGORY.WEEKEND
          : TEST_CATEGORY.DAILY;
        state.draftTest.testCategory = cat;
        state.draftTest.title = `${formatTestKindLabel(day.testKind)} (${day.dateLabel})`;
        state.draftTest.subjectTag = day.subject.toLowerCase().includes("revision") ? "ENT • Ophthal • PSM • FMT" : day.subject;
        state.draftTest.scheduledDate = day.dateIso;
        state.draftTest.syllabusNotes = day.mainTopic;
        if (day.plannedMcqs > 0) {
          state.draftTest.durationMinutes = Math.max(15, day.plannedMcqs);
        }
      }
      state.modal = null;
      render();
      return;
    }

    if (action === "pick-visibility" && state.draftTest) {
      syncDraftInputs();
      state.draftTest.resultVisibility = normalizeVisibility(el.getAttribute("data-vis"));
      render();
      return;
    }

    if (action === "trigger-pdf-upload") {
      const inp = document.getElementById("pdf-upload-input");
      if (inp) inp.click();
      return;
    }

    if (action === "set-attempt-vis") {
      e.stopPropagation();
      const id = el.getAttribute("data-id");
      const vis = normalizeVisibility(el.getAttribute("data-vis"));
      const target = state.attempts.find((a) => a.id === id);
      if (target) {
        target.resultVisibility = vis;
        saveLocalData();
        maybeAutoSync(() => {
          const item = state.attempts.find((a) => a.id === id);
          if (item) item.resultVisibility = vis;
        });
        showToast(`Student access: ${visibilityLabel(vis)}`);
        render();
      }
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
        resultVisibility: normalizeVisibility(d.resultVisibility),
        testCategory: normalizeCategory(d.testCategory),
        scheduledDate: (d.scheduledDate || "").trim(),
        syllabusNotes: (d.syllabusNotes || "").trim(),
        createdAt: Date.now(),
        questions: d.questions
      };

      state.deletedTestIds = state.deletedTestIds.filter((id) => id !== testObj.id);
      const existingIdx = state.tests.findIndex((t) => t.id === testObj.id);
      if (existingIdx >= 0) state.tests[existingIdx] = testObj;
      else state.tests.unshift(testObj);

      saveLocalData();
      maybeAutoSync(() => {
        state.deletedTestIds = state.deletedTestIds.filter((id) => id !== testObj.id);
        const i = state.tests.findIndex((t) => t.id === testObj.id);
        if (i >= 0) state.tests[i] = testObj;
        else state.tests.unshift(testObj);
      });
      state.draftTest = null;
      state.editingTestId = null;
      state.screen = "admin";
      showToast(`Saved "${testObj.title}"`);
      render();
      return;
    }

    // Student Profile, Schedule, Progress & Exam Actions
    if (action === "open-profile") {
      state.profileDraft = { ...state.studentProfile };
      state.modal = "profile";
      renderModal();
      return;
    }

    if (action === "trigger-photo-upload") {
      const inp = document.getElementById("profile-photo-input");
      if (inp) inp.click();
      return;
    }

    if (action === "remove-photo") {
      syncProfileModalInputs();
      if (state.profileDraft) state.profileDraft.photoBase64 = "";
      renderModal();
      return;
    }

    if (action === "save-profile") {
      syncProfileModalInputs();
      const d = state.profileDraft || {};
      const name = (d.name || "").trim();
      const section = (d.section || "").trim();
      const st = (d.state || "").trim();
      if (!name || !section || !st) {
        showToast("Name, Section, and State are required");
        return;
      }
      state.studentProfile = {
        studentId: state.studentProfile.studentId || uuid(),
        name,
        section,
        state: st,
        rollNumber: (d.rollNumber || "").trim(),
        photoBase64: d.photoBase64 || ""
      };
      state.profileDraft = null;
      state.modal = null;
      saveLocalData();
      showToast("Candidate profile saved");
      render();
      return;
    }

    if (action === "schedule-filter") {
      state.scheduleFilter = el.getAttribute("data-filter");
      render();
      return;
    }

    if (action === "toggle-week") {
      const wk = parseInt(el.getAttribute("data-week"), 10);
      const cur = el.getAttribute("data-expanded") === "1";
      state.expandedWeeks[wk] = !cur;
      render();
      return;
    }

    if (action === "review-wrong-answers") {
      state.breakdownAttemptId = el.getAttribute("data-id");
      state.breakdownFilter = "incorrect";
      state.screen = "breakdown";
      render();
      return;
    }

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
