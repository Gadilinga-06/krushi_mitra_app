package com.krushimitra.security;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.exception.TenantIsolationException;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantResolverService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Authenticates REST API requests carrying a Bearer JWT token and enforces active tenant context.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

	private final JwtTokenProvider jwtTokenProvider;
	private final CustomUserDetailsService userDetailsService;
	private final TenantResolverService tenantResolverService;

	public JwtAuthenticationFilter(
			JwtTokenProvider jwtTokenProvider,
			CustomUserDetailsService userDetailsService,
			TenantResolverService tenantResolverService) {
		this.jwtTokenProvider = jwtTokenProvider;
		this.userDetailsService = userDetailsService;
		this.tenantResolverService = tenantResolverService;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		String uri = request.getRequestURI();
		return uri == null || !uri.startsWith("/api/");
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		Long previousTenantId = TenantContext.getTenantId();
		try {
			String header = request.getHeader("Authorization");
			if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
				String token = header.substring(7).trim();
				if (!StringUtils.hasText(token)) {
					SecurityContextHolder.clearContext();
					TenantContext.clear();
					SecurityFilterErrorWriter.writeJsonError(
							request,
							response,
							HttpServletResponse.SC_UNAUTHORIZED,
							"Authentication token is required."
					);
					return;
				}
				try {
					Claims claims = jwtTokenProvider.parseAndValidate(token);
					Long userId = Long.valueOf(claims.getSubject());
					Number tenantClaim = claims.get("tenantId", Number.class);
					Long tenantId = tenantClaim != null ? tenantClaim.longValue() : null;
					if (tenantId == null) {
						throw new JwtException("Missing tenant claim in token.");
					}

					tenantResolverService.resolveActiveTenantById(tenantId);
					TenantContext.setTenantId(tenantId);
					CustomUserPrincipal principal = userDetailsService.loadUserByIdAndTenant(userId, tenantId);
					if (!principal.isEnabled() || !principal.isAccountNonLocked()) {
						SecurityContextHolder.clearContext();
						TenantContext.clear();
						SecurityFilterErrorWriter.writeJsonError(
								request,
								response,
								HttpServletResponse.SC_FORBIDDEN,
								"Account is locked or pending approval."
						);
						return;
					}
					UsernamePasswordAuthenticationToken authentication =
							new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
					authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
					SecurityContextHolder.getContext().setAuthentication(authentication);
				} catch (TenantIsolationException ex) {
					log.warn("Rejected JWT for inactive tenant on {}: {}", request.getRequestURI(), ex.getMessage());
					SecurityContextHolder.clearContext();
					TenantContext.clear();
					SecurityFilterErrorWriter.writeJsonError(
							request,
							response,
							HttpServletResponse.SC_FORBIDDEN,
							"Organization tenant is unavailable or inactive."
					);
					return;
				} catch (ResourceNotFoundException | UsernameNotFoundException | JwtException | IllegalArgumentException ex) {
					log.debug("Rejected invalid JWT token on {}: {}", request.getRequestURI(), ex.getMessage());
					SecurityContextHolder.clearContext();
					TenantContext.clear();
					SecurityFilterErrorWriter.writeJsonError(
							request,
							response,
							HttpServletResponse.SC_UNAUTHORIZED,
							"Invalid or expired authentication token."
					);
					return;
				}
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
