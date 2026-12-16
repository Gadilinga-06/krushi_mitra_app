package com.krushimitra.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Strongly-typed externalized configuration properties for Krushi Mitra.
 */
@ConfigurationProperties(prefix = "krushimitra")
public class AppProperties {

	private App app = new App();
	private Security security = new Security();
	private Storage storage = new Storage();
	private Integrations integrations = new Integrations();

	public App getApp() {
		return app;
	}

	public void setApp(App app) {
		this.app = app;
	}

	public Security getSecurity() {
		return security;
	}

	public void setSecurity(Security security) {
		this.security = security;
	}

	public Storage getStorage() {
		return storage;
	}

	public void setStorage(Storage storage) {
		this.storage = storage;
	}

	public Integrations getIntegrations() {
		return integrations;
	}

	public void setIntegrations(Integrations integrations) {
		this.integrations = integrations;
	}

	public static class App {
		private String baseUrl = "http://localhost:8080";
		private String allowedOrigins = "http://localhost:8080,http://127.0.0.1:8080";

		public String getBaseUrl() {
			return baseUrl;
		}

		public void setBaseUrl(String baseUrl) {
			this.baseUrl = baseUrl;
		}

		public String getAllowedOrigins() {
			return allowedOrigins;
		}

		public void setAllowedOrigins(String allowedOrigins) {
			this.allowedOrigins = allowedOrigins;
		}
	}

	public static class Security {
		private String jwtSecret;
		private long jwtExpirationMs = 86400000L;
		private int otpExpiryMinutes = 5;
		private int otpResendCooldownSeconds = 60;
		private int maxOtpAttempts = 5;
		private int maxLoginAttempts = 5;
		private int lockDurationMinutes = 15;
		private int emailVerificationExpiryHours = 24;
		private int passwordResetExpiryMinutes = 30;
		private String adminBootstrapEmail;
		private String adminBootstrapPassword;
		private String adminBootstrapName = "Platform Administrator";
		private boolean authRateLimitEnabled = true;
		private int authMaxRequestsPerMinute = 30;

		public String getJwtSecret() {
			return jwtSecret;
		}

		public void setJwtSecret(String jwtSecret) {
			this.jwtSecret = jwtSecret;
		}

		public long getJwtExpirationMs() {
			return jwtExpirationMs;
		}

		public void setJwtExpirationMs(long jwtExpirationMs) {
			this.jwtExpirationMs = jwtExpirationMs;
		}

		public int getOtpExpiryMinutes() {
			return otpExpiryMinutes;
		}

		public void setOtpExpiryMinutes(int otpExpiryMinutes) {
			this.otpExpiryMinutes = otpExpiryMinutes;
		}

		public int getOtpResendCooldownSeconds() {
			return otpResendCooldownSeconds;
		}

		public void setOtpResendCooldownSeconds(int otpResendCooldownSeconds) {
			this.otpResendCooldownSeconds = otpResendCooldownSeconds;
		}

		public int getMaxOtpAttempts() {
			return maxOtpAttempts;
		}

		public void setMaxOtpAttempts(int maxOtpAttempts) {
			this.maxOtpAttempts = maxOtpAttempts;
		}

		public int getMaxLoginAttempts() {
			return maxLoginAttempts;
		}

		public void setMaxLoginAttempts(int maxLoginAttempts) {
			this.maxLoginAttempts = maxLoginAttempts;
		}

		public int getLockDurationMinutes() {
			return lockDurationMinutes;
		}

		public void setLockDurationMinutes(int lockDurationMinutes) {
			this.lockDurationMinutes = lockDurationMinutes;
		}

		public int getEmailVerificationExpiryHours() {
			return emailVerificationExpiryHours;
		}

		public void setEmailVerificationExpiryHours(int emailVerificationExpiryHours) {
			this.emailVerificationExpiryHours = emailVerificationExpiryHours;
		}

		public int getPasswordResetExpiryMinutes() {
			return passwordResetExpiryMinutes;
		}

		public void setPasswordResetExpiryMinutes(int passwordResetExpiryMinutes) {
			this.passwordResetExpiryMinutes = passwordResetExpiryMinutes;
		}

		public String getAdminBootstrapEmail() {
			return adminBootstrapEmail;
		}

		public void setAdminBootstrapEmail(String adminBootstrapEmail) {
			this.adminBootstrapEmail = adminBootstrapEmail;
		}

		public String getAdminBootstrapPassword() {
			return adminBootstrapPassword;
		}

		public void setAdminBootstrapPassword(String adminBootstrapPassword) {
			this.adminBootstrapPassword = adminBootstrapPassword;
		}

		public String getAdminBootstrapName() {
			return adminBootstrapName;
		}

		public void setAdminBootstrapName(String adminBootstrapName) {
			this.adminBootstrapName = adminBootstrapName;
		}

		public boolean isAuthRateLimitEnabled() {
			return authRateLimitEnabled;
		}

		public void setAuthRateLimitEnabled(boolean authRateLimitEnabled) {
			this.authRateLimitEnabled = authRateLimitEnabled;
		}

		public int getAuthMaxRequestsPerMinute() {
			return authMaxRequestsPerMinute;
		}

		public void setAuthMaxRequestsPerMinute(int authMaxRequestsPerMinute) {
			this.authMaxRequestsPerMinute = authMaxRequestsPerMinute;
		}
	}

	public static class Storage {
		private String uploadDir = "uploads";
		private String documentEncryptionKey;

		public String getUploadDir() {
			return uploadDir;
		}

		public void setUploadDir(String uploadDir) {
			this.uploadDir = uploadDir;
		}

		public String getDocumentEncryptionKey() {
			return documentEncryptionKey;
		}

		public void setDocumentEncryptionKey(String documentEncryptionKey) {
			this.documentEncryptionKey = documentEncryptionKey;
		}
	}

	public static class Integrations {
		private String smsApiUrl;
		private String smsApiKey;
		private String smsAuthHeader = "Authorization";
		private String smsAuthPrefix = "Bearer";
		private String weatherApiUrl;
		private String weatherApiKey;
		private boolean openMeteoEnabled = false;
		private boolean imdEnabled = false;
		private String imdBaseUrl = "https://api.imd.gov.in";
		private String imdEmail;
		private String imdPassword;
		private String imdApiKey;
		private int imdTokenTtlMinutes = 50;
		private boolean marketSyncEnabled = false;
		private String marketApiUrl;
		private String marketApiKey;
		private int httpConnectTimeoutMs = 5000;
		private int httpReadTimeoutMs = 10000;
		private int syncMaxRetries = 2;
		private int weatherStaleHours = 6;
		private int marketStaleDays = 2;
		private String diseaseAiUrl;
		private String diseaseAiKey;
		private String diseasePlantidKey;
		private String diseaseHfKey;
		private boolean diseasePlantidEnabled = false;
		private boolean diseaseHfEnabled = false;
		private String diseaseHfUrl;
		private double diseaseMinConfidence = 0.55;
		private int maxDiseaseUploadsPerHour = 10;
		private boolean myschemeApiEnabled = false;
		private String myschemeApiUrl;
		private String myschemeApiKey;
		private String myschemeClientId;
		private boolean assistantLlmEnabled = false;
		private String assistantLlmUrl;
		private String assistantLlmKey;

		public String getSmsApiUrl() {
			return smsApiUrl;
		}

		public void setSmsApiUrl(String smsApiUrl) {
			this.smsApiUrl = smsApiUrl;
		}

		public String getSmsApiKey() {
			return smsApiKey;
		}

		public void setSmsApiKey(String smsApiKey) {
			this.smsApiKey = smsApiKey;
		}

		public String getWeatherApiUrl() {
			return weatherApiUrl;
		}

		public void setWeatherApiUrl(String weatherApiUrl) {
			this.weatherApiUrl = weatherApiUrl;
		}

		public String getWeatherApiKey() {
			return weatherApiKey;
		}

		public void setWeatherApiKey(String weatherApiKey) {
			this.weatherApiKey = weatherApiKey;
		}

		public String getMarketApiUrl() {
			return marketApiUrl;
		}

		public void setMarketApiUrl(String marketApiUrl) {
			this.marketApiUrl = marketApiUrl;
		}

		public String getMarketApiKey() {
			return marketApiKey;
		}

		public void setMarketApiKey(String marketApiKey) {
			this.marketApiKey = marketApiKey;
		}

		public String getDiseaseAiUrl() {
			return diseaseAiUrl;
		}

		public void setDiseaseAiUrl(String diseaseAiUrl) {
			this.diseaseAiUrl = diseaseAiUrl;
		}

		public String getDiseaseAiKey() {
			return diseaseAiKey;
		}

		public void setDiseaseAiKey(String diseaseAiKey) {
			this.diseaseAiKey = diseaseAiKey;
		}

		public boolean isDiseasePlantidEnabled() { return diseasePlantidEnabled; }
		public void setDiseasePlantidEnabled(boolean diseasePlantidEnabled) { this.diseasePlantidEnabled = diseasePlantidEnabled; }
		public boolean isDiseaseHfEnabled() { return diseaseHfEnabled; }
		public void setDiseaseHfEnabled(boolean diseaseHfEnabled) { this.diseaseHfEnabled = diseaseHfEnabled; }
		public String getDiseaseHfUrl() { return diseaseHfUrl; }
		public void setDiseaseHfUrl(String diseaseHfUrl) { this.diseaseHfUrl = diseaseHfUrl; }
		public double getDiseaseMinConfidence() { return diseaseMinConfidence; }
		public void setDiseaseMinConfidence(double diseaseMinConfidence) { this.diseaseMinConfidence = diseaseMinConfidence; }
		public int getMaxDiseaseUploadsPerHour() { return maxDiseaseUploadsPerHour; }
		public void setMaxDiseaseUploadsPerHour(int maxDiseaseUploadsPerHour) { this.maxDiseaseUploadsPerHour = maxDiseaseUploadsPerHour; }

		public boolean isOpenMeteoEnabled() { return openMeteoEnabled; }
		public void setOpenMeteoEnabled(boolean openMeteoEnabled) { this.openMeteoEnabled = openMeteoEnabled; }
		public boolean isImdEnabled() { return imdEnabled; }
		public void setImdEnabled(boolean imdEnabled) { this.imdEnabled = imdEnabled; }
		public String getImdBaseUrl() { return imdBaseUrl; }
		public void setImdBaseUrl(String imdBaseUrl) { this.imdBaseUrl = imdBaseUrl; }
		public String getImdEmail() { return imdEmail; }
		public void setImdEmail(String imdEmail) { this.imdEmail = imdEmail; }
		public String getImdPassword() { return imdPassword; }
		public void setImdPassword(String imdPassword) { this.imdPassword = imdPassword; }
		public String getImdApiKey() { return imdApiKey; }
		public void setImdApiKey(String imdApiKey) { this.imdApiKey = imdApiKey; }
		public boolean isMarketSyncEnabled() { return marketSyncEnabled; }
		public void setMarketSyncEnabled(boolean marketSyncEnabled) { this.marketSyncEnabled = marketSyncEnabled; }
		public int getHttpConnectTimeoutMs() { return httpConnectTimeoutMs; }
		public void setHttpConnectTimeoutMs(int httpConnectTimeoutMs) { this.httpConnectTimeoutMs = httpConnectTimeoutMs; }
		public int getHttpReadTimeoutMs() { return httpReadTimeoutMs; }
		public void setHttpReadTimeoutMs(int httpReadTimeoutMs) { this.httpReadTimeoutMs = httpReadTimeoutMs; }
		public int getSyncMaxRetries() { return syncMaxRetries; }
		public void setSyncMaxRetries(int syncMaxRetries) { this.syncMaxRetries = syncMaxRetries; }
		public int getWeatherStaleHours() { return weatherStaleHours; }
		public void setWeatherStaleHours(int weatherStaleHours) { this.weatherStaleHours = weatherStaleHours; }
		public int getMarketStaleDays() { return marketStaleDays; }
		public void setMarketStaleDays(int marketStaleDays) { this.marketStaleDays = marketStaleDays; }
		public boolean isMyschemeApiEnabled() { return myschemeApiEnabled; }
		public void setMyschemeApiEnabled(boolean myschemeApiEnabled) { this.myschemeApiEnabled = myschemeApiEnabled; }
		public String getMyschemeApiUrl() { return myschemeApiUrl; }
		public void setMyschemeApiUrl(String myschemeApiUrl) { this.myschemeApiUrl = myschemeApiUrl; }
		public String getMyschemeApiKey() { return myschemeApiKey; }
		public void setMyschemeApiKey(String myschemeApiKey) { this.myschemeApiKey = myschemeApiKey; }
		public boolean isAssistantLlmEnabled() { return assistantLlmEnabled; }
		public void setAssistantLlmEnabled(boolean assistantLlmEnabled) { this.assistantLlmEnabled = assistantLlmEnabled; }
		public String getAssistantLlmUrl() { return assistantLlmUrl; }
		public void setAssistantLlmUrl(String assistantLlmUrl) { this.assistantLlmUrl = assistantLlmUrl; }
		public String getAssistantLlmKey() { return assistantLlmKey; }
		public void setAssistantLlmKey(String assistantLlmKey) { this.assistantLlmKey = assistantLlmKey; }

		public String getSmsAuthHeader() { return smsAuthHeader; }
		public void setSmsAuthHeader(String smsAuthHeader) { this.smsAuthHeader = smsAuthHeader; }
		public String getSmsAuthPrefix() { return smsAuthPrefix; }
		public void setSmsAuthPrefix(String smsAuthPrefix) { this.smsAuthPrefix = smsAuthPrefix; }
		public int getImdTokenTtlMinutes() { return imdTokenTtlMinutes; }
		public void setImdTokenTtlMinutes(int imdTokenTtlMinutes) { this.imdTokenTtlMinutes = imdTokenTtlMinutes; }
		public String getDiseasePlantidKey() { return diseasePlantidKey; }
		public void setDiseasePlantidKey(String diseasePlantidKey) { this.diseasePlantidKey = diseasePlantidKey; }
		public String getDiseaseHfKey() { return diseaseHfKey; }
		public void setDiseaseHfKey(String diseaseHfKey) { this.diseaseHfKey = diseaseHfKey; }
		public String getMyschemeClientId() { return myschemeClientId; }
		public void setMyschemeClientId(String myschemeClientId) { this.myschemeClientId = myschemeClientId; }

		/**
		 * Resolves the Kindwise Plant.id key without ever sending a Hugging Face token (hf_...).
		 */
		public String resolvePlantIdApiKey() {
			if (com.krushimitra.integration.ExternalCredentialSanitizer.isUsableCredential(diseasePlantidKey)) {
				return com.krushimitra.integration.ExternalCredentialSanitizer.sanitizeValue(diseasePlantidKey);
			}
			if (com.krushimitra.integration.ExternalCredentialSanitizer.isUsableCredential(diseaseAiKey)) {
				String legacy = com.krushimitra.integration.ExternalCredentialSanitizer.sanitizeValue(diseaseAiKey);
				if (legacy != null && !legacy.startsWith("hf_") && !diseaseHfEnabled) {
					return legacy;
				}
			}
			return null;
		}

		/**
		 * Resolves the Hugging Face inference token without ever sending a Plant.id-only credential.
		 */
		public String resolveHuggingFaceApiKey() {
			if (com.krushimitra.integration.ExternalCredentialSanitizer.isUsableCredential(diseaseHfKey)) {
				return com.krushimitra.integration.ExternalCredentialSanitizer.sanitizeValue(diseaseHfKey);
			}
			if (com.krushimitra.integration.ExternalCredentialSanitizer.isUsableCredential(diseaseAiKey)) {
				String legacy = com.krushimitra.integration.ExternalCredentialSanitizer.sanitizeValue(diseaseAiKey);
				if (legacy != null && (legacy.startsWith("hf_") || !diseasePlantidEnabled)) {
					return legacy;
				}
			}
			return null;
		}
	}
}
