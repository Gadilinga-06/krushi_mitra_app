/**
 * Cinematic local HTML5 video backdrop controller, poster fallback handler,
 * reduced-motion guard, password visibility toggle, and accessible 3-role card switcher.
 */
document.addEventListener("DOMContentLoaded", () => {
	const videoStage = document.getElementById("kmVideoStage");
	const bgVideo = document.getElementById("kmBgVideo");

	const reducedMotionQuery = window.matchMedia
		? window.matchMedia("(prefers-reduced-motion: reduce)")
		: null;
	let isPlaying = !(reducedMotionQuery && reducedMotionQuery.matches);
	let videoFailed = false;

	function activatePosterFallback() {
		videoFailed = true;
		if (videoStage) {
			videoStage.classList.add("km-video-fallback");
		}
		if (bgVideo) {
			try {
				bgVideo.pause();
				bgVideo.removeAttribute("autoplay");
			} catch (_) {
				// Ignore pause errors if video failed to initialize
			}
		}
	}

	function syncBackgroundState() {
		document.body.classList.toggle("km-motion-paused", !isPlaying);
		if (!bgVideo || videoFailed) {
			return;
		}
		if (isPlaying) {
			bgVideo.play().catch(() => {
				// Keep poster image visible if browser blocks autoplay or source missing
			});
		} else {
			bgVideo.pause();
		}
	}

	if (bgVideo) {
		const videoSource = bgVideo.querySelector("source");
		bgVideo.addEventListener("error", activatePosterFallback);
		if (videoSource) {
			videoSource.addEventListener("error", activatePosterFallback);
		}
		bgVideo.addEventListener("loadeddata", () => {
			if (videoStage && !videoFailed) {
				videoStage.classList.remove("km-video-fallback");
			}
			syncBackgroundState();
		});
		if (reducedMotionQuery && reducedMotionQuery.matches) {
			bgVideo.removeAttribute("autoplay");
			bgVideo.pause();
		}
	}

	if (reducedMotionQuery && typeof reducedMotionQuery.addEventListener === "function") {
		reducedMotionQuery.addEventListener("change", (event) => {
			isPlaying = !event.matches;
			syncBackgroundState();
		});
	}

	syncBackgroundState();

	// Accessible 3-Role Card Switcher (Farmer, Agricultural Advisor, Admin)
	const roleTabs = Array.from(document.querySelectorAll("#kmRoleTablist [role='tab']"));
	const rolePanels = {
		farmer: document.getElementById("panel-farmer"),
		advisor: document.getElementById("panel-advisor"),
		admin: document.getElementById("panel-admin")
	};
	const heroMeta = {
		farmer: {
			emoji: "🌾",
			tag: "Farmer Workspace",
			desc: "Access weather alerts, mandi prices, crop advisories, disease checks, and farm records with your mobile number."
		},
		advisor: {
			emoji: "🧑‍🔬",
			tag: "Agricultural Advisor Desk",
			desc: "Review leaf disease scans, answer farmer queries, and publish district crop guidance."
		},
		admin: {
			emoji: "🛡️",
			tag: "Platform Governance Console",
			desc: "Oversee advisor approvals, APMC market sync, schemes, tenant quotas, and platform security."
		}
	};

	const heroIconEl = document.getElementById("heroPersonaIcon");
	const heroTagEl = document.getElementById("heroPersonaTag");
	const heroDescEl = document.getElementById("heroPersonaDesc");
	const cardEmojiEl = document.getElementById("roleEmoji");

	function selectRole(roleKey, moveFocus) {
		const safeRole = Object.prototype.hasOwnProperty.call(rolePanels, roleKey) ? roleKey : "farmer";
		roleTabs.forEach((tab) => {
			const active = tab.dataset.role === safeRole;
			tab.classList.toggle("active", active);
			tab.setAttribute("aria-selected", String(active));
			tab.setAttribute("tabindex", active ? "0" : "-1");
			if (active && moveFocus) {
				tab.focus();
			}
		});

		Object.entries(rolePanels).forEach(([key, panel]) => {
			if (!panel) return;
			const isSelected = key === safeRole;
			panel.classList.toggle("d-none", !isSelected);
			panel.hidden = !isSelected;
			if (isSelected) {
				panel.classList.remove("km-form-swap");
				void panel.offsetWidth;
				panel.classList.add("km-form-swap");
			}
		});

		const meta = heroMeta[safeRole] || heroMeta.farmer;
		if (heroIconEl) heroIconEl.textContent = meta.emoji;
		if (heroTagEl) heroTagEl.textContent = meta.tag;
		if (heroDescEl) heroDescEl.textContent = meta.desc;
		if (cardEmojiEl) cardEmojiEl.textContent = meta.emoji;
	}

	roleTabs.forEach((tab, index) => {
		tab.addEventListener("click", () => selectRole(tab.dataset.role, false));
		tab.addEventListener("keydown", (event) => {
			let nextIdx = -1;
			if (event.key === "ArrowRight" || event.key === "ArrowDown") {
				nextIdx = (index + 1) % roleTabs.length;
			} else if (event.key === "ArrowLeft" || event.key === "ArrowUp") {
				nextIdx = (index - 1 + roleTabs.length) % roleTabs.length;
			} else if (event.key === "Home") {
				nextIdx = 0;
			} else if (event.key === "End") {
				nextIdx = roleTabs.length - 1;
			}
			if (nextIdx >= 0) {
				event.preventDefault();
				selectRole(roleTabs[nextIdx].dataset.role, true);
			}
		});
	});

	if (roleTabs.length > 0) {
		const initialRole = document.body.dataset.initialRole || "farmer";
		selectRole(initialRole, false);
	}

	// Show / hide password toggles across all auth forms
	document.querySelectorAll(".km-toggle-password").forEach((btn) => {
		btn.addEventListener("click", () => {
			const targetId = btn.dataset.target;
			const input = targetId ? document.getElementById(targetId) : null;
			const icon = btn.querySelector("i");
			if (!input) return;
			const reveal = input.type === "password";
			input.type = reveal ? "text" : "password";
			btn.setAttribute("aria-pressed", String(reveal));
			if (icon) {
				icon.className = reveal ? "bi bi-eye-slash" : "bi bi-eye";
			}
		});
	});

	// Loading indicator on login forms without storing credentials client-side
	document.querySelectorAll(".km-login-form").forEach((form) => {
		form.addEventListener("submit", (event) => {
			if (!form.checkValidity()) {
				event.preventDefault();
				form.classList.add("was-validated");
				return;
			}
			const submitBtn = form.querySelector("button[type='submit']");
			if (submitBtn && !submitBtn.disabled) {
				submitBtn.disabled = true;
				submitBtn.innerHTML =
					"<span class=\"spinner-border spinner-border-sm me-2\" aria-hidden=\"true\"></span>Signing In...";
			}
		});
	});
});
