package com.krushimitra.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.krushimitra.constants.NotificationCategory;
import com.krushimitra.dto.MarketPriceAlertRequest;
import com.krushimitra.dto.NotificationPreferenceDto;
import com.krushimitra.dto.NotificationPreferenceRequest;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.MarketPriceIntegrationService;
import com.krushimitra.service.NotificationCenterService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/farmer/notifications")
@PreAuthorize("hasRole('FARMER')")
public class NotificationCenterController {

	private final NotificationCenterService notificationCenterService;
	private final MarketPriceIntegrationService marketPriceService;

	public NotificationCenterController(
			NotificationCenterService notificationCenterService,
			MarketPriceIntegrationService marketPriceService) {
		this.notificationCenterService = notificationCenterService;
		this.marketPriceService = marketPriceService;
	}

	@GetMapping
	public String notificationCenter(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@RequestParam(name = "category", defaultValue = "") String category,
			@RequestParam(name = "readFilter", defaultValue = "") String readFilter,
			@RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
			@RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
			@RequestParam(name = "page", defaultValue = "0") int page,
			Model model) {
		Long farmerId = principal.getUserId();
		model.addAttribute("notificationsPage", notificationCenterService.getNotifications(
				farmerId, category, readFilter, fromDate, toDate, page, 12));
		model.addAttribute("unreadCount", notificationCenterService.getUnreadCount(farmerId));
		model.addAttribute("categories", NotificationCategory.values());
		model.addAttribute("categoryFilter", category);
		model.addAttribute("readFilter", readFilter);
		model.addAttribute("fromDate", fromDate);
		model.addAttribute("toDate", toDate);
		return "farmer/notifications";
	}

	@PostMapping("/{notificationId}/mark-read")
	public String markRead(
			@PathVariable("notificationId") Long notificationId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		notificationCenterService.markAsRead(principal.getUserId(), notificationId);
		return "redirect:/farmer/notifications";
	}

	@PostMapping("/read-all")
	public String markAllRead(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		int count = notificationCenterService.markAllAsRead(principal.getUserId());
		redirectAttributes.addFlashAttribute("successMessage", count + " notification(s) marked as read.");
		return "redirect:/farmer/notifications";
	}

	@PostMapping("/{notificationId}/delete")
	public String deleteNotification(
			@PathVariable("notificationId") Long notificationId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		notificationCenterService.deleteNotification(principal.getUserId(), notificationId);
		redirectAttributes.addFlashAttribute("successMessage", "Notification deleted.");
		return "redirect:/farmer/notifications";
	}

	@GetMapping("/preferences")
	public String preferencesAndAlertsPage(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			Model model) {
		Long farmerId = principal.getUserId();
		NotificationPreferenceDto prefs = notificationCenterService.getPreferences(farmerId);
		model.addAttribute("priceAlerts", notificationCenterService.getPriceAlerts(farmerId));
		model.addAttribute("filterOptions", marketPriceService.getFilterOptions(null, null));

		if (!model.containsAttribute("preferenceRequest")) {
			NotificationPreferenceRequest req = new NotificationPreferenceRequest();
			req.setWeatherAlertsEnabled(prefs.weatherAlertsEnabled());
			req.setMarketAlertsEnabled(prefs.marketAlertsEnabled());
			req.setCropRemindersEnabled(prefs.cropRemindersEnabled());
			req.setSchemeAlertsEnabled(prefs.schemeAlertsEnabled());
			req.setAdvisorAlertsEnabled(prefs.advisorAlertsEnabled());
			req.setFinancialAlertsEnabled(prefs.financialAlertsEnabled());
			req.setEmailEnabled(prefs.emailEnabled());
			req.setSmsEnabled(prefs.smsEnabled());
			req.setPreferredLanguage(prefs.preferredLanguage());
			req.setQuietHoursEnabled(prefs.quietHoursEnabled());
			req.setQuietStartHour(prefs.quietStartHour());
			req.setQuietEndHour(prefs.quietEndHour());
			req.setFrequencyMode(prefs.frequencyMode());
			model.addAttribute("preferenceRequest", req);
		}
		if (!model.containsAttribute("priceAlertRequest")) {
			model.addAttribute("priceAlertRequest", new MarketPriceAlertRequest());
		}
		return "farmer/notification-preferences";
	}

	@PostMapping("/preferences")
	public String savePreferences(
			@Valid @ModelAttribute("preferenceRequest") NotificationPreferenceRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/notifications/preferences";
		}
		notificationCenterService.updatePreferences(principal.getUserId(), request);
		redirectAttributes.addFlashAttribute("successMessage", "Notification preferences updated.");
		return "redirect:/farmer/notifications/preferences";
	}

	@PostMapping("/price-alerts")
	public String createPriceAlert(
			@Valid @ModelAttribute("priceAlertRequest") MarketPriceAlertRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/notifications/preferences#price-alerts";
		}
		try {
			notificationCenterService.createPriceAlert(principal.getUserId(), request);
			redirectAttributes.addFlashAttribute("successMessage", "Market price alert rule saved.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/farmer/notifications/preferences#price-alerts";
	}

	@PostMapping("/price-alerts/{alertId}/toggle")
	public String togglePriceAlert(
			@PathVariable("alertId") Long alertId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		notificationCenterService.togglePriceAlert(principal.getUserId(), alertId);
		redirectAttributes.addFlashAttribute("successMessage", "Alert status updated.");
		return "redirect:/farmer/notifications/preferences#price-alerts";
	}

	@PostMapping("/price-alerts/{alertId}/delete")
	public String deletePriceAlert(
			@PathVariable("alertId") Long alertId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		notificationCenterService.deletePriceAlert(principal.getUserId(), alertId);
		redirectAttributes.addFlashAttribute("successMessage", "Market price alert deleted.");
		return "redirect:/farmer/notifications/preferences#price-alerts";
	}
}
