package com.krushimitra.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;

import com.krushimitra.dto.MarketPriceDetailDto;
import com.krushimitra.dto.MarketPriceFilterOptionsDto;

public interface MarketPriceIntegrationService {

	boolean isProviderEnabled();

	int syncMarketPrices(String state, String commodity);

	default int syncIfEmpty() {
		return 0;
	}

	Page<MarketPriceDetailDto> searchMarketPrices(
			String state,
			String district,
			Long marketId,
			String commodity,
			LocalDate priceDate,
			int page,
			int size
	);

	List<MarketPriceDetailDto> compareMarketsForCommodity(String commodity, String state);

	List<MarketPriceDetailDto> getPriceHistory(String commodity, String state, int days);

	MarketPriceFilterOptionsDto getFilterOptions(String state, String district);
}
