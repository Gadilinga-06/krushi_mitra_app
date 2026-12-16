package com.krushimitra.dto;

import java.time.Instant;

public record SchemeDocumentDto(
		Long id,
		Long applicationId,
		Long schemeId,
		String schemeTitleEn,
		String documentType,
		String documentLabel,
		String originalFilename,
		String contentType,
		long fileSizeBytes,
		boolean encrypted,
		Instant createdAt
) {
}
