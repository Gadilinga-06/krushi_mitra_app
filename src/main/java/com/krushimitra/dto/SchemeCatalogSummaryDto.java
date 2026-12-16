package com.krushimitra.dto;

import java.time.LocalDate;

public record SchemeCatalogSummaryDto(
		Long id,
		String schemeCode,
		String titleEn,
		String titleKn,
		String level,
		String stateName,
		String applicableDistricts,
		String category,
		String department,
		String summary,
		String summaryKn,
		String benefitsEn,
		String officialUrl,
		String officialSourceName,
		LocalDate announcementDate,
		LocalDate deadlineDate,
		LocalDate lastVerifiedDate,
		String schemeStatus,
		boolean eligibilityVerified,
		boolean active,
		SchemeEligibilityEvaluationDto evaluation,
		String trackedApplicationStatus
) {
}
