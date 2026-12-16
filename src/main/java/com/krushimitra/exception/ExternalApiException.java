package com.krushimitra.exception;

/**
 * Safe, sanitized exception representing failures from external API providers.
 * Never embeds API keys, Authorization headers, or secret query parameters.
 */
public class ExternalApiException extends RuntimeException {

	public enum ErrorCategory {
		MISCONFIGURED,
		BAD_REQUEST,
		UNAUTHORIZED,
		FORBIDDEN,
		NOT_FOUND,
		TIMEOUT,
		RATE_LIMITED,
		SERVER_ERROR,
		MALFORMED_RESPONSE,
		NETWORK_ERROR
	}

	private final String providerCode;
	private final String httpMethod;
	private final String sanitizedEndpoint;
	private final int statusCode;
	private final ErrorCategory category;
	private final String sanitizedBody;
	private final String userMessage;

	public ExternalApiException(
			String providerCode,
			String httpMethod,
			String sanitizedEndpoint,
			int statusCode,
			ErrorCategory category,
			String sanitizedBody,
			String userMessage,
			Throwable cause) {
		super(buildSafeMessage(providerCode, httpMethod, sanitizedEndpoint, statusCode, category, userMessage), cause);
		this.providerCode = providerCode;
		this.httpMethod = httpMethod;
		this.sanitizedEndpoint = sanitizedEndpoint;
		this.statusCode = statusCode;
		this.category = category;
		this.sanitizedBody = sanitizedBody;
		this.userMessage = userMessage;
	}

	private static String buildSafeMessage(
			String providerCode,
			String httpMethod,
			String sanitizedEndpoint,
			int statusCode,
			ErrorCategory category,
			String userMessage) {
		return "[" + providerCode + "] " + httpMethod + " " + sanitizedEndpoint
				+ " failed (" + category + ", HTTP " + statusCode + "): " + userMessage;
	}

	public String getProviderCode() {
		return providerCode;
	}

	public String getHttpMethod() {
		return httpMethod;
	}

	public String getSanitizedEndpoint() {
		return sanitizedEndpoint;
	}

	public int getStatusCode() {
		return statusCode;
	}

	public ErrorCategory getCategory() {
		return category;
	}

	public String getSanitizedBody() {
		return sanitizedBody;
	}

	public String getUserMessage() {
		return userMessage;
	}
}
