package com.krushimitra.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.krushimitra.dto.ApiResponse;
import com.krushimitra.utils.DateTimeUtils;

/**
 * Entry-point controller for the Krushi Mitra landing page and health check API.
 */
@Controller
public class HomeController {

	@GetMapping("/")
	public String home(Model model) {
		model.addAttribute("appName", "Krushi Mitra");
		model.addAttribute("taglineKn", "ರೈತರ ಡಿಜಿಟಲ್ ಮಿತ್ರ — ಹವಾಮಾನ, ಮಾರುಕಟ್ಟೆ ದರ, ಬೆಳೆ ಸಲಹೆ ಒಂದೇ ಕಡೆ");
		model.addAttribute("serverTimeIst", DateTimeUtils.formatIst(java.time.Instant.now()));
		return "index";
	}

	@GetMapping("/favicon.ico")
	@ResponseBody
	public ResponseEntity<Void> favicon() {
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/api/health")
	@ResponseBody
	public ResponseEntity<ApiResponse<Map<String, String>>> health() {
		return ResponseEntity.ok(ApiResponse.ok(
				"Krushi Mitra platform is running",
				Map.of(
						"status", "UP",
						"service", "krushi-mitra",
						"timeIst", DateTimeUtils.formatIst(java.time.Instant.now())
				)
		));
	}
}
