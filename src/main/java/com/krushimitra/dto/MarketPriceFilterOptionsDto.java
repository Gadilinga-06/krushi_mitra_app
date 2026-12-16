package com.krushimitra.dto;

import java.util.List;

public record MarketPriceFilterOptionsDto(
		List<String> states,
		List<String> districts,
		List<MarketOption> markets,
		List<String> commodities
) {
	public record MarketOption(Long id, String marketName, String district, String state) {
	}
}
