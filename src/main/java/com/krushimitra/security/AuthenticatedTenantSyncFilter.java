package com.krushimitra.security;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.krushimitra.multitenancy.TenantContext;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Ensures authenticated requests always bind TenantContext to the authenticated principal's
 * tenantId, preventing header or query parameter tenant spoofing.
 */
@Component
public class AuthenticatedTenantSyncFilter extends OncePerRequestFilter {

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		Long previousTenantId = TenantContext.getTenantId();
		try {
			Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
			if (authentication != null && authentication.getPrincipal() instanceof CustomUserPrincipal principal) {
				TenantContext.setTenantId(principal.getTenantId());
			}
			filterChain.doFilter(request, response);
		} finally {
			if (previousTenantId != null) {
				TenantContext.setTenantId(previousTenantId);
			} else {
				TenantContext.clear();
			}
		}
	}
}
