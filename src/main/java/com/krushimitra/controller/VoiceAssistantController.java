package com.krushimitra.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.krushimitra.constants.AssistantLanguage;
import com.krushimitra.dto.ApiResponse;
import com.krushimitra.dto.VoiceAssistantActionConfirmRequest;
import com.krushimitra.dto.VoiceAssistantQueryRequest;
import com.krushimitra.dto.VoiceAssistantResponseDto;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.VoiceAssistantService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/farmer/assistant")
@PreAuthorize("hasRole('FARMER')")
public class VoiceAssistantController {

	private final VoiceAssistantService voiceAssistantService;

	public VoiceAssistantController(VoiceAssistantService voiceAssistantService) {
		this.voiceAssistantService = voiceAssistantService;
	}

	@GetMapping
	public String assistantPage(@AuthenticationPrincipal CustomUserPrincipal principal, Model model) {
		AssistantLanguage defaultLang = AssistantLanguage.fromCode(principal.getPreferredLanguage());
		model.addAttribute("languages", AssistantLanguage.values());
		model.addAttribute("defaultLanguageTag", defaultLang.getBcp47Tag());
		model.addAttribute("externalLlmEnabled", voiceAssistantService.isExternalLlmEnabled());
		return "farmer/assistant";
	}

	@PostMapping("/query")
	@ResponseBody
	public ResponseEntity<ApiResponse<VoiceAssistantResponseDto>> queryFromWebSession(
			@Valid @RequestBody VoiceAssistantQueryRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				voiceAssistantService.handleQuery(principal.getUserId(), request)));
	}

	@PostMapping("/confirm")
	@ResponseBody
	public ResponseEntity<ApiResponse<VoiceAssistantResponseDto>> confirmActionFromWebSession(
			@Valid @RequestBody VoiceAssistantActionConfirmRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				voiceAssistantService.executeConfirmedAction(principal.getUserId(), request)));
	}
}
