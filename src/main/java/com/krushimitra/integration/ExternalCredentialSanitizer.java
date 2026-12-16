package com.krushimitra.integration;

import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.util.StringUtils;

/**
 * Sanitizes external API credentials, endpoints, and error snippets so secrets
 * or accidental quotes/placeholders never cause 401 failures or leak into logs.
 */
public final class ExternalCredentialSanitizer {

	private static final Pattern SECRET_QUERY_PARAM = Pattern.compile(
			"(?i)([?&](?:api[-_]?key|apikey|key|token|access_token|secret|password|authkey)=)([^&\\s]+)");

	private static final Pattern BEARER_VALUE = Pattern.compile(
			"(?i)(Bearer\\s+)[A-Za-z0-9._\\-+/=]+");

	private ExternalCredentialSanitizer() {
	}

	/**
	 * Trims whitespace and strips accidental matching single or double quotes around env values.
	 */
	public static String sanitizeValue(String raw) {
		if (!StringUtils.hasText(raw)) {
			return null;
		}
		String trimmed = raw.trim();
		while (trimmed.length() >= 2
				&& ((trimmed.startsWith("\"") && trimmed.endsWith("\""))
				|| (trimmed.startsWith("'") && trimmed.endsWith("'")))) {
			trimmed = trimmed.substring(1, trimmed.length() - 1).trim();
		}
		return trimmed.isEmpty() ? null : trimmed;
	}

	/**
	 * Returns true only when the sanitized credential is non-empty and not a common placeholder.
	 */
	public static boolean isUsableCredential(String raw) {
		String clean = sanitizeValue(raw);
		if (clean == null) {
			return false;
		}
		String upper = clean.toUpperCase(Locale.ROOT);
		if (upper.startsWith("YOUR_")
				|| upper.startsWith("REPLACE_")
				|| upper.startsWith("ENTER_")
				|| upper.contains("PLACEHOLDER")
				|| upper.equals("CHANGEME")
				|| upper.equals("NONE")
				|| upper.equals("NULL")
				|| upper.equals("UNDEFINED")
				|| (clean.startsWith("<") && clean.endsWith(">"))) {
			return false;
		}
		return true;
	}

	/**
	 * Strips sensitive query parameters and bearer tokens from URLs or error text before logging.
	 */
	public static String redactSecrets(String text) {
		if (text == null) {
			return "";
		}
		String redacted = SECRET_QUERY_PARAM.matcher(text).replaceAll("$1[REDACTED]");
		redacted = BEARER_VALUE.matcher(redacted).replaceAll("$1[REDACTED]");
		return redacted;
	}

	/**
	 * Truncates and redacts an HTTP response body for safe diagnostics.
	 */
	public static String sanitizeErrorBody(String body) {
		if (!StringUtils.hasText(body)) {
			return "";
		}
		String singleLine = redactSecrets(body.replaceAll("[\\r\\n]+", " ").trim());
		return singleLine.length() > 300 ? singleLine.substring(0, 300) + "..." : singleLine;
	}
}
