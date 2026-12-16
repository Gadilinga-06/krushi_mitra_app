package com.krushimitra.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.krushimitra.dto.ApiResponse;
import com.krushimitra.dto.MarketPriceDetailDto;
import com.krushimitra.dto.MarketPriceFilterOptionsDto;
import com.krushimitra.service.MarketPriceIntegrationService;

@RestController
public class MarketPriceApiController {

	private final MarketPriceIntegrationService marketPriceIntegrationService;

	public MarketPriceApiController(MarketPriceIntegrationService marketPriceIntegrationService) {
		this.marketPriceIntegrationService = marketPriceIntegrationService;
	}

	@GetMapping("/api/farmer/market-prices")
	@PreAuthorize("hasRole('FARMER')")
	public ResponseEntity<ApiResponse<Page<MarketPriceDetailDto>>> search(
			@RequestParam(defaultValue = "") String state,
			@RequestParam(defaultValue = "") String district,
			@RequestParam(required = false) Long marketId,
			@RequestParam(defaultValue = "") String commodity,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate priceDate,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "15") int size) {
		return ResponseEntity.ok(ApiResponse.ok(marketPriceIntegrationService.searchMarketPrices(
				state, district, marketId, commodity, priceDate, page, size)));
	}

	@GetMapping("/api/farmer/market-prices/compare")
	@PreAuthorize("hasRole('FARMER')")
	public ResponseEntity<ApiResponse<List<MarketPriceDetailDto>>> compare(
			@RequestParam String commodity,
			@RequestParam(defaultValue = "") String state) {
		return ResponseEntity.ok(ApiResponse.ok(
				marketPriceIntegrationService.compareMarketsForCommodity(commodity, state)));
	}

	@GetMapping("/api/farmer/market-prices/history")
	@PreAuthorize("hasRole('FARMER')")
	public ResponseEntity<ApiResponse<List<MarketPriceDetailDto>>> history(
			@RequestParam(defaultValue = "") String commodity,
			@RequestParam(defaultValue = "") String state,
			@RequestParam(defaultValue = "30") int days) {
		return ResponseEntity.ok(ApiResponse.ok(
				marketPriceIntegrationService.getPriceHistory(commodity, state, days)));
	}

	@GetMapping("/api/farmer/market-prices/filters")
	@PreAuthorize("hasRole('FARMER')")
	public ResponseEntity<ApiResponse<MarketPriceFilterOptionsDto>> filters(
			@RequestParam(defaultValue = "") String state,
			@RequestParam(defaultValue = "") String district) {
		return ResponseEntity.ok(ApiResponse.ok(
				marketPriceIntegrationService.getFilterOptions(state, district)));
	}

	@PostMapping("/api/admin/market-prices/sync")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<ApiResponse<Integer>> sync(
			@RequestParam(required = false) String state,
			@RequestParam(required = false) String commodity) {
		return ResponseEntity.ok(ApiResponse.ok(
				"APMC sync completed.",
				marketPriceIntegrationService.syncMarketPrices(state, commodity)));
	}
}
