package com.krushimitra.exception;

/**
 * Thrown when a business rule or domain invariant is violated.
 */
public class BusinessValidationException extends RuntimeException {

	public BusinessValidationException(String message) {
		super(message);
	}
}
