package com.krushimitra.dto;

public record CommodityDto(
		Long id,
		String nameEn,
		String nameKn,
		String category,
		String unit,
		boolean active
) {
}
