package com.krushimitra.dto;

import com.krushimitra.constants.ApprovalStatus;

/**
 * Complete agricultural advisor profile view.
 */
public record AdvisorProfileDto(
		Long userId,
		String fullName,
		String email,
		String mobileNumber,
		String preferredLanguage,
		String qualification,
		String specialization,
		int experienceYears,
		String registrationNumber,
		String district,
		String state,
		String languagesSpoken,
		String bio,
		ApprovalStatus approvalStatus,
		boolean availableForConsultation,
		String availabilityNote
) {
}
