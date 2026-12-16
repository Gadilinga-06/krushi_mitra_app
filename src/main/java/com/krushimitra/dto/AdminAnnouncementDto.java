package com.krushimitra.dto;

import java.time.Instant;

public record AdminAnnouncementDto(
		Long id,
		String titleEn,
		String titleKn,
		String priority,
		boolean active,
		Instant publishedAt
) {
}
