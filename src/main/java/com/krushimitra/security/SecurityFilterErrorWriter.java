package com.krushimitra.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

/**
 * Writes structured HTTP 401/403 JSON or safe HTML error responses from servlet filters
 * without invoking Spring MVC exception resolvers or leaking internal stack traces.
 */
final class SecurityFilterErrorWriter {

	private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

	private SecurityFilterErrorWriter() {
	}

	static void writeError(
			HttpServletRequest request,
			HttpServletResponse response,
			int status,
			String safeMessage) throws IOException {
		if (response.isCommitted()) {
			return;
		}
		response.setStatus(status);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		if (isJsonExpected(request)) {
			writeJsonBody(request, response, status, safeMessage);
			return;
		}
		response.setContentType("text/html;charset=UTF-8");
		String phrase = HttpStatus.valueOf(status).getReasonPhrase();
		String html = """
				<!DOCTYPE html>
				<html lang="en">
				<head><meta charset="UTF-8"><title>%d %s — Krushi Mitra</title></head>
				<body style="font-family:system-ui,sans-serif;background:#f4f8f3;padding:2rem;">
				  <div style="max-width:520px;margin:2rem auto;background:#fff;padding:2rem;border-radius:12px;border:1px solid #dce8dc;">
				    <h1 style="margin-top:0;color:#b71c1c;">%d %s</h1>
				    <p>%s</p>
				    <a href="/auth/login" style="color:#1b5e20;font-weight:600;">Return to Sign In</a>
				  </div>
				</body>
				</html>
				""".formatted(status, escapeHtml(phrase), status, escapeHtml(phrase), escapeHtml(safeMessage));
		response.getWriter().write(html);
	}

	static void writeJsonError(
			HttpServletRequest request,
			HttpServletResponse response,
			int status,
			String safeMessage) throws IOException {
		if (response.isCommitted()) {
			return;
		}
		response.setStatus(status);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		writeJsonBody(request, response, status, safeMessage);
	}

	private static void writeJsonBody(
			HttpServletRequest request,
			HttpServletResponse response,
			int status,
			String safeMessage) throws IOException {
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		HttpStatus httpStatus = HttpStatus.valueOf(status);
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("success", false);
		payload.put("status", httpStatus.value());
		payload.put("error", httpStatus.getReasonPhrase());
		payload.put("message", safeMessage);
		payload.put("path", request.getRequestURI());
		payload.put("timestamp", Instant.now().toString());
		response.getWriter().write(OBJECT_MAPPER.writeValueAsString(payload));
	}

	private static boolean isJsonExpected(HttpServletRequest request) {
		String uri = request.getRequestURI();
		String accept = request.getHeader("Accept");
		return (uri != null && uri.startsWith("/api/"))
				|| (accept != null && accept.contains(MediaType.APPLICATION_JSON_VALUE));
	}

	private static String escapeHtml(String value) {
		if (value == null) {
			return "";
		}
		return value
				.replace("&", "&amp;")
				.replace("<", "&lt;")
				.replace(">", "&gt;")
				.replace("\"", "&quot;")
				.replace("'", "&#39;");
	}
}
