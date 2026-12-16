package com.krushimitra.exception;

/**
 * Thrown when tenant context is missing or a cross-tenant operation is attempted.
 */
public class TenantIsolationException extends RuntimeException {

	public TenantIsolationException(String message) {
		super(message);
	}
}
