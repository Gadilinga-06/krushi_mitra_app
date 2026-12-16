package com.krushimitra.dto;

import java.time.Instant;
import java.time.LocalDate;

public record SchemeApplicationDto(
		Long id,
		Long schemeId,
		String schemeTitleEn,
		String schemeTitleKn,
		String officialUrl,
		String status,
		String referenceNumber,
		LocalDate submissionDate,
		LocalDate followUpDate,
		String notes,
		long uploadedDocumentCount,
		Instant updatedAt
) {
}
