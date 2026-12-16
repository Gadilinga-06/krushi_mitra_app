package com.krushimitra.security;

import java.util.Set;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.util.StringUtils;

import com.krushimitra.constants.RoleName;

/**
 * Shared portal validation policy ensuring users only sign in through the matching
 * UI/API role portal (Farmer via mobile, Advisor or Admin via email).
 * Never trusts browser-submitted role values to grant or elevate permissions.
 */
public final class LoginPortalPolicy {

	public static final String ROLE_PARAM = "loginRole";
	private static final Set<String> ALLOWED_PORTALS = Set.of("FARMER", "ADVISOR", "ADMIN");

	private LoginPortalPolicy() {
	}

	/**
	 * Normalizes a requested portal parameter to upper-case FARMER/ADVISOR/ADMIN,
	 * returns null when omitted, or returns "INVALID" for unrecognized non-blank inputs.
	 */
	public static String normalizePortalOrNull(String rawRole) {
		if (!StringUtils.hasText(rawRole)) {
			return null;
		}
		String upper = rawRole.trim().toUpperCase();
		return ALLOWED_PORTALS.contains(upper) ? upper : "INVALID";
	}

	/**
	 * Maps any requested role query param to safe lowercase UI role tab name ("farmer" fallback).
	 */
	public static String normalizeUiRole(String rawRole) {
		String upper = normalizePortalOrNull(rawRole);
		if (upper == null || "INVALID".equals(upper)) {
			return "farmer";
		}
		return upper.toLowerCase();
	}

	/**
	 * Enforces that an already-authenticated principal holds the matching DB authority
	 * and used the expected identifier type for the selected portal.
	 */
	public static void assertPortalMatches(String normalizedPortal, String rawIdentifier, UserDetails principal) {
		if (normalizedPortal == null) {
			return;
		}
		if ("INVALID".equals(normalizedPortal) || principal == null) {
			throw new BadCredentialsException("Invalid credentials.");
		}
		String identifier = rawIdentifier == null ? "" : rawIdentifier.trim();
		boolean looksLikeEmail = identifier.contains("@");

		boolean matches = switch (normalizedPortal) {
			case "FARMER" -> !looksLikeEmail
					&& hasAuthority(principal, RoleName.ROLE_FARMER)
					&& !hasAuthority(principal, RoleName.ROLE_ADVISOR)
					&& !hasAuthority(principal, RoleName.ROLE_ADMIN);
			case "ADVISOR" -> looksLikeEmail && hasAuthority(principal, RoleName.ROLE_ADVISOR);
			case "ADMIN" -> looksLikeEmail && hasAuthority(principal, RoleName.ROLE_ADMIN);
			default -> false;
		};

		if (!matches) {
			throw new InsufficientAuthenticationException("Invalid credentials.");
		}
	}

	private static boolean hasAuthority(UserDetails principal, RoleName roleName) {
		for (GrantedAuthority authority : principal.getAuthorities()) {
			if (roleName.name().equals(authority.getAuthority())) {
				return true;
			}
		}
		return false;
	}
}
