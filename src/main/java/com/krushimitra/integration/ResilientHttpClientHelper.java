package com.krushimitra.integration;

import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.krushimitra.config.AppProperties;
import com.krushimitra.exception.ExternalApiException;
import com.krushimitra.exception.ExternalApiException.ErrorCategory;

/**
 * Provides timeout-configured RestClient instances, bounded retries for transient errors,
 * and strict 4xx/5xx/timeout classification with secret redaction.
 */
@Component
public class ResilientHttpClientHelper {

	private static final Logger log = LoggerFactory.getLogger(ResilientHttpClientHelper.class);

	private final RestClient restClient;
	private final int maxRetries;

	@org.springframework.beans.factory.annotation.Autowired
	public ResilientHttpClientHelper(RestClient.Builder builder, AppProperties appProperties) {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(Duration.ofMillis(appProperties.getIntegrations().getHttpConnectTimeoutMs()));
		factory.setReadTimeout(Duration.ofMillis(appProperties.getIntegrations().getHttpReadTimeoutMs()));
		this.restClient = builder.requestFactory(factory).build();
		this.maxRetries = Math.max(0, appProperties.getIntegrations().getSyncMaxRetries());
	}

	ResilientHttpClientHelper(RestClient prebuiltClient, AppProperties appProperties) {
		this.restClient = prebuiltClient;
		this.maxRetries = Math.max(0, appProperties.getIntegrations().getSyncMaxRetries());
	}

	public RestClient client() {
		return restClient;
	}

	public <T> T executeWithRetry(String operationName, Supplier<T> call) {
		return executeRequest(operationName, "HTTP", operationName, call);
	}

	public <T> T executeRequest(
			String providerCode,
			String httpMethod,
			String endpointUrl,
			Supplier<T> call) {
		String safeEndpoint = sanitizeEndpoint(endpointUrl);
		int attempt = 0;
		while (true) {
			try {
				return call.get();
			} catch (HttpClientErrorException ex) {
				ExternalApiException mapped = mapClientError(providerCode, httpMethod, safeEndpoint, ex);
				log.warn("External API client error [{}] {} {} -> HTTP {} ({}): {}",
						providerCode, httpMethod, safeEndpoint, mapped.getStatusCode(),
						mapped.getCategory(), mapped.getSanitizedBody());
				throw mapped;
			} catch (HttpServerErrorException ex) {
				attempt++;
				int status = ex.getStatusCode().value();
				String body = ExternalCredentialSanitizer.sanitizeErrorBody(ex.getResponseBodyAsString());
				if (attempt > maxRetries) {
					ExternalApiException mapped = new ExternalApiException(
							providerCode, httpMethod, safeEndpoint, status, ErrorCategory.SERVER_ERROR, body,
							providerCode + " is temporarily experiencing server issues. Please retry later.", ex);
					log.error("External API server error [{}] {} {} failed after {} attempt(s) -> HTTP {}: {}",
							providerCode, httpMethod, safeEndpoint, attempt, status, body);
					throw mapped;
				}
				log.warn("External API server error [{}] {} {} (attempt {}/{}) -> HTTP {}",
						providerCode, httpMethod, safeEndpoint, attempt, maxRetries + 1, status);
				sleepBackoff(attempt, ex);
			} catch (ResourceAccessException ex) {
				attempt++;
				boolean isTimeout = isTimeoutException(ex);
				int status = isTimeout ? 408 : 0;
				ErrorCategory category = isTimeout ? ErrorCategory.TIMEOUT : ErrorCategory.NETWORK_ERROR;
				String safeMsg = ExternalCredentialSanitizer.redactSecrets(ex.getMessage());
				if (attempt > maxRetries) {
					ExternalApiException mapped = new ExternalApiException(
							providerCode, httpMethod, safeEndpoint, status, category, safeMsg,
							isTimeout ? providerCode + " request timed out." : "Unable to reach " + providerCode + ".",
							ex);
					log.error("External API {} [{}] {} {} failed after {} attempt(s): {}",
							category, providerCode, httpMethod, safeEndpoint, attempt, safeMsg);
					throw mapped;
				}
				log.warn("External API {} [{}] {} {} (attempt {}/{}): {}",
						category, providerCode, httpMethod, safeEndpoint, attempt, maxRetries + 1, safeMsg);
				sleepBackoff(attempt, ex);
			} catch (RestClientException ex) {
				String safeMsg = ExternalCredentialSanitizer.redactSecrets(ex.getMessage());
				throw new ExternalApiException(
						providerCode, httpMethod, safeEndpoint, 0, ErrorCategory.MALFORMED_RESPONSE, safeMsg,
						providerCode + " returned an unreadable or invalid response.", ex);
			}
		}
	}

	private ExternalApiException mapClientError(
			String providerCode,
			String httpMethod,
			String safeEndpoint,
			HttpClientErrorException ex) {
		HttpStatusCode statusCode = ex.getStatusCode();
		int status = statusCode.value();
		String body = ExternalCredentialSanitizer.sanitizeErrorBody(ex.getResponseBodyAsString());

		return switch (status) {
			case 400 -> new ExternalApiException(providerCode, httpMethod, safeEndpoint, status,
					ErrorCategory.BAD_REQUEST, body,
					providerCode + " rejected the request parameters.", ex);
			case 401 -> new ExternalApiException(providerCode, httpMethod, safeEndpoint, status,
					ErrorCategory.UNAUTHORIZED, body,
					providerCode + " authentication failed (HTTP 401). Verify API credentials and auth header configuration.",
					ex);
			case 403 -> new ExternalApiException(providerCode, httpMethod, safeEndpoint, status,
					ErrorCategory.FORBIDDEN, body,
					providerCode + " denied access (HTTP 403). Check account permissions, IP whitelist, or plan activation.",
					ex);
			case 404 -> new ExternalApiException(providerCode, httpMethod, safeEndpoint, status,
					ErrorCategory.NOT_FOUND, body,
					providerCode + " endpoint or resource was not found (HTTP 404).", ex);
			case 408 -> new ExternalApiException(providerCode, httpMethod, safeEndpoint, status,
					ErrorCategory.TIMEOUT, body,
					providerCode + " request timed out (HTTP 408).", ex);
			case 429 -> new ExternalApiException(providerCode, httpMethod, safeEndpoint, status,
					ErrorCategory.RATE_LIMITED, body,
					providerCode + " rate limit reached (HTTP 429). Please retry later.", ex);
			default -> new ExternalApiException(providerCode, httpMethod, safeEndpoint, status,
					ErrorCategory.BAD_REQUEST, body,
					providerCode + " returned client error HTTP " + status + ".", ex);
		};
	}

	private String sanitizeEndpoint(String endpointUrl) {
		if (endpointUrl == null) {
			return "";
		}
		int qIdx = endpointUrl.indexOf('?');
		String base = qIdx >= 0 ? endpointUrl.substring(0, qIdx) : endpointUrl;
		return ExternalCredentialSanitizer.redactSecrets(base);
	}

	private boolean isTimeoutException(Throwable ex) {
		Throwable cur = ex;
		while (cur != null) {
			if (cur instanceof SocketTimeoutException
					|| (cur.getMessage() != null && cur.getMessage().toLowerCase().contains("timed out"))) {
				return true;
			}
			cur = cur.getCause();
		}
		return false;
	}

	private void sleepBackoff(int attempt, RuntimeException original) {
		try {
			Thread.sleep(250L * attempt);
		} catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			throw original;
		}
	}
}
