package com.krushimitra.dto;

import java.time.Instant;

public record AdvisorApprovalDto(
		Long profileId,
		Long userId,
		String fullName,
		String email,
		String qualification,
		String specialization,
		int experienceYears,
		String district,
		String state,
		boolean emailVerified,
		String approvalStatus,
		Instant createdAt
) {
}
