package com.krushimitra.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.krushimitra.constants.AssistantLanguage;
import com.krushimitra.constants.VoiceIntent;

class VoiceIntentClassifierTest {

	private final VoiceIntentClassifier classifier = new VoiceIntentClassifier();

	@Test
	void resolvesSupportedIndianLanguagesAndFallsBackCleanly() {
		assertEquals(AssistantLanguage.KANNADA, AssistantLanguage.fromCode("kn"));
		assertEquals(AssistantLanguage.KANNADA, AssistantLanguage.fromCode("kn-IN"));
		assertEquals(AssistantLanguage.HINDI, AssistantLanguage.fromCode("hi-IN"));
		assertEquals(AssistantLanguage.TELUGU, AssistantLanguage.fromCode("te-IN"));
		assertEquals(AssistantLanguage.TAMIL, AssistantLanguage.fromCode("ta-IN"));
		assertEquals(AssistantLanguage.MARATHI, AssistantLanguage.fromCode("mr-IN"));
		assertEquals(AssistantLanguage.ENGLISH, AssistantLanguage.fromCode("unknown"));
	}

	@Test
	void classifiesEnglishAndRegionalIntentsAccurately() {
		assertEquals(VoiceIntent.WEATHER_QUERY, classifier.classify("What is today's weather in my farm?"));
		assertEquals(VoiceIntent.WEATHER_QUERY, classifier.classify("ಇಂದಿನ ಹವಾಮಾನ ಹೇಗಿದೆ"));
		assertEquals(VoiceIntent.WEATHER_QUERY, classifier.classify("आज मौसम कैसा है"));

		assertEquals(VoiceIntent.MARKET_PRICE_QUERY, classifier.classify("What is the chilli price in Ballari market?"));
		assertEquals(VoiceIntent.MARKET_PRICE_QUERY, classifier.classify("ಮಾರುಕಟ್ಟೆ ಬೆಲೆ ಎಷ್ಟು"));

		assertEquals(VoiceIntent.FARM_LIST, classifier.classify("Show my farms"));
		assertEquals(VoiceIntent.CROP_STATUS, classifier.classify("When is my crop expected to be harvested?"));
		assertEquals(VoiceIntent.CROP_REMINDER, classifier.classify("Which activities are pending?"));
		assertEquals(VoiceIntent.DISEASE_HISTORY, classifier.classify("Explain this disease report"));
		assertEquals(VoiceIntent.SCHEME_SEARCH, classifier.classify("Show government schemes available for me"));
		assertEquals(VoiceIntent.EXPENSE_SUMMARY, classifier.classify("What is my current crop expense?"));
		assertEquals(VoiceIntent.GENERAL_AGRICULTURE_QUESTION, classifier.classify("How to improve soil health naturally?"));
	}

	@Test
	void detectsMutatingIntentsForExplicitConfirmation() {
		assertEquals(VoiceIntent.MARK_ACTIVITY_COMPLETE, classifier.classify("Mark irrigation activity as completed"));
		assertEquals(VoiceIntent.SUBMIT_ADVISOR_QUERY, classifier.classify("Send question to advisor about paddy blast"));
	}
}
