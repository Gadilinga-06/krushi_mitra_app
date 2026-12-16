package com.krushimitra.dto;

public record AdminSchemeDto(
		Long id,
		String titleEn,
		String titleKn,
		String level,
		String stateName,
		String category,
		String officialUrl,
		boolean active
) {
}
