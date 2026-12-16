package com.krushimitra.dto;

public record AssignedFarmerDto(
		Long farmerId,
		String fullName,
		String mobileNumber,
		String preferredLanguage
) {
}
