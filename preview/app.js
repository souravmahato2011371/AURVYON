(() => {
  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];
  const sidebar = $("#contextSidebar");
  const overlay = $("#overlay");
  const launcher = $("#launcher");
  const quickPanel = $("#quickPanel");
  const calendarPanel = $("#calendarPanel");
  const toast = $("#toast");
  let toastTimer;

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
  window.setInterval(updateClock, 15000);

  function showToast(message) {
    toast.textContent = message;
    toast.classList.add("show");
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(() => toast.classList.remove("show"), 2300);
  }

  function closePanels() {
    [launcher, quickPanel, calendarPanel].forEach(panel => {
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

  $("#launcherOpen").addEventListener("click", () => {
    openPanel(launcher);
    $("#appSearch").focus();
  });
  $("#networkOpen").addEventListener("click", () => openPanel(quickPanel));
  $("#soundOpen").addEventListener("click", () => openPanel(quickPanel));
  $("#batteryOpen").addEventListener("click", () => openPanel(quickPanel));
  $("#calendarOpen").addEventListener("click", () => openPanel(calendarPanel));
  $("#sidebarClose").addEventListener("click", () => sidebar.classList.add("closed"));
  $("#sidebarToggle").addEventListener("click", () => sidebar.classList.toggle("closed"));
  $("#profileOpen").addEventListener("click", () => showToast("User profile preview"));
  $("#settingsOpen").addEventListener("click", () => showToast("System Settings — coming to the prototype"));
  $("#exploreButton").addEventListener("click", () => {
    openPanel(launcher);
    $("#appSearch").focus();
  });
  $("#overlay").addEventListener("click", closePanels);
  $$("[data-close]").forEach(button => button.addEventListener("click", closePanels));

  $("#appSearch").addEventListener("input", event => {
    const query = event.target.value.trim().toLowerCase();
    $$(".app-item").forEach(item => {
      item.classList.toggle("hidden", !item.dataset.app.toLowerCase().includes(query));
    });
  });
  $$(".app-item").forEach(item => item.addEventListener("click", () => {
    closePanels();
    showToast(item.dataset.app + " — app preview selected");
  }));

  $$("[data-toggle]").forEach(tile => tile.addEventListener("click", () => {
    tile.classList.toggle("active");
    const state = tile.classList.contains("active") ? "On" : "Off";
    $("small", tile).textContent = state;
  }));

  [["brightness", "brightnessValue"], ["volume", "volumeValue"]].forEach(([inputId, outputId]) => {
    $("#" + inputId).addEventListener("input", event => {
      $("#" + outputId).textContent = event.target.value + "%";
    });
  });

  function renderCalendar() {
    const now = new Date();
    const year = now.getFullYear();
    const month = now.getMonth();
    const firstDay = new Date(year, month, 1).getDay();
    const offset = (firstDay + 6) % 7;
    const days = new Date(year, month + 1, 0).getDate();
    const grid = $("#calendarGrid");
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

  document.addEventListener("keydown", event => {
    if ((event.metaKey || event.ctrlKey) && event.code === "Space") {
      event.preventDefault();
      openPanel(launcher);
      $("#appSearch").focus();
    }
    if (event.key === "Escape") closePanels();
  });

  // Desktop-style pointer rearrangement for the floating preview windows.
  // On narrow screens the cards remain in a readable vertical layout.
  let drag = null;
  $$(".window-card").forEach(card => {
    const handle = $(".window-head", card) || card;
    handle.addEventListener("pointerdown", event => {
      if (window.matchMedia("(max-width: 760px)").matches || event.target.closest("button")) return;
      const rect = card.getBoundingClientRect();
      drag = { card, x: event.clientX, y: event.clientY, left: rect.left, top: rect.top };
      handle.setPointerCapture?.(event.pointerId);
      card.style.zIndex = String(10 + $$(".window-card").indexOf(card));
      card.style.cursor = "grabbing";
    });
    handle.addEventListener("pointermove", event => {
      if (!drag || drag.card !== card) return;
      const dx = event.clientX - drag.x;
      const dy = event.clientY - drag.y;
      card.style.left = (drag.left + dx) + "px";
      card.style.top = (drag.top + dy) + "px";
      card.style.right = "auto";
      card.style.transform = "none";
    });
    handle.addEventListener("pointerup", () => {
      if (drag?.card === card) {
        card.style.cursor = "";
        drag = null;
      }
    });
    handle.addEventListener("pointercancel", () => {
      if (drag?.card === card) {
        card.style.cursor = "";
        drag = null;
      }
    });
  });

  // Sidebar can be reopened by clicking the workspace edge on wide layouts.
  $("#desktop").addEventListener("dblclick", event => {
    if (event.clientX > window.innerWidth - 35 && sidebar.classList.contains("closed")) {
      sidebar.classList.remove("closed");
    }
  });
})();
