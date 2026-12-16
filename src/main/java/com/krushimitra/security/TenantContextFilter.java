package com.krushimitra.security;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import com.krushimitra.constants.AppConstants;
import com.krushimitra.entity.Tenant;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.exception.TenantIsolationException;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantResolverService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Resolves the initial tenant context for incoming requests and guarantees cleanup in finally.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TenantContextFilter extends OncePerRequestFilter {

	private static final Logger log = LoggerFactory.getLogger(TenantContextFilter.class);

	private final TenantResolverService tenantResolverService;

	public TenantContextFilter(TenantResolverService tenantResolverService) {
		this.tenantResolverService = tenantResolverService;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		String uri = request.getRequestURI();
		return uri != null && (uri.startsWith("/css/") || uri.startsWith("/js/")
				|| uri.startsWith("/images/") || uri.startsWith("/videos/")
				|| uri.equals("/offline.html") || uri.equals("/favicon.ico"));
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		try {
			String tenantCode = request.getHeader(AppConstants.TENANT_HEADER);
			if (!StringUtils.hasText(tenantCode)) {
				tenantCode = request.getParameter("tenantCode");
			}
			Tenant tenant;
			try {
				tenant = tenantResolverService.resolveActiveTenantByCodeOrDefault(tenantCode);
			} catch (TenantIsolationException | ResourceNotFoundException ex) {
				log.warn("Rejected request on {} due to tenant validation: {}", request.getRequestURI(), ex.getMessage());
				SecurityContextHolder.clearContext();
				TenantContext.clear();
				SecurityFilterErrorWriter.writeError(
						request,
						response,
						HttpServletResponse.SC_FORBIDDEN,
						"Organization tenant is unavailable or inactive."
				);
				return;
			} catch (RuntimeException ex) {
				log.error("Unexpected tenant resolution error on {}", request.getRequestURI(), ex);
				SecurityContextHolder.clearContext();
				TenantContext.clear();
				SecurityFilterErrorWriter.writeError(
						request,
						response,
						HttpServletResponse.SC_FORBIDDEN,
						"Organization tenant verification failed."
				);
				return;
			}
			TenantContext.setTenantId(tenant.getId());
			filterChain.doFilter(request, response);
		} finally {
			TenantContext.clear();
		}
	}
}
