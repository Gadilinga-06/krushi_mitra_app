package com.krushimitra.dto;

public record AuthTokenResponse(
		String accessToken,
		String tokenType,
		long expiresInMs,
		UserSummaryDto user
) {
}
