package com.krushimitra.dto;

import java.time.Instant;

/**
 * Standard REST API response wrapper.
 */
public record ApiResponse<T>(
		boolean success,
		String message,
		T data,
		Instant timestamp
) {

	public static <T> ApiResponse<T> ok(String message, T data) {
		return new ApiResponse<>(true, message, data, Instant.now());
	}

	public static <T> ApiResponse<T> ok(T data) {
		return new ApiResponse<>(true, "Success", data, Instant.now());
	}
}
