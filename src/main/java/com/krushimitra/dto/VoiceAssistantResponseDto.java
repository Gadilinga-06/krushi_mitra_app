package com.krushimitra.dto;

import java.time.Instant;
import java.util.List;

import com.krushimitra.constants.VoiceIntent;

public record VoiceAssistantResponseDto(
		VoiceIntent intent,
		String languageCode,
		String queryText,
		String replyText,
		List<String> verifiedFacts,
		String knowledgeType,
		String sourceLabel,
		String actionUrl,
		boolean requiresConfirmation,
		String pendingActionType,
		Long pendingTargetId,
		String pendingActionPayload,
		String pendingActionSummary,
		boolean actionExecuted,
		boolean advisorRecommended,
		Instant generatedAt
) {
}
