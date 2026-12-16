package com.krushimitra.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import javax.crypto.SecretKey;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.krushimitra.config.AppProperties;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Generates and validates HMAC-SHA256 JWT tokens for REST API clients.
 */
@Component
public class JwtTokenProvider {

	private static final Logger log = LoggerFactory.getLogger(JwtTokenProvider.class);

	private final SecretKey secretKey;
	private final long expirationMs;

	public JwtTokenProvider(AppProperties appProperties, Environment environment) {
		this.expirationMs = appProperties.getSecurity().getJwtExpirationMs();
		String configuredSecret = appProperties.getSecurity().getJwtSecret();

		if (StringUtils.hasText(configuredSecret)) {
			byte[] keyBytes = configuredSecret.getBytes(StandardCharsets.UTF_8);
			if (keyBytes.length < 32) {
				throw new IllegalStateException("JWT_SECRET must be at least 32 bytes for HS256 security.");
			}
			this.secretKey = Keys.hmacShaKeyFor(keyBytes);
		} else if (environment.acceptsProfiles(Profiles.of("dev", "test"))) {
			log.warn("JWT_SECRET is not set. Generating an ephemeral in-memory signing key for dev/test only.");
			this.secretKey = Jwts.SIG.HS256.key().build();
		} else {
			throw new IllegalStateException("JWT_SECRET environment variable must be configured in production.");
		}
	}

	public String generateToken(CustomUserPrincipal principal) {
		Date now = new Date();
		Date expiry = new Date(now.getTime() + expirationMs);
		List<String> roles = principal.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority)
				.toList();

		return Jwts.builder()
				.subject(String.valueOf(principal.getUserId()))
				.claim("tenantId", principal.getTenantId())
				.claim("username", principal.getUsername())
				.claim("roles", roles)
				.issuedAt(now)
				.expiration(expiry)
				.signWith(secretKey)
				.compact();
	}

	public Claims parseAndValidate(String token) throws JwtException {
		return Jwts.parser()
				.verifyWith(secretKey)
				.build()
				.parseSignedClaims(token)
				.getPayload();
	}

	public long getExpirationMs() {
		return expirationMs;
	}
}
