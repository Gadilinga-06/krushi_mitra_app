const CACHE_NAME = "krushi-mitra-shell-v2";
const STATIC_ASSETS = [
	"/css/app.css",
	"/js/dashboard.js",
	"/js/login-motion.js",
	"/js/voice-assistant.js",
	"/images/login-farm-sunrise.jpg",
	"/images/icon-192.png",
	"/images/icon-512.png",
	"/manifest.webmanifest",
	"/offline.html"
];

self.addEventListener("install", (event) => {
	event.waitUntil(
		caches.open(CACHE_NAME)
			.then((cache) => cache.addAll(STATIC_ASSETS))
			.then(() => self.skipWaiting())
	);
});

self.addEventListener("activate", (event) => {
	event.waitUntil(
		caches.keys()
			.then((keys) => Promise.all(
				keys.filter((key) => key !== CACHE_NAME).map((key) => caches.delete(key))
			))
			.then(() => self.clients.claim())
	);
});

self.addEventListener("fetch", (event) => {
	const req = event.request;
	if (req.method !== "GET") {
		return;
	}
	const url = new URL(req.url);
	if (url.origin !== self.location.origin) {
		return;
	}
	// Never cache API endpoints, private uploads, or auth transitions
	if (url.pathname.startsWith("/api/") || url.pathname.startsWith("/auth/")) {
		return;
	}

	const isStaticAsset =
		url.pathname.startsWith("/css/") ||
		url.pathname.startsWith("/js/") ||
		url.pathname.startsWith("/images/") ||
		url.pathname === "/manifest.webmanifest" ||
		url.pathname === "/offline.html";

	if (isStaticAsset) {
		event.respondWith(
			caches.match(req).then((cached) => {
				if (cached) {
					return cached;
				}
				return fetch(req).then((res) => {
					if (res && res.ok) {
						const copy = res.clone();
						caches.open(CACHE_NAME).then((cache) => cache.put(req, copy));
					}
					return res;
				});
			})
		);
		return;
	}

	if (req.mode === "navigate") {
		event.respondWith(
			fetch(req).catch(() =>
				caches.match(req).then((cached) => cached || caches.match("/offline.html"))
			)
		);
	}
});
