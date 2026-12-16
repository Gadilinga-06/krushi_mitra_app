document.addEventListener("DOMContentLoaded", () => {
	// Register PWA service worker for offline shell caching
	if ("serviceWorker" in navigator) {
		navigator.serviceWorker.register("/sw.js").catch(() => {});
	}

	// Mobile sidebar drawer toggle
	const sidebarToggle = document.getElementById("sidebarToggle");
	const sidebar = document.getElementById("kmSidebar");
	if (sidebarToggle && sidebar) {
		sidebarToggle.addEventListener("click", () => {
			sidebar.classList.toggle("show");
		});
		sidebar.querySelectorAll("a.nav-link").forEach((link) => {
			link.addEventListener("click", () => {
				if (window.innerWidth < 992) {
					sidebar.classList.remove("show");
				}
			});
		});
	}

	// Light / Dark theme toggle
	const themeToggle = document.getElementById("themeToggle");
	if (localStorage.getItem("km_theme") === "dark") {
		document.body.classList.add("km-dark");
	}
	if (themeToggle) {
		themeToggle.addEventListener("click", () => {
			document.body.classList.toggle("km-dark");
			localStorage.setItem("km_theme", document.body.classList.contains("km-dark") ? "dark" : "light");
		});
	}

	// Confirmation dialogs for sensitive state changes
	document.querySelectorAll("form[data-confirm]").forEach((form) => {
		form.addEventListener("submit", (event) => {
			const message = form.getAttribute("data-confirm");
			if (message && !window.confirm(message)) {
				event.preventDefault();
			}
		});
	});

	// Loading spinner feedback on form submit
	document.querySelectorAll("form.km-loading-form").forEach((form) => {
		form.addEventListener("submit", (event) => {
			if (event.defaultPrevented) {
				return;
			}
			const btn = form.querySelector("button[type='submit']");
			if (btn && !btn.disabled) {
				btn.disabled = true;
				btn.dataset.originalText = btn.innerHTML;
				btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span> Processing...';
			}
		});
	});

	// Offline-safe Canvas Bar/Line Charts (no external CDN dependency)
	function drawGroupedBarChart(canvas, labels, seriesA, seriesB, labelA, labelB, colorA, colorB, unitPrefix) {
		if (!canvas || !labels.length || !canvas.getContext) return;
		const ctx = canvas.getContext("2d");
		const dpr = window.devicePixelRatio || 1;
		const w = canvas.clientWidth || 540;
		const h = 210;
		canvas.width = w * dpr;
		canvas.height = h * dpr;
		ctx.scale(dpr, dpr);
		ctx.clearRect(0, 0, w, h);

		const padL = 48, padR = 14, padT = 26, padB = 34;
		const plotW = Math.max(80, w - padL - padR);
		const plotH = Math.max(60, h - padT - padB);
		const maxVal = Math.max(1, ...seriesA, ...(seriesB || [0]));

		ctx.font = "11px system-ui, sans-serif";
		ctx.fillStyle = "#5f6b62";
		ctx.strokeStyle = "#e2ece4";
		ctx.lineWidth = 1;
		for (let i = 0; i <= 3; i++) {
			const y = padT + (plotH * i) / 3;
			ctx.beginPath();
			ctx.moveTo(padL, y);
			ctx.lineTo(w - padR, y);
			ctx.stroke();
			const val = Math.round(maxVal * (1 - i / 3));
			ctx.fillText((unitPrefix || "") + val, 4, y + 4);
		}

		const groupW = plotW / labels.length;
		const barW = Math.min(22, Math.max(6, (groupW - 10) / (seriesB ? 2 : 1)));
		labels.forEach((lbl, idx) => {
			const cx = padL + idx * groupW + groupW / 2;
			const hA = (seriesA[idx] / maxVal) * plotH;
			ctx.fillStyle = colorA;
			ctx.fillRect(cx - (seriesB ? barW + 1 : barW / 2), padT + plotH - hA, barW, hA);
			if (seriesB) {
				const hB = (seriesB[idx] / maxVal) * plotH;
				ctx.fillStyle = colorB;
				ctx.fillRect(cx + 1, padT + plotH - hB, barW, hB);
			}
			ctx.fillStyle = "#4b5a4e";
			const shortLbl = lbl.length > 9 ? lbl.slice(0, 8) + "…" : lbl;
			ctx.fillText(shortLbl, Math.max(padL, cx - 18), h - 10);
		});

		// Legend
		ctx.fillStyle = colorA;
		ctx.fillRect(padL, 6, 10, 10);
		ctx.fillStyle = "#2b3a2e";
		ctx.fillText(labelA, padL + 14, 15);
		if (seriesB) {
			ctx.fillStyle = colorB;
			ctx.fillRect(padL + 100, 6, 10, 10);
			ctx.fillStyle = "#2b3a2e";
			ctx.fillText(labelB, padL + 114, 15);
		}
	}

	document.querySelectorAll("canvas[data-km-chart='finance']").forEach((canvas) => {
		const rows = Array.from(document.querySelectorAll("[data-km-finance-row]"));
		const labels = rows.map((r) => r.dataset.label || "");
		const inc = rows.map((r) => parseFloat(r.dataset.income || "0") || 0);
		const exp = rows.map((r) => parseFloat(r.dataset.expense || "0") || 0);
		drawGroupedBarChart(canvas, labels, inc, exp, "Income", "Expenses", "#2e7d32", "#c62828", "₹");
	});

	document.querySelectorAll("canvas[data-km-chart='weather']").forEach((canvas) => {
		const rows = Array.from(document.querySelectorAll("[data-km-weather-row]"));
		const labels = rows.map((r) => (r.dataset.date || "").slice(5));
		const maxT = rows.map((r) => parseFloat(r.dataset.maxTemp || "0") || 0);
		const rain = rows.map((r) => parseFloat(r.dataset.rain || "0") || 0);
		drawGroupedBarChart(canvas, labels, maxT, rain, "Max °C", "Rain mm", "#ef6c00", "#1976d2", "");
	});

	document.querySelectorAll("canvas[data-km-chart='market']").forEach((canvas) => {
		const rows = Array.from(document.querySelectorAll("[data-km-market-row]"));
		const labels = rows.map((r) => r.dataset.market || "");
		const modal = rows.map((r) => parseFloat(r.dataset.modal || "0") || 0);
		drawGroupedBarChart(canvas, labels, modal, null, "Modal ₹", null, "#1b5e20", null, "₹");
	});
});
