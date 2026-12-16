package com.krushimitra.security;

import java.io.IOException;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.web.filter.OncePerRequestFilter;

import com.krushimitra.config.AppProperties;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Dual-chain Spring Security configuration:
 * 1) Stateless JWT security for /api/** endpoints
 * 2) Stateful session security with CSRF protection for Thymeleaf web UI
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

	private final JwtAuthenticationFilter jwtAuthenticationFilter;
	private final AuthenticatedTenantSyncFilter authenticatedTenantSyncFilter;
	private final RoleBasedAuthSuccessHandler roleBasedAuthSuccessHandler;

	public SecurityConfig(
			JwtAuthenticationFilter jwtAuthenticationFilter,
			AuthenticatedTenantSyncFilter authenticatedTenantSyncFilter,
			RoleBasedAuthSuccessHandler roleBasedAuthSuccessHandler) {
		this.jwtAuthenticationFilter = jwtAuthenticationFilter;
		this.authenticatedTenantSyncFilter = authenticatedTenantSyncFilter;
		this.roleBasedAuthSuccessHandler = roleBasedAuthSuccessHandler;
	}

	@Bean
	public AuthRateLimitFilter authRateLimitFilter(AppProperties appProperties) {
		return new AuthRateLimitFilter(appProperties);
	}

	@Bean
	@Order(1)
	public SecurityFilterChain apiSecurityFilterChain(
			HttpSecurity http,
			AuthRateLimitFilter authRateLimitFilter) throws Exception {
		http
				.securityMatcher("/api/**")
				.cors(Customizer.withDefaults())
				.csrf(csrf -> csrf.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/api/auth/me").authenticated()
						.requestMatchers("/api/health", "/api/auth/**").permitAll()
						.requestMatchers("/api/admin/**").hasRole("ADMIN")
						.requestMatchers("/api/advisor/**").hasRole("ADVISOR")
						.requestMatchers(HttpMethod.POST, "/api/farmer/market-prices/sync").denyAll()
						.requestMatchers("/api/farmer/**").hasRole("FARMER")
						.anyRequest().authenticated()
				)
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint((req, res, authEx) -> {
							res.setStatus(HttpStatus.UNAUTHORIZED.value());
							res.setContentType(MediaType.APPLICATION_JSON_VALUE);
							res.getWriter().write("{\"success\":false,\"message\":\"Authentication required\"}");
						})
						.accessDeniedHandler((req, res, deniedEx) -> {
							res.setStatus(HttpStatus.FORBIDDEN.value());
							res.setContentType(MediaType.APPLICATION_JSON_VALUE);
							res.getWriter().write("{\"success\":false,\"message\":\"Access denied\"}");
						})
				)
				.addFilterBefore(authRateLimitFilter, UsernamePasswordAuthenticationFilter.class)
				.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
				.addFilterAfter(authenticatedTenantSyncFilter, JwtAuthenticationFilter.class);

		return http.build();
	}

	@Bean
	@Order(2)
	public SecurityFilterChain webSecurityFilterChain(
			HttpSecurity http,
			DaoAuthenticationProvider portalAuthenticationProvider,
			AuthRateLimitFilter authRateLimitFilter) throws Exception {
		http
				.authenticationProvider(portalAuthenticationProvider)
				.headers(headers -> headers
						.referrerPolicy(ref -> ref.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
						.permissionsPolicyHeader(policy -> policy.policy("geolocation=(self), microphone=(self), camera=(self)"))
				)
				.csrf(csrf -> csrf
						.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
				)
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(
								"/",
								"/auth/**",
								"/actuator/health",
								"/css/**",
								"/js/**",
								"/images/**",
								"/videos/**",
								"/manifest.webmanifest",
								"/sw.js",
								"/offline.html",
								"/v3/api-docs",
								"/api-docs",
								"/favicon.ico",
								"/error"
						).permitAll()
						.requestMatchers("/admin/**").hasRole("ADMIN")
						.requestMatchers("/advisor/**").hasRole("ADVISOR")
						.requestMatchers(HttpMethod.POST, "/farmer/market-prices/sync").denyAll()
						.requestMatchers("/farmer/**").hasRole("FARMER")
						.anyRequest().authenticated()
				)
				.formLogin(form -> form
						.loginPage("/auth/login")
						.loginProcessingUrl("/auth/login")
						.usernameParameter("email")
						.passwordParameter("password")
						.authenticationDetailsSource(PortalLoginDetails::new)
						.successHandler(roleBasedAuthSuccessHandler)
						.failureHandler((req, res, ex) -> {
							String role = LoginPortalPolicy.normalizeUiRole(
									req.getParameter(LoginPortalPolicy.ROLE_PARAM));
							res.sendRedirect(req.getContextPath() + "/auth/login?role=" + role + "&error=true");
						})
						.permitAll()
				)
				.logout(logout -> logout
						.logoutUrl("/auth/logout")
						.logoutSuccessUrl("/auth/login?logout=true")
						.invalidateHttpSession(true)
						.deleteCookies("JSESSIONID")
						.permitAll()
				)
				.exceptionHandling(ex -> ex
						.accessDeniedHandler((req, res, deniedEx) -> {
							String uri = req.getRequestURI();
							if (deniedEx instanceof CsrfException && uri != null && uri.startsWith("/auth/")) {
								String target = (uri.equals("/auth/register/farmer")
										|| uri.equals("/auth/register/advisor")
										|| uri.equals("/auth/register/tenant"))
										? uri + "?sessionExpired=true"
										: "/auth/login?sessionExpired=true";
								res.sendRedirect(req.getContextPath() + target);
								return;
							}
							new AccessDeniedHandlerImpl().handle(req, res, deniedEx);
						})
				)
				.addFilterBefore(authRateLimitFilter, UsernamePasswordAuthenticationFilter.class)
				.addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
				.addFilterAfter(authenticatedTenantSyncFilter, UsernamePasswordAuthenticationFilter.class);

		return http.build();
	}

	/**
	 * Eagerly resolves the deferred CSRF token before response headers commit so the XSRF-TOKEN cookie is always sent.
	 */
	private static final class CsrfCookieFilter extends OncePerRequestFilter {
		@Override
		protected void doFilterInternal(
				HttpServletRequest request,
				HttpServletResponse response,
				FilterChain filterChain) throws ServletException, IOException {
			CsrfToken csrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
			if (csrfToken != null) {
				csrfToken.getToken();
			}
			filterChain.doFilter(request, response);
		}
	}

	@Bean
	public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
		return configuration.getAuthenticationManager();
	}

	@Bean
	public SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	@Bean
	public DaoAuthenticationProvider portalAuthenticationProvider(
			CustomUserDetailsService customUserDetailsService,
			PasswordEncoder passwordEncoder) {
		return new PortalAwareDaoAuthenticationProvider(customUserDetailsService, passwordEncoder);
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder(12);
	}

	private static final class PortalLoginDetails extends WebAuthenticationDetails {
		private final String loginPortal;

		PortalLoginDetails(HttpServletRequest request) {
			super(request);
			this.loginPortal = LoginPortalPolicy.normalizePortalOrNull(
					request.getParameter(LoginPortalPolicy.ROLE_PARAM));
		}

		String getLoginPortal() {
			return loginPortal;
		}
	}

	private static final class PortalAwareDaoAuthenticationProvider extends DaoAuthenticationProvider {
		PortalAwareDaoAuthenticationProvider(
				CustomUserDetailsService userDetailsService,
				PasswordEncoder passwordEncoder) {
			super(userDetailsService);
			setPasswordEncoder(passwordEncoder);
		}

		@Override
		protected void additionalAuthenticationChecks(
				UserDetails userDetails,
				UsernamePasswordAuthenticationToken authentication) throws AuthenticationException {
			super.additionalAuthenticationChecks(userDetails, authentication);
			if (authentication.getDetails() instanceof PortalLoginDetails details) {
				String rawIdentifier = authentication.getPrincipal() == null
						? ""
						: authentication.getPrincipal().toString();
				LoginPortalPolicy.assertPortalMatches(details.getLoginPortal(), rawIdentifier, userDetails);
			}
		}
	}
}
