package com.krushimitra.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.krushimitra.dto.ApiResponse;
import com.krushimitra.dto.VoiceAssistantActionConfirmRequest;
import com.krushimitra.dto.VoiceAssistantQueryRequest;
import com.krushimitra.dto.VoiceAssistantResponseDto;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.VoiceAssistantService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/farmer/assistant")
@PreAuthorize("hasRole('FARMER')")
public class VoiceAssistantApiController {

	private final VoiceAssistantService voiceAssistantService;

	public VoiceAssistantApiController(VoiceAssistantService voiceAssistantService) {
		this.voiceAssistantService = voiceAssistantService;
	}

	@PostMapping("/query")
	public ResponseEntity<ApiResponse<VoiceAssistantResponseDto>> query(
			@Valid @RequestBody VoiceAssistantQueryRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				voiceAssistantService.handleQuery(principal.getUserId(), request)));
	}

	@PostMapping("/confirm")
	public ResponseEntity<ApiResponse<VoiceAssistantResponseDto>> confirmAction(
			@Valid @RequestBody VoiceAssistantActionConfirmRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				voiceAssistantService.executeConfirmedAction(principal.getUserId(), request)));
	}
}
