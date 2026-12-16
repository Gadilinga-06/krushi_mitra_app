package com.krushimitra.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Cryptographic token generation and SHA-256 hashing utilities.
 */
public final class TokenHashUtils {

	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	private TokenHashUtils() {
	}

	public static String generateSecureToken() {
		byte[] bytes = new byte[32];
		SECURE_RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	public static String generateNumericOtp(int digits) {
		int bound = (int) Math.pow(10, digits);
		int min = (int) Math.pow(10, digits - 1);
		int value = min + SECURE_RANDOM.nextInt(bound - min);
		return Integer.toString(value);
	}

	public static String sha256Hex(String rawToken) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hashed);
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
		}
	}
}
