package com.krushimitra.dto;

import java.time.Instant;

public record AdvisorArticleDto(
		Long id,
		String title,
		String category,
		String languageCode,
		String summary,
		String content,
		boolean published,
		Instant publishedAt
) {
}
