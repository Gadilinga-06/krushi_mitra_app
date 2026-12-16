package com.krushimitra.exception;

/**
 * Thrown when a requested domain record does not exist or is outside the caller's scope.
 */
public class ResourceNotFoundException extends RuntimeException {

	public ResourceNotFoundException(String message) {
		super(message);
	}
}
