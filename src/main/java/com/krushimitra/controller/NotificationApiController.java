package com.krushimitra.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.krushimitra.dto.ApiResponse;
import com.krushimitra.dto.MarketPriceAlertDto;
import com.krushimitra.dto.MarketPriceAlertRequest;
import com.krushimitra.dto.NotificationItemDto;
import com.krushimitra.dto.NotificationPreferenceDto;
import com.krushimitra.dto.NotificationPreferenceRequest;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.NotificationCenterService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/farmer/notifications")
@PreAuthorize("hasRole('FARMER')")
public class NotificationApiController {

	private final NotificationCenterService notificationCenterService;

	public NotificationApiController(NotificationCenterService notificationCenterService) {
		this.notificationCenterService = notificationCenterService;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<Page<NotificationItemDto>>> list(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@RequestParam(name = "category", defaultValue = "") String category,
			@RequestParam(name = "readFilter", defaultValue = "") String readFilter,
			@RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
			@RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
			@RequestParam(name = "page", defaultValue = "0") int page,
			@RequestParam(name = "size", defaultValue = "15") int size) {
		return ResponseEntity.ok(ApiResponse.ok(notificationCenterService.getNotifications(
				principal.getUserId(), category, readFilter, fromDate, toDate, page, size)));
	}

	@GetMapping("/unread-count")
	public ResponseEntity<ApiResponse<Long>> unreadCount(@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(notificationCenterService.getUnreadCount(principal.getUserId())));
	}

	@PostMapping("/{notificationId}/read")
	public ResponseEntity<ApiResponse<Void>> markRead(
			@PathVariable("notificationId") Long notificationId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		notificationCenterService.markAsRead(principal.getUserId(), notificationId);
		return ResponseEntity.ok(ApiResponse.ok("Notification marked read.", null));
	}

	@PostMapping("/read-all")
	public ResponseEntity<ApiResponse<Integer>> markAllRead(@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"All notifications marked read.",
				notificationCenterService.markAllAsRead(principal.getUserId())));
	}

	@DeleteMapping("/{notificationId}")
	public ResponseEntity<ApiResponse<Void>> deleteNotification(
			@PathVariable("notificationId") Long notificationId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		notificationCenterService.deleteNotification(principal.getUserId(), notificationId);
		return ResponseEntity.ok(ApiResponse.ok("Notification deleted.", null));
	}

	@GetMapping("/preferences")
	public ResponseEntity<ApiResponse<NotificationPreferenceDto>> getPreferences(
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(notificationCenterService.getPreferences(principal.getUserId())));
	}

	@PutMapping("/preferences")
	public ResponseEntity<ApiResponse<NotificationPreferenceDto>> updatePreferences(
			@Valid @RequestBody NotificationPreferenceRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Preferences updated.",
				notificationCenterService.updatePreferences(principal.getUserId(), request)));
	}

	@GetMapping("/price-alerts")
	public ResponseEntity<ApiResponse<List<MarketPriceAlertDto>>> getPriceAlerts(
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(notificationCenterService.getPriceAlerts(principal.getUserId())));
	}

	@PostMapping("/price-alerts")
	public ResponseEntity<ApiResponse<MarketPriceAlertDto>> createPriceAlert(
			@Valid @RequestBody MarketPriceAlertRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Price alert created.",
				notificationCenterService.createPriceAlert(principal.getUserId(), request)));
	}

	@PostMapping("/price-alerts/{alertId}/toggle")
	public ResponseEntity<ApiResponse<MarketPriceAlertDto>> togglePriceAlert(
			@PathVariable("alertId") Long alertId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Alert status toggled.",
				notificationCenterService.togglePriceAlert(principal.getUserId(), alertId)));
	}

	@DeleteMapping("/price-alerts/{alertId}")
	public ResponseEntity<ApiResponse<Void>> deletePriceAlert(
			@PathVariable("alertId") Long alertId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		notificationCenterService.deletePriceAlert(principal.getUserId(), alertId);
		return ResponseEntity.ok(ApiResponse.ok("Price alert deleted.", null));
	}
}
