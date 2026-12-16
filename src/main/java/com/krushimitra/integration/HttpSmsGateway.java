package com.krushimitra.integration;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import com.krushimitra.config.AppProperties;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ExternalApiException;

/**
 * Sends OTP messages to an external SMS gateway when configured.
 * Supports configurable header name and prefix (e.g. "Authorization: Bearer", "authkey: ", "authorization: ").
 * Fails strictly in production if SMS credentials are missing.
 */
@Component
public class HttpSmsGateway implements SmsGateway {

	public static final String PROVIDER_CODE = "SMS_GATEWAY";
	private static final Logger log = LoggerFactory.getLogger(HttpSmsGateway.class);

	private final AppProperties appProperties;
	private final Environment environment;
	private final ResilientHttpClientHelper httpHelper;

	public HttpSmsGateway(AppProperties appProperties, Environment environment, RestClient.Builder restClientBuilder) {
		this(appProperties, environment, new ResilientHttpClientHelper(restClientBuilder, appProperties));
	}

	@Autowired
	public HttpSmsGateway(
			AppProperties appProperties,
			Environment environment,
			ResilientHttpClientHelper httpHelper) {
		this.appProperties = appProperties;
		this.environment = environment;
		this.httpHelper = httpHelper;
	}

	@Override
	public void sendOtp(String mobileNumber, String otp, int expiryMinutes) {
		String message = "Your Krushi Mitra OTP is " + otp + ". Valid for " + expiryMinutes + " minutes.";
		sendSms(mobileNumber, message);
	}

	@Override
	public void sendSms(String mobileNumber, String message) {
		var cfg = appProperties.getIntegrations();
		String smsApiUrl = ExternalCredentialSanitizer.sanitizeValue(cfg.getSmsApiUrl());
		String smsApiKey = ExternalCredentialSanitizer.sanitizeValue(cfg.getSmsApiKey());

		if (smsApiUrl != null && ExternalCredentialSanitizer.isUsableCredential(smsApiKey)) {
			String headerName = StringUtils.hasText(cfg.getSmsAuthHeader())
					? cfg.getSmsAuthHeader().trim()
					: "Authorization";
			String prefix = cfg.getSmsAuthPrefix() != null ? cfg.getSmsAuthPrefix().trim() : "Bearer";
			String headerValue = prefix.isEmpty() ? smsApiKey : prefix + " " + smsApiKey;

			try {
				httpHelper.executeRequest(PROVIDER_CODE, "POST", smsApiUrl, () -> {
					httpHelper.client().post()
							.uri(smsApiUrl)
							.contentType(MediaType.APPLICATION_JSON)
							.header(headerName, headerValue)
							.body(Map.of("to", mobileNumber, "message", message))
							.retrieve()
							.toBodilessEntity();
					return null;
				});
				return;
			} catch (ExternalApiException ex) {
				throw new BusinessValidationException(
						"Unable to deliver SMS right now (" + ex.getCategory() + ").");
			}
		}

		if (environment.acceptsProfiles(Profiles.of("dev", "test"))) {
			log.info("[DEV-ONLY SMS] To {}: {}", mobileNumber, message);
			return;
		}

		throw new BusinessValidationException("SMS service is not configured. Please contact the administrator.");
	}
}
