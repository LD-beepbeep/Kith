(function () {
  const CIRCLE_DATA = {
    crew: {
      name: "Sunday Crew",
      members: "6 members",
      briefTitle: "Today in Sunday Crew",
      briefSubtitle: "Saturday · 4 quick items",
      briefItems: [
        ["Rooftop Concert", "Tonight"],
        ["Unanswered poll", "1 open"],
        ["Weekend dinner proposal", "2 votes"],
        ["Maya's birthday", "In 6 days"]
      ],
      highlights: [
        { label: "Gigs", initials: "G", color: "#2e5c49", note: "Gigs · 5 saved stories from Hall 4 & Botanique." },
        { label: "Summer", initials: "S", color: "#c45f32", note: "Summer · 8 saved moments kept past the 24h window." },
        { label: "Dinners", initials: "D", color: "#7d5314", note: "Dinners · 4 saved nights with bill splits linked." },
        { label: "Vinyl", initials: "V", color: "#4e6a73", note: "Vinyl · Record store hauls & spinning clips." }
      ],
      postAvatar: "M",
      postAuthor: "Maya",
      postMeta: "14m ago · Linked to Rooftop Concert",
      postTag: "Added to shared memory",
      postCaption: "Golden hour check from the terrace before doors opened.",
      spinning: "Spinning: Khruangbin",
      chatAuthor: "Sam · 18:12",
      chatText: "Quick vote before we book tickets — Friday late or Saturday afternoon?",
      pollQuestion: "Which show works best?",
      pollOptions: [
        { label: "Friday late", votes: 2 },
        { label: "Saturday afternoon", votes: 3 }
      ],
      planStatus: "Confirmed",
      planAudience: "For 3 friends",
      planTitle: "Rooftop Concert",
      planWhen: "Sat, Dec 27 · 20:00 · Hall 4",
      expenseTotal: "$96.00 total · 3 ways",
      expensePerson: "Sam paid tickets",
      expenseShare: "Your share: $32.00",
      taste: {
        bands: ["Khruangbin", "Men I Trust"],
        genres: ["Indie Soul", "Dream Pop"]
      },
      pins: {
        maya: { title: "Maya · Coffee Lab", sub: "Updated 12m ago · Opt-in auto-location active" },
        sam: { title: "Sam · Record Shop", sub: "Updated 28m ago · Free for 2h" },
        spot: { title: "Hall 4 Rooftop", sub: "Saved spot · Merged with tonight's plan" }
      }
    },
    family: {
      name: "Family",
      members: "5 members",
      briefTitle: "Today in Family",
      briefSubtitle: "Sunday · 3 quick items",
      briefItems: [
        ["Sunday lunch at Dad's", "12:30"],
        ["Holiday trip poll", "1 open"],
        ["New photos shared", "4 today"]
      ],
      highlights: [
        { label: "Holidays", initials: "H", color: "#2e5c49", note: "Holidays · 12 saved moments from the cabin trip." },
        { label: "Baking", initials: "B", color: "#c45f32", note: "Baking · Sunday recipes saved on Emma's profile." },
        { label: "Garden", initials: "G", color: "#5f7a4b", note: "Garden · Spring planting snapshots." }
      ],
      postAvatar: "E",
      postAuthor: "Emma",
      postMeta: "25m ago · Linked to Sunday Lunch",
      postTag: "Saved to Family album",
      postCaption: "Apple tart is finally out of the oven. Bring coffee if you can.",
      spinning: "Spinning: Bill Withers",
      chatAuthor: "Dad · 10:05",
      chatText: "Should we rent the cabin near the lake for the long weekend?",
      pollQuestion: "Where should we stay?",
      pollOptions: [
        { label: "Lake cabin", votes: 3 },
        { label: "Coastal cottage", votes: 2 }
      ],
      planStatus: "Confirmed",
      planAudience: "Whole circle",
      planTitle: "Sunday Lunch",
      planWhen: "Sun, Dec 28 · 12:30 · Home",
      expenseTotal: "$60.00 total · 3 ways",
      expensePerson: "Emma bought groceries",
      expenseShare: "Your share: $20.00",
      taste: {
        bands: ["Bill Withers", "Norah Jones"],
        genres: ["Classic Soul", "Acoustic"]
      },
      pins: {
        maya: { title: "Emma · Home", sub: "Updated 4m ago · Merged with home icon" },
        sam: { title: "Dad · Bakery", sub: "Updated 9m ago · Picking up bread" },
        spot: { title: "Lake Cabin", sub: "Saved spot · Linked to spring trip" }
      }
    }
  };

  const FLOW_STAGES = [
    {
      badge: "Step 1 · Plans",
      title: "Propose going to a concert",
      body: "Pick specific friends or a group chat, drop two candidate nights, and keep the proposal completely private to the people invited. Drafts save automatically if you step away."
    },
    {
      badge: "Step 2 · Date Voting",
      title: "Friends vote right on the proposal",
      body: "Instead of losing votes inside a long message thread, everyone taps the nights they are free. Personal phone calendar events stay strictly on-device as private busy hints."
    },
    {
      badge: "Step 3 · Calendar & RSVP",
      title: "Lock in the winning night",
      body: "Once a date wins, confirm the plan in one tap. It drops straight into the circle Calendar, gathers Going / Maybe RSVPs, and opens a streamlined bill splitter."
    },
    {
      badge: "Step 4 · Feed Upload",
      title: "Share photos & 480p clips from the night",
      body: "Link single or multi-photo posts directly to the concert plan under Advanced settings. Videos compress cleanly to 480p in the background while you keep browsing."
    },
    {
      badge: "Step 5 · Memory & Highlights",
      title: "Keep the best parts forever",
      body: "Linked photos collect into the shared activity memory, and favorite 24-hour stories can be saved into editable Profile Highlights so they stick around long after expiry."
    }
  ];

  let activeCircle = "crew";
  let votedIndex = null;
  let liked = false;
  let heartCount = 3;
  let settled = false;
  let voicePlaying = false;
  let activePin = "maya";
  let activeHighlightIdx = null;

  const el = (id) => document.getElementById(id);

  function renderHighlights() {
    const data = CIRCLE_DATA[activeCircle];
    const row = el("highlights-row");
    const note = el("highlight-note");
    row.innerHTML = "";

    data.highlights.forEach((hl, idx) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "hl-pill" + (activeHighlightIdx === idx ? " is-active" : "");
      btn.setAttribute("aria-pressed", activeHighlightIdx === idx ? "true" : "false");

      const ring = document.createElement("span");
      ring.className = "hl-ring";
      const inner = document.createElement("span");
      inner.className = "hl-inner";
      inner.style.background = hl.color;
      inner.textContent = hl.initials;
      ring.appendChild(inner);

      const label = document.createElement("span");
      label.textContent = hl.label;
      btn.append(ring, label);

      btn.addEventListener("click", () => {
        activeHighlightIdx = activeHighlightIdx === idx ? null : idx;
        renderHighlights();
      });

      row.appendChild(btn);
    });

    if (activeHighlightIdx !== null && data.highlights[activeHighlightIdx]) {
      note.textContent = data.highlights[activeHighlightIdx].note;
      note.hidden = false;
    } else {
      note.hidden = true;
    }
  }

  function renderTaste() {
    const taste = CIRCLE_DATA[activeCircle].taste;
    const container = el("taste-chips");
    if (!container) return;
    container.innerHTML = "";
    taste.bands.forEach((b) => {
      const chip = document.createElement("span");
      chip.className = "chip chip-sage";
      chip.textContent = b;
      container.appendChild(chip);
    });
    taste.genres.forEach((g) => {
      const chip = document.createElement("span");
      chip.className = "chip chip-terra";
      chip.textContent = g;
      container.appendChild(chip);
    });
  }

  function renderCircle() {
    const data = CIRCLE_DATA[activeCircle];
    el("phone-circle-name").textContent = data.name;
    el("phone-member-count").textContent = data.members;
    el("brief-title").textContent = data.briefTitle;
    el("brief-subtitle").textContent = data.briefSubtitle;

    const briefList = el("brief-list");
    briefList.innerHTML = "";
    data.briefItems.forEach(([label, meta]) => {
      const li = document.createElement("li");
      const left = document.createElement("span");
      left.textContent = label;
      const right = document.createElement("span");
      right.textContent = meta;
      li.append(left, right);
      briefList.appendChild(li);
    });

    el("post-avatar").textContent = data.postAvatar;
    el("post-author").textContent = data.postAuthor;
    el("post-meta").textContent = data.postMeta;
    el("post-photo-tag").textContent = data.postTag;
    el("post-caption").textContent = data.postCaption;
    el("demo-spinning-chip").textContent = data.spinning;
    el("chat-author-1").textContent = data.chatAuthor;
    el("chat-text-1").textContent = data.chatText;
    el("poll-question").textContent = data.pollQuestion;
    el("plan-status-chip").textContent = data.planStatus;
    el("plan-audience-chip").textContent = data.planAudience;
    el("plan-title").textContent = data.planTitle;
    el("plan-when").textContent = data.planWhen;
    el("expense-total").textContent = data.expenseTotal;
    el("expense-person").textContent = data.expensePerson;
    el("expense-share").textContent = data.expenseShare;

    renderHighlights();
    renderTaste();
    renderPoll();
    renderPinDetail();
  }

  function renderPoll() {
    const data = CIRCLE_DATA[activeCircle];
    const container = el("poll-options");
    container.innerHTML = "";
    data.pollOptions.forEach((opt, idx) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "poll-option" + (votedIndex === idx ? " is-voted" : "");
      btn.setAttribute("aria-pressed", votedIndex === idx ? "true" : "false");
      const label = document.createElement("span");
      label.textContent = opt.label;
      const count = document.createElement("span");
      count.textContent = String(opt.votes + (votedIndex === idx ? 1 : 0)) + " votes";
      btn.append(label, count);
      btn.addEventListener("click", () => {
        votedIndex = votedIndex === idx ? null : idx;
        el("poll-status").textContent =
          votedIndex === null ? "Tap an option to vote" : "Vote recorded in " + data.name;
        renderPoll();
      });
      container.appendChild(btn);
    });
  }

  function renderPinDetail() {
    const pin = CIRCLE_DATA[activeCircle].pins[activePin];
    if (!pin) return;
    el("map-detail-title").textContent = pin.title;
    el("map-detail-sub").textContent = pin.sub;
  }

  // Circle switcher
  document.querySelectorAll(".switch-pill").forEach((btn) => {
    btn.addEventListener("click", () => {
      activeCircle = btn.dataset.circle;
      votedIndex = null;
      activeHighlightIdx = null;
      document.querySelectorAll(".switch-pill").forEach((other) => {
        const isActive = other === btn;
        other.classList.toggle("is-active", isActive);
        other.setAttribute("aria-pressed", isActive ? "true" : "false");
      });
      renderCircle();
    });
  });

  // Showcase tabs
  document.querySelectorAll(".tab-btn").forEach((tab) => {
    tab.addEventListener("click", () => {
      const target = tab.dataset.tab;
      document.querySelectorAll(".tab-btn").forEach((other) => {
        const active = other === tab;
        other.classList.toggle("is-active", active);
        other.setAttribute("aria-selected", active ? "true" : "false");
      });
      document.querySelectorAll(".phone-panel").forEach((panel) => {
        const active = panel.id === "panel-" + target;
        panel.classList.toggle("is-active", active);
        panel.hidden = !active;
      });
    });
  });

  // Heart toggle
  el("demo-heart-btn").addEventListener("click", (e) => {
    const btn = e.currentTarget;
    liked = !liked;
    heartCount += liked ? 1 : -1;
    btn.classList.toggle("is-liked", liked);
    btn.setAttribute("aria-pressed", liked ? "true" : "false");
    el("demo-heart-count").textContent = String(heartCount);
  });

  // Voice note waveform preview
  el("voice-toggle-btn").addEventListener("click", (e) => {
    voicePlaying = !voicePlaying;
    e.currentTarget.setAttribute("aria-pressed", voicePlaying ? "true" : "false");
    el("voice-waveform").classList.toggle("is-playing", voicePlaying);
    el("voice-time").textContent = voicePlaying ? "Playing…" : "0:14";
  });

  // RSVP toggle
  document.querySelectorAll(".rsvp-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll(".rsvp-btn").forEach((other) => {
        const selected = other === btn;
        other.classList.toggle("is-selected", selected);
        other.setAttribute("aria-pressed", selected ? "true" : "false");
      });
    });
  });

  // Settle bill toggle
  el("demo-settle-btn").addEventListener("click", (e) => {
    settled = !settled;
    const btn = e.currentTarget;
    btn.classList.toggle("is-settled", settled);
    btn.setAttribute("aria-pressed", settled ? "true" : "false");
    btn.textContent = settled ? "Settled" : "Mark settled";
  });

  // Map pins
  document.querySelectorAll(".map-pin").forEach((pin) => {
    pin.addEventListener("click", () => {
      activePin = pin.dataset.pin;
      document.querySelectorAll(".map-pin").forEach((other) => {
        other.classList.toggle("is-selected", other === pin);
      });
      renderPinDetail();
    });
  });

  // Connected flow steps
  document.querySelectorAll(".flow-step").forEach((stepBtn) => {
    stepBtn.addEventListener("click", () => {
      const idx = Number(stepBtn.dataset.flow);
      const stage = FLOW_STAGES[idx];
      if (!stage) return;
      document.querySelectorAll(".flow-step").forEach((other) => {
        const active = other === stepBtn;
        other.classList.toggle("is-active", active);
        other.setAttribute("aria-selected", active ? "true" : "false");
      });
      el("flow-badge").textContent = stage.badge;
      el("flow-title").textContent = stage.title;
      el("flow-body").textContent = stage.body;
    });
  });

  // Progressive scroll-reveal
  const prefersReduced = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  const revealEls = document.querySelectorAll(".reveal");
  if (!prefersReduced && "IntersectionObserver" in window && revealEls.length) {
    document.documentElement.classList.add("js-reveal");
    const observer = new IntersectionObserver(
      (entries, obs) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-visible");
            obs.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.12, rootMargin: "0px 0px -30px 0px" }
    );
    revealEls.forEach((node) => observer.observe(node));
  } else {
    revealEls.forEach((node) => node.classList.add("is-visible"));
  }

  renderCircle();
})();
