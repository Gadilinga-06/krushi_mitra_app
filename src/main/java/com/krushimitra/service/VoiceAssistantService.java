package com.krushimitra.service;

import com.krushimitra.dto.VoiceAssistantActionConfirmRequest;
import com.krushimitra.dto.VoiceAssistantQueryRequest;
import com.krushimitra.dto.VoiceAssistantResponseDto;

public interface VoiceAssistantService {

	VoiceAssistantResponseDto handleQuery(Long farmerId, VoiceAssistantQueryRequest request);

	VoiceAssistantResponseDto executeConfirmedAction(Long farmerId, VoiceAssistantActionConfirmRequest request);

	boolean isExternalLlmEnabled();
}
