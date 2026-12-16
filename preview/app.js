(() => {
  "use strict";
  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];
  const sidebar = $("#contextSidebar");
  const overlay = $("#overlay");
  const toast = $("#toast");
  const panels = ["#launcher", "#quickPanel", "#calendarPanel", "#settingsPanel", "#linuxLab"].map(selector => $(selector));
  let linuxVM = null;
  let linuxStarting = false;
  let toastTimer;
  const storage = {
    get(key, fallback = null) {
      try { const value = localStorage.getItem("aurvyon:" + key); return value === null ? fallback : JSON.parse(value); }
      catch { return fallback; }
    },
    set(key, value) {
      try { localStorage.setItem("aurvyon:" + key, JSON.stringify(value)); return true; }
      catch { return false; }
    }
  };

  function showToast(message) {
    toast.textContent = message;
    toast.classList.add("show");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toast.classList.remove("show"), 2400);
  }

  function closePanels() {
    panels.forEach(panel => {
      if (!panel) return;
      panel.classList.remove("open");
      panel.setAttribute("aria-hidden", "true");
    });
    overlay.classList.remove("visible");
  }

  function openPanel(panel) {
    closePanels();
    panel.classList.add("open");
    panel.setAttribute("aria-hidden", "false");
    overlay.classList.add("visible");
  }

  function updateClock() {
    const now = new Date();
    $("#topTime").textContent = now.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit", hour12: false });
    $("#topDate").textContent = now.toLocaleDateString("en-GB", { weekday: "long", day: "2-digit", month: "short" }).toUpperCase();
    $("#sideDay").textContent = String(now.getDate()).padStart(2, "0");
    $("#sideWeekday").textContent = now.toLocaleDateString("en-GB", { weekday: "long" }).toUpperCase();
    $("#sideMonth").textContent = now.toLocaleDateString("en-GB", { month: "long", year: "numeric" }).toUpperCase();
    $("#calendarTitle").textContent = now.toLocaleDateString("en-US", { month: "long", year: "numeric" });
  }
  updateClock();
  setInterval(updateClock, 15000);

  function renderCalendar() {
    const now = new Date();
    const grid = $("#calendarGrid");
    const offset = (new Date(now.getFullYear(), now.getMonth(), 1).getDay() + 6) % 7;
    const days = new Date(now.getFullYear(), now.getMonth() + 1, 0).getDate();
    grid.replaceChildren();
    ["MO", "TU", "WE", "TH", "FR", "SA", "SU"].forEach(day => {
      const cell = document.createElement("span");
      cell.className = "day-name";
      cell.textContent = day;
      grid.append(cell);
    });
    for (let i = 0; i < offset; i++) {
      const blank = document.createElement("span");
      blank.className = "empty";
      grid.append(blank);
    }
    for (let day = 1; day <= days; day++) {
      const cell = document.createElement("span");
      cell.textContent = String(day);
      if (day === now.getDate()) cell.className = "today";
      grid.append(cell);
    }
  }
  renderCalendar();

  $("#launcherOpen").addEventListener("click", () => { openPanel($("#launcher")); $("#appSearch").focus(); });
  $("#exploreButton").addEventListener("click", () => { openPanel($("#launcher")); $("#appSearch").focus(); });
  $("#networkOpen").addEventListener("click", () => openPanel($("#quickPanel")));
  $("#soundOpen").addEventListener("click", () => openPanel($("#quickPanel")));
  $("#batteryOpen").addEventListener("click", () => openPanel($("#quickPanel")));
  $("#calendarOpen").addEventListener("click", () => openPanel($("#calendarPanel")));
  $("#settingsOpen").addEventListener("click", () => openPanel($("#settingsPanel")));
  $("#sidebarClose").addEventListener("click", () => sidebar.classList.add("closed"));
  $("#sidebarToggle").addEventListener("click", () => sidebar.classList.toggle("closed"));
  $("#profileOpen").addEventListener("click", () => showToast("Profile menu — browser preview"));
  $("#overlay").addEventListener("click", closePanels);
  $$("[data-close]").forEach(button => button.addEventListener("click", closePanels));

  $("#appSearch").addEventListener("input", event => {
    const query = event.target.value.trim().toLowerCase();
    $$(".app-item").forEach(item => item.classList.toggle("hidden", !item.dataset.app.toLowerCase().includes(query)));
  });
  $(".app-item").forEach(item => item.addEventListener("click", () => {
    const app = item.dataset.app;
    if (app === "Linux Lab" || app === "Terminal") {
      openPanel($("#linuxLab"));
      return;
    }
    if (app === "Notes") {
      closePanels();
      quickNote.focus();
      showToast("Quick note — changes save in this browser");
      return;
    }
    if (app === "Calendar") {
      openPanel($("#calendarPanel"));
      return;
    }
    if (app === "Settings") {
      openPanel($("#settingsPanel"));
      return;
    }
    closePanels();
    showToast(app + " workspace selected — app integration is next");
  }));

  async function startLinuxLab() {
    if (linuxVM || linuxStarting) return;
    linuxStarting = true;
    const status = $("#linuxStatus");
    const start = $("#linuxStart");
    const stop = $("#linuxStop");
    const machine = $("#linuxMachine");
    start.disabled = true;
    status.textContent = "STARTING — DOWNLOADING LINUX RUNTIME";
    machine.replaceChildren();
    try {
      if (typeof WebAssembly.Suspending !== "function" || typeof WebAssembly.promising !== "function") {
        throw new Error("This browser does not expose WebAssembly JSPI, which Unkernel requires. Try a current supported browser.");
      }
      const { embed } = await import("https://unkernel.alsopss.com/sdk/v1/embed.mjs");
      linuxVM = await embed(machine, { distro: "alpine", mem: 512, cpus: 1, timeoutMs: 240000 });
      status.textContent = "RUNNING · " + (linuxVM.info?.distro || "ALPINE").toUpperCase();
      stop.disabled = false;
      linuxVM.onExit?.(() => {
        status.textContent = "STOPPED";
        stop.disabled = true;
        start.disabled = false;
        linuxVM = null;
      });
    } catch (error) {
      status.textContent = "COULD NOT START";
      const message = document.createElement("p");
      message.className = "linux-error";
      message.textContent = "Unkernel could not start. Check your connection and browser support, then try again. " + (error?.message || "");
      machine.replaceChildren(message);
      start.disabled = false;
      stop.disabled = true;
      linuxVM = null;
    } finally {
      linuxStarting = false;
    }
  }
  function stopLinuxLab() {
    if (linuxVM) {
      linuxVM.destroy();
      linuxVM = null;
    }
    $("#linuxStatus").textContent = "STOPPED";
    $("#linuxMachine").replaceChildren();
    const placeholder = document.createElement("div");
    placeholder.className = "linux-placeholder";
    const symbol = document.createElement("span");
    symbol.textContent = "⌁";
    const heading = document.createElement("strong");
    heading.textContent = "Linux machine stopped.";
    const hint = document.createElement("small");
    hint.textContent = "Start it again whenever you need a shell.";
    placeholder.append(symbol, heading, hint);
    $("#linuxMachine").append(placeholder);
    $("#linuxStart").disabled = false;
    $("#linuxStop").disabled = true;
  }
  $("#linuxStart").addEventListener("click", startLinuxLab);
  $("#linuxStop").addEventListener("click", stopLinuxLab);
  window.addEventListener("pagehide", () => { if (linuxVM) linuxVM.destroy(); });

  $$("[data-toggle]").forEach(tile => tile.addEventListener("click", () => {
    tile.classList.toggle("active");
    $("small", tile).textContent = tile.classList.contains("active") ? "On" : "Off";
  }));
  [["brightness", "brightnessValue"], ["volume", "volumeValue"]].forEach(([inputId, outputId]) => {
    $("#" + inputId).addEventListener("input", event => $("#" + outputId).textContent = event.target.value + "%");
  });

  const profiles = {
    laptop: [
      ["eco", "Eco-friendly", "Battery-conscious policy. Hardware power controls are simulated here."],
      ["balanced", "Balanced", "Balances responsiveness and battery use."],
      ["performance", "Performance", "Prioritises responsiveness within hardware limits."],
      ["golden", "Golden Ratio", "Signature visual experience; resource policy remains independently configurable."]
    ],
    desktop: [
      ["minimal", "Minimal", "Lean desktop resource policy with minimal background activity."],
      ["performance", "Performance", "Prioritises responsiveness while avoiding unnecessary background work."],
      ["golden", "Golden Ratio", "Signature visual experience; resource policy remains independently configurable."]
    ]
  };
  const deviceSelect = $("#deviceType");
  const profileSelect = $("#systemProfile");
  const visualSelect = $("#visualProfile");
  function fillProfiles(device, selected) {
    profileSelect.replaceChildren();
    profiles[device].forEach(([value, label]) => {
      const option = document.createElement("option");
      option.value = value;
      option.textContent = label;
      profileSelect.append(option);
    });
    profileSelect.value = profiles[device].some(p => p[0] === selected) ? selected : profiles[device][0][0];
    updateProfileDescription();
  }
  function updateProfileDescription() {
    const match = profiles[deviceSelect.value].find(p => p[0] === profileSelect.value);
    $("#profileDescription").textContent = match ? match[2] : "";
  }
  const savedSettings = storage.get("settings", { device: "desktop", profile: "minimal", visual: "golden" });
  deviceSelect.value = profiles[savedSettings.device] ? savedSettings.device : "desktop";
  fillProfiles(deviceSelect.value, savedSettings.profile);
  visualSelect.value = ["golden", "adaptive", "reduced"].includes(savedSettings.visual) ? savedSettings.visual : "golden";
  function saveSettings() {
    const saved = storage.set("settings", { device: deviceSelect.value, profile: profileSelect.value, visual: visualSelect.value });
    $("#storageState").textContent = saved ? "SAVED ON THIS DEVICE" : "STORAGE UNAVAILABLE";
    updateProfileDescription();
    document.documentElement.dataset.visual = visualSelect.value;
    showToast("AURVYON preferences saved in this browser");
  }
  deviceSelect.addEventListener("change", () => {
    fillProfiles(deviceSelect.value, profiles[deviceSelect.value][0][0]);
    saveSettings();
  });
  profileSelect.addEventListener("change", saveSettings);
  visualSelect.addEventListener("change", saveSettings);
  $("#storageState").textContent = storage.set("storage-check", true) ? "AVAILABLE" : "UNAVAILABLE";
  document.documentElement.dataset.visual = visualSelect.value;

  const quickNote = $('[data-note="quick"]');
  const savedNote = storage.get("quick-note");
  if (typeof savedNote === "string") quickNote.textContent = savedNote;
  quickNote.addEventListener("input", () => {
    const saved = storage.set("quick-note", quickNote.textContent);
    if (saved) $(".note-bottom span").textContent = "SAVED LOCALLY";
  });

  // Restore window positions saved by this browser. Ignore stale positions outside the viewport.
  const savedPositions = storage.get("window-positions", {});
  $$(".window-card[data-window]").forEach(card => {
    const saved = savedPositions[card.dataset.window];
    if (saved && window.innerWidth > 760 && saved.x >= 0 && saved.y >= 62 && saved.x < window.innerWidth - 100 && saved.y < window.innerHeight - 80) {
      card.style.left = saved.x + "px";
      card.style.top = saved.y + "px";
      card.style.right = "auto";
      card.style.transform = "none";
    }
  });
  let drag = null;
  $$(".window-card").forEach(card => {
    const handle = $(".window-head", card) || card;
    handle.addEventListener("pointerdown", event => {
      if (window.matchMedia("(max-width: 760px)").matches || event.target.closest("button")) return;
      const rect = card.getBoundingClientRect();
      drag = { card, x: event.clientX, y: event.clientY, left: rect.left, top: rect.top };
      handle.setPointerCapture?.(event.pointerId);
      card.style.zIndex = String(20 + $$(".window-card").indexOf(card));
      card.style.cursor = "grabbing";
    });
    handle.addEventListener("pointermove", event => {
      if (!drag || drag.card !== card) return;
      const x = Math.max(0, Math.min(window.innerWidth - 100, drag.left + event.clientX - drag.x));
      const y = Math.max(62, Math.min(window.innerHeight - 80, drag.top + event.clientY - drag.y));
      card.style.left = x + "px";
      card.style.top = y + "px";
      card.style.right = "auto";
      card.style.transform = "none";
    });
    const finishDrag = () => {
      if (!drag || drag.card !== card) return;
      card.style.cursor = "";
      const positions = storage.get("window-positions", {});
      positions[card.dataset.window] = { x: Math.round(card.getBoundingClientRect().left), y: Math.round(card.getBoundingClientRect().top) };
      storage.set("window-positions", positions);
      drag = null;
    };
    handle.addEventListener("pointerup", finishDrag);
    handle.addEventListener("pointercancel", finishDrag);
  });

  document.addEventListener("keydown", event => {
    if ((event.metaKey || event.ctrlKey) && event.code === "Space") {
      event.preventDefault();
      openPanel($("#launcher"));
      $("#appSearch").focus();
    }
    if (event.key === "Escape") closePanels();
  });
  $("#desktop").addEventListener("dblclick", event => {
    if (event.clientX > window.innerWidth - 35 && sidebar.classList.contains("closed")) sidebar.classList.remove("closed");
  });
})();