package com.krushimitra.dto;

import java.util.Set;

public record UserSummaryDto(
		Long id,
		Long tenantId,
		String fullName,
		String email,
		String mobileNumber,
		String preferredLanguage,
		String status,
		boolean emailVerified,
		boolean mobileVerified,
		Set<String> roles
) {
}
