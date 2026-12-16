package com.krushimitra.integration;

import java.util.List;

import com.krushimitra.dto.ExternalMarketPriceDto;

public interface MarketPriceProviderAdapter {

	String getProviderCode();

	boolean isEnabled();

	List<ExternalMarketPriceDto> fetchPrices(String state, String commodity, int offset, int limit);
}
