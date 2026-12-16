package com.krushimitra.security;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.krushimitra.config.AppProperties;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.utils.PhoneNumberUtils;

/**
 * Handles brute-force login attempt protection and audit logging on authentication events.
 */
@Component
public class AuthenticationEventListener {

	private final UserRepository userRepository;
	private final AppProperties appProperties;
	private final AuditLogService auditLogService;

	public AuthenticationEventListener(
			UserRepository userRepository,
			AppProperties appProperties,
			AuditLogService auditLogService) {
		this.userRepository = userRepository;
		this.appProperties = appProperties;
		this.auditLogService = auditLogService;
	}

	@EventListener
	@Transactional
	public void onAuthenticationFailure(AuthenticationFailureBadCredentialsEvent event) {
		if (event.getAuthentication() == null) {
			return;
		}
		String identifier = event.getAuthentication().getName();
		if (identifier == null || identifier.isBlank()) {
			return;
		}
		String trimmed = identifier.trim();
		Long tenantId = TenantContext.getTenantId();
		Optional<User> userOpt = findUserByIdentifier(trimmed, tenantId);

		userOpt.ifPresent(user -> {
			int attempts = user.getFailedLoginAttempts() + 1;
			user.setFailedLoginAttempts(attempts);
			int maxAttempts = Math.max(appProperties.getSecurity().getMaxLoginAttempts(), 1);
			if (attempts >= maxAttempts) {
				int lockMinutes = Math.max(appProperties.getSecurity().getLockDurationMinutes(), 1);
				user.setLockedUntil(Instant.now().plus(lockMinutes, ChronoUnit.MINUTES));
				auditLogService.log(user.getTenantId(), user.getId(), null, "ACCOUNT_LOCKED",
						"User", String.valueOf(user.getId()), null,
						"Account locked after " + attempts + " failed login attempts.");
			} else {
				auditLogService.log(user.getTenantId(), user.getId(), null, "LOGIN_FAILED",
						"User", String.valueOf(user.getId()), null,
						"Failed login attempt #" + attempts);
			}
			userRepository.save(user);
		});
	}

	private Optional<User> findUserByIdentifier(String trimmedIdentifier, Long tenantId) {
		if (trimmedIdentifier.contains("@")) {
			return tenantId != null
					? userRepository.findByEmailIgnoreCaseAndTenantId(trimmedIdentifier, tenantId)
					: userRepository.findByEmailIgnoreCase(trimmedIdentifier);
		}
		String mobileLookup = PhoneNumberUtils.normalizeMobileOrRaw(trimmedIdentifier);
		return tenantId != null
				? userRepository.findByMobileNumberAndTenantId(mobileLookup, tenantId)
				: userRepository.findByMobileNumber(mobileLookup);
	}

	@EventListener
	@Transactional
	public void onAuthenticationSuccess(AuthenticationSuccessEvent event) {
		if (event.getAuthentication().getPrincipal() instanceof CustomUserPrincipal principal) {
			User user = userRepository.findByIdAndTenantId(principal.getUserId(), principal.getTenantId())
					.orElse(null);
			if (user != null) {
				user.setFailedLoginAttempts(0);
				user.setLockedUntil(null);
				user.setLastLoginAt(Instant.now());
				userRepository.save(user);
				auditLogService.log(user.getTenantId(), user.getId(),
						principal.getAuthorities().toString(), "LOGIN_SUCCESS",
						"User", String.valueOf(user.getId()), null,
						"User authenticated successfully.");
			}
		}
	}
}
