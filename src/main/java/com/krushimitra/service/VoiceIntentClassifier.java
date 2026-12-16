package com.krushimitra.service;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.krushimitra.constants.VoiceIntent;

/**
 * Deterministic multilingual intent classifier for farmer voice and text queries
 * supporting English, Kannada, Hindi, Telugu, Tamil, and Marathi terms.
 */
@Component
public class VoiceIntentClassifier {

	private static final List<String> MARK_COMPLETE_VERBS = List.of(
			"mark", "complete", "completed", "finish", "done", "ಪೂರ್ಣ", "ಮುಗಿದಿದೆ", "पूरा", "पूर्ण"
	);

	private static final List<String> ADVISOR_SUBMIT_PHRASES = List.of(
			"send question to advisor", "ask my advisor", "ask advisor to", "submit query",
			"ಸಲಹೆಗಾರರಿಗೆ ಕಳುಹಿಸಿ", "सलाहकार को भेजें"
	);

	public VoiceIntent classify(String queryText) {
		if (!StringUtils.hasText(queryText)) {
			return VoiceIntent.GENERAL_AGRICULTURE_QUESTION;
		}
		String q = queryText.trim().toLowerCase(Locale.ROOT);

		// Explicit data-modifying intents checked first so confirmation is always triggered
		if (containsAny(q, ADVISOR_SUBMIT_PHRASES)) {
			return VoiceIntent.SUBMIT_ADVISOR_QUERY;
		}
		if (containsAny(q, MARK_COMPLETE_VERBS)
				&& containsAny(q, List.of("activity", "task", "reminder", "irrigation", "spray", "ಚಟುವಟಿಕೆ", "काम"))) {
			return VoiceIntent.MARK_ACTIVITY_COMPLETE;
		}

		// Read-only domain intents backed by authenticated Krushi Mitra services
		if (containsAny(q, List.of(
				"weather", "rain", "temperature", "forecast", "humidity", "wind", "storm",
				"ಹವಾಮಾನ", "ಮಳೆ", "ತಾಪಮಾನ", "मौसम", "बारिश", "వాతావరణం", "வானிலை", "हवामान"))) {
			return VoiceIntent.WEATHER_QUERY;
		}
		if (containsAny(q, List.of(
				"price", "mandi", "apmc", "market", "rate", "quintal",
				"ಬೆಲೆ", "ದರ", "ಮಾರುಕಟ್ಟೆ", "भाव", "मंडी", "ధర", "మార్కెట్", "விலை", "बाजारभाव"))) {
			return VoiceIntent.MARKET_PRICE_QUERY;
		}
		if (containsAny(q, List.of(
				"disease", "blight", "blast", "spot", "pest", "leaf", "symptom", "infection",
				"ರೋಗ", "ಕೀಟ", "ಎಲೆ", "रोग", "कीट", "తెగులు", "நோய்", "कीड"))) {
			return VoiceIntent.DISEASE_HISTORY;
		}
		if (containsAny(q, List.of(
				"scheme", "subsidy", "pm-kisan", "pmkisan", "pmfby", "krishi bhagya", "fruits", "loan", "insurance", "yojana",
				"ಯೋಜನೆ", "ಸಹಾಯಧನ", "ವಿಮೆ", "योजना", "सब्सिडी", "పథకం", "திட்டம்"))) {
			return VoiceIntent.SCHEME_SEARCH;
		}
		if (containsAny(q, List.of(
				"expense", "income", "profit", "loss", "spent", "budget", "cost", "money",
				"ಖರ್ಚು", "ಆದಾಯ", "ಲಾಭ", "ನಷ್ಟ", "खर्च", "आय", "ఖర్చు", "செலவு"))) {
			return VoiceIntent.EXPENSE_SUMMARY;
		}
		if (containsAny(q, List.of(
				"pending", "activity", "activities", "reminder", "schedule", "due", "todo",
				"ಬಾಕಿ", "ಚಟುವಟಿಕೆ", "ಜ್ಞಾಪನೆ", "गतिविधि", "बकाया"))) {
			return VoiceIntent.CROP_REMINDER;
		}
		if (containsAny(q, List.of(
				"harvest", "sowing", "sown", "crop cycle", "my crop", "my crops", "growing",
				"ಬೆಳೆ", "ಕೊಯ್ಲು", "ಬಿತ್ತನೆ", "फसल", "कटाई", "పంట", "பயிர்", "पीक"))) {
			return VoiceIntent.CROP_STATUS;
		}
		if (containsAny(q, List.of(
				"my farm", "my farms", "show farms", "land", "acres", "fields",
				"ಜಮೀನು", "ಹೊಲ", "ಎಕರೆ", "खेत", "जमीन", "పొలం", "நிலம்", "शेत"))) {
			return VoiceIntent.FARM_LIST;
		}

		return VoiceIntent.GENERAL_AGRICULTURE_QUESTION;
	}

	private boolean containsAny(String text, List<String> keywords) {
		for (String kw : keywords) {
			if (text.contains(kw)) {
				return true;
			}
		}
		return false;
	}
}
