package com.krushimitra.security;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.krushimitra.constants.RoleName;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Redirects authenticated users to their role-specific dashboard.
 */
@Component
public class RoleBasedAuthSuccessHandler implements AuthenticationSuccessHandler {

	@Override
	public void onAuthenticationSuccess(
			HttpServletRequest request,
			HttpServletResponse response,
			Authentication authentication) throws IOException, ServletException {
		String targetUrl = resolveDashboardUrl(authentication);
		response.sendRedirect(request.getContextPath() + targetUrl);
	}

	public static String resolveDashboardUrl(Authentication authentication) {
		if (authentication == null) {
			return "/auth/login";
		}
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> a.getAuthority().equals(RoleName.ROLE_ADMIN.name()));
		if (isAdmin) {
			return "/admin/dashboard";
		}
		boolean isAdvisor = authentication.getAuthorities().stream()
				.anyMatch(a -> a.getAuthority().equals(RoleName.ROLE_ADVISOR.name()));
		if (isAdvisor) {
			return "/advisor/dashboard";
		}
		boolean isFarmer = authentication.getAuthorities().stream()
				.anyMatch(a -> a.getAuthority().equals(RoleName.ROLE_FARMER.name()));
		if (isFarmer) {
			return "/farmer/dashboard";
		}
		return "/";
	}
}
