package com.krushimitra.dto;

import java.time.Instant;

public record AdvisorQueryDto(
		Long id,
		Long farmerId,
		String farmerName,
		String cropName,
		String subject,
		String question,
		String response,
		String status,
		Instant createdAt,
		Instant respondedAt
) {
}
