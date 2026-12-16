package com.krushimitra.dto;

public record AdminCropDto(
		Long id,
		String nameEn,
		String nameKn,
		String category,
		String season,
		int durationDays,
		boolean active
) {
}
