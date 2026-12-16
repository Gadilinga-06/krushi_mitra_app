package com.krushimitra.security;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import com.krushimitra.config.AppProperties;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Sliding-window per-IP rate limiter for public authentication endpoints
 * (login, forgot-password, and public registration/onboarding routes).
 */
public class AuthRateLimitFilter extends OncePerRequestFilter {

	private static final long WINDOW_MS = 60_000L;

	private static final Set<String> THROTTLED_PATHS = Set.of(
			"/api/auth/login",
			"/api/auth/forgot-password",
			"/api/auth/reset-password",
			"/api/auth/farmer/register",
			"/api/auth/advisor/register",
			"/api/auth/tenant/register",
			"/api/auth/tenant/onboard",
			"/auth/login",
			"/auth/forgot-password",
			"/auth/reset-password",
			"/auth/register/farmer",
			"/auth/register/advisor",
			"/auth/register/tenant"
	);

	private final AppProperties appProperties;
	private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

	public AuthRateLimitFilter(AppProperties appProperties) {
		this.appProperties = appProperties;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		if (!appProperties.getSecurity().isAuthRateLimitEnabled()) {
			return true;
		}
		if (!HttpMethod.POST.matches(request.getMethod())) {
			return true;
		}
		String uri = request.getRequestURI();
		return uri == null || !THROTTLED_PATHS.contains(uri);
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		int maxRequests = Math.max(1, appProperties.getSecurity().getAuthMaxRequestsPerMinute());
		String clientKey = resolveClientIp(request) + "|" + request.getRequestURI();
		long now = Instant.now().toEpochMilli();

		WindowCounter counter = counters.compute(clientKey, (k, existing) -> {
			if (existing == null || now - existing.windowStartMs >= WINDOW_MS) {
				return new WindowCounter(now);
			}
			return existing;
		});

		if (counter.count.incrementAndGet() > maxRequests) {
			response.setHeader("Retry-After", "60");
			SecurityFilterErrorWriter.writeError(
					request,
					response,
					HttpStatus.TOO_MANY_REQUESTS.value(),
					"Too many authentication attempts. Please wait a minute before retrying.");
			return;
		}

		if (counters.size() > 5_000) {
			counters.entrySet().removeIf(e -> now - e.getValue().windowStartMs >= WINDOW_MS);
		}

		filterChain.doFilter(request, response);
	}

	public void clearBuckets() {
		counters.clear();
	}

	private String resolveClientIp(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (StringUtils.hasText(forwarded)) {
			int comma = forwarded.indexOf(',');
			return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
		}
		return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
	}

	private static final class WindowCounter {
		private final long windowStartMs;
		private final AtomicInteger count = new AtomicInteger(0);

		private WindowCounter(long windowStartMs) {
			this.windowStartMs = windowStartMs;
		}
	}
}
