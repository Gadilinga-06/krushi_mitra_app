package com.krushimitra.constants;

import java.util.Arrays;

public enum AssistantLanguage {
	KANNADA("kn", "kn-IN", "ಕನ್ನಡ (Kannada)"),
	ENGLISH("en", "en-IN", "English (India)"),
	HINDI("hi", "hi-IN", "हिन्दी (Hindi)"),
	TELUGU("te", "te-IN", "తెలుగు (Telugu)"),
	TAMIL("ta", "ta-IN", "தமிழ் (Tamil)"),
	MARATHI("mr", "mr-IN", "मराठी (Marathi)");

	private final String shortCode;
	private final String bcp47Tag;
	private final String displayName;

	AssistantLanguage(String shortCode, String bcp47Tag, String displayName) {
		this.shortCode = shortCode;
		this.bcp47Tag = bcp47Tag;
		this.displayName = displayName;
	}

	public String getShortCode() { return shortCode; }
	public String getBcp47Tag() { return bcp47Tag; }
	public String getDisplayName() { return displayName; }

	public static AssistantLanguage fromCode(String code) {
		if (code == null || code.isBlank()) {
			return ENGLISH;
		}
		String normalized = code.trim().toLowerCase();
		return Arrays.stream(values())
				.filter(l -> l.shortCode.equals(normalized) || l.bcp47Tag.toLowerCase().equals(normalized))
				.findFirst()
				.orElse(ENGLISH);
	}
}
