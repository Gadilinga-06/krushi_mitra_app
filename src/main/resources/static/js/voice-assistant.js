document.addEventListener("DOMContentLoaded", () => {
	const micBtn = document.getElementById("vaMicBtn");
	const micStatusBadge = document.getElementById("vaMicStatus");
	const micErrorBox = document.getElementById("vaMicError");
	const langSelect = document.getElementById("vaLangSelect");
	const queryInput = document.getElementById("vaQueryInput");
	const askBtn = document.getElementById("vaAskBtn");
	const replyCard = document.getElementById("vaReplyCard");
	const replyTextEl = document.getElementById("vaReplyText");
	const replyMetaEl = document.getElementById("vaReplyMeta");
	const replyFactsEl = document.getElementById("vaReplyFacts");
	const replyLinkEl = document.getElementById("vaReplyActionLink");
	const confirmCard = document.getElementById("vaConfirmCard");
	const confirmSummaryEl = document.getElementById("vaConfirmSummary");
	const confirmYesBtn = document.getElementById("vaConfirmYesBtn");
	const confirmNoBtn = document.getElementById("vaConfirmNoBtn");
	const speakBtn = document.getElementById("vaSpeakBtn");
	const pauseBtn = document.getElementById("vaPauseBtn");
	const stopBtn = document.getElementById("vaStopBtn");
	const rateRange = document.getElementById("vaSpeechRate");
	const rateLabel = document.getElementById("vaRateLabel");
	const ttsWarningEl = document.getElementById("vaTtsWarning");
	const historyListEl = document.getElementById("vaHistoryList");
	const clearHistoryBtn = document.getElementById("vaClearHistoryBtn");
	const offlineBadge = document.getElementById("vaOfflineBadge");

	const HISTORY_KEY = "km_voice_assistant_history_v1";
	const csrfToken = document.querySelector("meta[name='_csrf']")?.getAttribute("content");
	const csrfHeader = document.querySelector("meta[name='_csrf_header']")?.getAttribute("content") || "X-CSRF-TOKEN";

	const SpeechRecognitionClass = window.SpeechRecognition || window.webkitSpeechRecognition;
	let recognition = null;
	let isListening = false;
	let pendingConfirmation = null;
	let lastSpokenReply = "";

	function updateNetworkStatus() {
		if (!offlineBadge) return;
		if (navigator.onLine) {
			offlineBadge.className = "badge bg-success";
			offlineBadge.textContent = "Online";
		} else {
			offlineBadge.className = "badge bg-warning text-dark";
			offlineBadge.textContent = "Offline Mode (Local Help & Navigation Only)";
		}
	}
	updateNetworkStatus();
	window.addEventListener("online", updateNetworkStatus);
	window.addEventListener("offline", updateNetworkStatus);

	function showMicError(message) {
		if (!micErrorBox) return;
		if (!message) {
			micErrorBox.classList.add("d-none");
			micErrorBox.textContent = "";
		} else {
			micErrorBox.textContent = message;
			micErrorBox.classList.remove("d-none");
		}
	}

	if (!SpeechRecognitionClass && micBtn) {
		micBtn.disabled = true;
		micStatusBadge.textContent = "Voice Input Unsupported — Use Text Fallback";
		micStatusBadge.className = "badge bg-secondary";
		showMicError("This browser/device does not support Web Speech recognition. You can type or paste your question below.");
	}

	if (micBtn && SpeechRecognitionClass) {
		micBtn.addEventListener("click", () => {
			showMicError("");
			if (isListening && recognition) {
				recognition.stop();
				return;
			}
			try {
				recognition = new SpeechRecognitionClass();
				recognition.lang = langSelect.value || "kn-IN";
				recognition.interimResults = true;
				recognition.maxAlternatives = 1;
				recognition.continuous = false;

				recognition.onstart = () => {
					isListening = true;
					micBtn.classList.remove("btn-success");
					micBtn.classList.add("btn-danger");
					micBtn.innerHTML = '<i class="bi bi-stop-circle-fill fs-3"></i><div>Stop Listening</div>';
					micStatusBadge.textContent = "Listening (" + recognition.lang + ")...";
					micStatusBadge.className = "badge bg-danger";
				};

				recognition.onresult = (event) => {
					let transcript = "";
					for (let i = 0; i < event.results.length; i++) {
						transcript += event.results[i][0].transcript;
					}
					queryInput.value = transcript.trim();
				};

				recognition.onerror = (event) => {
					if (event.error === "not-allowed" || event.error === "service-not-allowed") {
						showMicError("Microphone permission was denied. Please enable microphone access in browser settings or type your question below.");
					} else if (event.error === "no-speech") {
						showMicError("No speech detected. Speak clearly near the microphone or edit the text box manually.");
					} else if (event.error === "network") {
						showMicError("Speech recognition needs internet on this browser. Please type your question below.");
					} else {
						showMicError("Speech recognition error (" + event.error + "). Use text input fallback below.");
					}
				};

				recognition.onend = () => {
					isListening = false;
					micBtn.classList.remove("btn-danger");
					micBtn.classList.add("btn-success");
					micBtn.innerHTML = '<i class="bi bi-mic-fill fs-3"></i><div>Tap to Speak</div>';
					micStatusBadge.textContent = "Ready — Review or edit text before submitting";
					micStatusBadge.className = "badge bg-light text-dark border";
				};

				recognition.start();
			} catch (err) {
				showMicError("Unable to start microphone on this device. Please type your question below.");
			}
		});
	}

	document.querySelectorAll(".va-quick-prompt").forEach((btn) => {
		btn.addEventListener("click", () => {
			queryInput.value = btn.getAttribute("data-prompt") || "";
			submitAssistantQuery();
		});
	});

	if (askBtn) {
		askBtn.addEventListener("click", submitAssistantQuery);
	}

	async function submitAssistantQuery() {
		const text = (queryInput.value || "").trim();
		if (!text) {
			showMicError("Please speak or type a question first.");
			return;
		}
		showMicError("");

		if (!navigator.onLine) {
			const offlineResult = handleOfflineFallback(text);
			renderAssistantResponse(offlineResult);
			saveHistoryEntry(text, offlineResult.replyText, offlineResult.intent);
			return;
		}

		askBtn.disabled = true;
		askBtn.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Checking...';
		try {
			const headers = { "Content-Type": "application/json" };
			if (csrfToken) headers[csrfHeader] = csrfToken;
			const resp = await fetch("/farmer/assistant/query", {
				method: "POST",
				headers,
				body: JSON.stringify({
					queryText: text,
					languageCode: langSelect.value || "kn-IN"
				})
			});
			const json = await resp.json();
			if (!resp.ok || !json.success) {
				showMicError(json.message || "Could not process question. Please try again.");
				return;
			}
			renderAssistantResponse(json.data);
			saveHistoryEntry(text, json.data.replyText, json.data.intent);
		} catch (e) {
			const offlineResult = handleOfflineFallback(text);
			renderAssistantResponse(offlineResult);
		} finally {
			askBtn.disabled = false;
			askBtn.innerHTML = '<i class="bi bi-send-fill"></i> Ask Assistant';
		}
	}

	function handleOfflineFallback(text) {
		const q = text.toLowerCase();
		const navTargets = [
			{ keys: ["farm", "ಜಮೀನು", "खेत"], url: "/farmer/farms", label: "My Farms" },
			{ keys: ["weather", "ಹವಾಮಾನ", "मौसम"], url: "/farmer/weather", label: "Weather" },
			{ keys: ["market", "price", "ಬೆಲೆ", "भाव"], url: "/farmer/market-prices", label: "Market Prices" },
			{ keys: ["disease", "leaf", "ರೋಗ", "रोग"], url: "/farmer/diseases", label: "Disease Check" },
			{ keys: ["scheme", "ಯೋಜನೆ", "योजना"], url: "/farmer/schemes", label: "Government Schemes" },
			{ keys: ["crop", "ಬೆಳೆ", "फसल"], url: "/farmer/crops", label: "Crops & Timeline" },
			{ keys: ["dashboard", "home"], url: "/farmer/dashboard", label: "Farmer Dashboard" }
		];
		for (const target of navTargets) {
			if (target.keys.some((k) => q.includes(k))) {
				return {
					intent: "OFFLINE_NAVIGATION",
					replyText: "You are offline. Live data cannot be fetched right now, but you can open " + target.label + " or check cached help below.",
					verifiedFacts: [
						"Offline Help: Live weather, APMC prices, and AI tools require internet connectivity.",
						"Emergency Agri Help: Contact your local Krishi Vigyan Kendra (KVK) or Kisan Call Centre (1800-180-1551)."
					],
					knowledgeType: "OFFLINE_FALLBACK",
					sourceLabel: "Offline Help & Local Navigation",
					actionUrl: target.url,
					requiresConfirmation: false
				};
			}
		}
		return {
			intent: "OFFLINE_HELP",
			replyText: "You appear to be offline. Live weather, market prices, and advisor queries require an active internet connection. Connect to the internet to fetch latest records.",
			verifiedFacts: [
				"Cached Safety Note: Never spray unverified chemical mixtures.",
				"Kisan Call Centre (India): 1800-180-1551"
			],
			knowledgeType: "OFFLINE_FALLBACK",
			sourceLabel: "Local Cached Help",
			actionUrl: "/farmer/dashboard",
			requiresConfirmation: false
		};
	}

	function renderAssistantResponse(data) {
		replyCard.classList.remove("d-none");
		lastSpokenReply = data.replyText || "";
		replyTextEl.textContent = lastSpokenReply;
		replyMetaEl.textContent = (data.knowledgeType || "VERIFIED") + " • Source: " + (data.sourceLabel || "Krushi Mitra");

		replyFactsEl.innerHTML = "";
		if (Array.isArray(data.verifiedFacts)) {
			data.verifiedFacts.forEach((f) => {
				const li = document.createElement("li");
				li.textContent = f;
				replyFactsEl.appendChild(li);
			});
		}

		if (data.actionUrl) {
			replyLinkEl.href = data.actionUrl;
			replyLinkEl.classList.remove("d-none");
		} else {
			replyLinkEl.classList.add("d-none");
		}

		if (data.requiresConfirmation) {
			pendingConfirmation = data;
			confirmSummaryEl.textContent = data.pendingActionSummary || "Confirm this record update?";
			confirmCard.classList.remove("d-none");
		} else {
			pendingConfirmation = null;
			confirmCard.classList.add("d-none");
		}
	}

	async function sendConfirmation(confirmed) {
		if (!pendingConfirmation) return;
		const headers = { "Content-Type": "application/json" };
		if (csrfToken) headers[csrfHeader] = csrfToken;
		const resp = await fetch("/farmer/assistant/confirm", {
			method: "POST",
			headers,
			body: JSON.stringify({
				actionType: pendingConfirmation.pendingActionType,
				targetId: pendingConfirmation.pendingTargetId,
				payloadText: pendingConfirmation.pendingActionPayload,
				languageCode: langSelect.value || "en-IN",
				confirmed
			})
		});
		const json = await resp.json();
		if (json && json.data) {
			renderAssistantResponse(json.data);
			saveHistoryEntry(confirmed ? "Confirmed action" : "Cancelled action", json.data.replyText, json.data.intent);
		}
	}

	if (confirmYesBtn) confirmYesBtn.addEventListener("click", () => sendConfirmation(true));
	if (confirmNoBtn) confirmNoBtn.addEventListener("click", () => sendConfirmation(false));

	// Text-to-Speech (SpeechSynthesis) with voice detection & graceful fallback
	if (rateRange && rateLabel) {
		rateRange.addEventListener("input", () => {
			rateLabel.textContent = rateRange.value + "x";
		});
	}

	function speakCurrentReply() {
		if (!lastSpokenReply) return;
		if (!("speechSynthesis" in window)) {
			ttsWarningEl.textContent = "Speech synthesis is not supported in this browser. Read the text response above.";
			ttsWarningEl.classList.remove("d-none");
			return;
		}
		window.speechSynthesis.cancel();
		const targetLang = langSelect.value || "en-IN";
		const voices = window.speechSynthesis.getVoices();
		const matchingVoice = voices.find((v) => v.lang && v.lang.toLowerCase() === targetLang.toLowerCase())
				|| voices.find((v) => v.lang && v.lang.toLowerCase().startsWith(targetLang.split("-")[0].toLowerCase()));

		if (!matchingVoice) {
			ttsWarningEl.textContent = "No native device voice detected for " + targetLang
					+ ". Attempting system fallback while full text remains visible.";
			ttsWarningEl.classList.remove("d-none");
		} else {
			ttsWarningEl.classList.add("d-none");
		}

		const utterance = new SpeechSynthesisUtterance(lastSpokenReply);
		utterance.lang = targetLang;
		if (matchingVoice) utterance.voice = matchingVoice;
		utterance.rate = parseFloat(rateRange ? rateRange.value : "1.0") || 1.0;
		window.speechSynthesis.speak(utterance);
	}

	if (speakBtn) speakBtn.addEventListener("click", speakCurrentReply);
	if (pauseBtn) {
		pauseBtn.addEventListener("click", () => {
			if (!("speechSynthesis" in window)) return;
			if (window.speechSynthesis.paused) {
				window.speechSynthesis.resume();
			} else {
				window.speechSynthesis.pause();
			}
		});
	}
	if (stopBtn) {
		stopBtn.addEventListener("click", () => {
			if ("speechSynthesis" in window) {
				window.speechSynthesis.cancel();
			}
		});
	}

	function loadHistory() {
		try {
			return JSON.parse(localStorage.getItem(HISTORY_KEY) || "[]");
		} catch (e) {
			return [];
		}
	}

	function saveHistoryEntry(q, a, intent) {
		const items = loadHistory();
		items.unshift({ q, a, intent, ts: new Date().toLocaleTimeString() });
		localStorage.setItem(HISTORY_KEY, JSON.stringify(items.slice(0, 12)));
		renderHistory();
	}

	function renderHistory() {
		if (!historyListEl) return;
		const items = loadHistory();
		if (items.length === 0) {
			historyListEl.innerHTML = '<div class="text-muted small">No questions asked in this browser session yet.</div>';
			return;
		}
		historyListEl.innerHTML = "";
		items.forEach((item) => {
			const div = document.createElement("div");
			div.className = "border rounded p-2 mb-2 small";
			const qEl = document.createElement("div");
			qEl.className = "fw-bold text-success";
			qEl.textContent = "Q (" + item.ts + "): " + item.q;
			const aEl = document.createElement("div");
			aEl.className = "text-muted mt-1";
			aEl.textContent = item.a;
			div.appendChild(qEl);
			div.appendChild(aEl);
			historyListEl.appendChild(div);
		});
	}

	if (clearHistoryBtn) {
		clearHistoryBtn.addEventListener("click", () => {
			localStorage.removeItem(HISTORY_KEY);
			renderHistory();
		});
	}

	renderHistory();
});
