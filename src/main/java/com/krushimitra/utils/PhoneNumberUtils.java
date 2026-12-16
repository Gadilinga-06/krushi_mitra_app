package com.krushimitra.utils;

import com.krushimitra.exception.BusinessValidationException;

/**
 * Utility methods for normalizing and validating Indian mobile numbers.
 */
public final class PhoneNumberUtils {

	private PhoneNumberUtils() {
	}

	/**
	 * Normalizes a 10-digit or +91-prefixed Indian mobile number to +91XXXXXXXXXX.
	 */
	public static String normalizeIndianMobile(String rawMobile) {
		if (rawMobile == null) {
			throw new BusinessValidationException("Mobile number is required.");
		}
		String digits = rawMobile.replaceAll("[\\s\\-()]", "");
		if (digits.startsWith("+91")) {
			digits = digits.substring(3);
		} else if (digits.startsWith("91") && digits.length() == 12) {
			digits = digits.substring(2);
		} else if (digits.startsWith("0") && digits.length() == 11) {
			digits = digits.substring(1);
		}
		if (!digits.matches("^[6-9]\\d{9}$")) {
			throw new BusinessValidationException("Please enter a valid 10-digit Indian mobile number.");
		}
		return "+91" + digits;
	}

	/**
	 * Normalizes a candidate Indian mobile input to +91XXXXXXXXXX when valid, or returns the
	 * trimmed raw input unchanged if invalid (safe for non-enumerating authentication lookups).
	 */
	public static String normalizeMobileOrRaw(String rawIdentifier) {
		if (rawIdentifier == null) {
			return "";
		}
		String trimmed = rawIdentifier.trim();
		try {
			return normalizeIndianMobile(trimmed);
		} catch (BusinessValidationException ex) {
			return trimmed;
		}
	}
}
