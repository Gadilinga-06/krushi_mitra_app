package com.krushimitra.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ExternalApiException;
import com.krushimitra.service.MarketPriceIntegrationService;

@Controller
public class MarketPriceController {

	private final MarketPriceIntegrationService marketPriceIntegrationService;

	public MarketPriceController(MarketPriceIntegrationService marketPriceIntegrationService) {
		this.marketPriceIntegrationService = marketPriceIntegrationService;
	}

	@GetMapping("/farmer/market-prices")
	@PreAuthorize("hasRole('FARMER')")
	public String marketPricesPage(
			@RequestParam(defaultValue = "") String state,
			@RequestParam(defaultValue = "") String district,
			@RequestParam(required = false) Long marketId,
			@RequestParam(defaultValue = "") String commodity,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate priceDate,
			@RequestParam(defaultValue = "") String compareCommodity,
			@RequestParam(defaultValue = "0") int page,
			Model model) {
		try {
			marketPriceIntegrationService.syncIfEmpty();
		} catch (Exception ignored) {
			// Preserve page rendering when external APMC endpoint is unreachable
		}
		var pricesPage = marketPriceIntegrationService.searchMarketPrices(
				state, district, marketId, commodity, priceDate, page, 15);
		var options = marketPriceIntegrationService.getFilterOptions(state, district);

		String effectiveCompare = !compareCommodity.isBlank() ? compareCommodity : commodity;
		var comparisons = marketPriceIntegrationService.compareMarketsForCommodity(effectiveCompare, state);

		model.addAttribute("pricesPage", pricesPage);
		model.addAttribute("options", options);
		model.addAttribute("comparisons", comparisons);
		model.addAttribute("providerEnabled", marketPriceIntegrationService.isProviderEnabled());
		model.addAttribute("selectedState", state);
		model.addAttribute("selectedDistrict", district);
		model.addAttribute("selectedMarketId", marketId);
		model.addAttribute("commodity", commodity);
		model.addAttribute("priceDate", priceDate);
		model.addAttribute("compareCommodity", effectiveCompare);
		return "farmer/market-prices";
	}

	@PostMapping("/admin/market-prices/sync")
	@PreAuthorize("hasRole('ADMIN')")
	public String triggerAdminSync(
			@RequestParam(required = false) String state,
			RedirectAttributes redirectAttributes) {
		try {
			int synced = marketPriceIntegrationService.syncMarketPrices(state, null);
			redirectAttributes.addFlashAttribute("successMessage",
					synced > 0
							? "Synced " + synced + " APMC market price records."
							: "Market price sync completed (0 new records saved or provider disabled).");
		} catch (ExternalApiException | BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/admin/dashboard#agri-section";
	}
}
