package com.krushimitra.exception;

/**
 * Thrown when an authenticated user attempts an unauthorized action or ownership violation.
 */
public class UnauthorizedAccessException extends RuntimeException {

	public UnauthorizedAccessException(String message) {
		super(message);
	}
}
