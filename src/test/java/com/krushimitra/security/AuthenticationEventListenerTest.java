package com.krushimitra.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;

@ExtendWith(MockitoExtension.class)
class AuthenticationEventListenerTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private AuditLogService auditLogService;

	private AppProperties appProperties;
	private AuthenticationEventListener listener;

	@BeforeEach
	void setUp() {
		appProperties = new AppProperties();
		appProperties.getSecurity().setMaxLoginAttempts(5);
		appProperties.getSecurity().setLockDurationMinutes(15);
		listener = new AuthenticationEventListener(userRepository, appProperties, auditLogService);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void failedMobileLoginCountsAttemptsAndLocksAccountConsistently() {
		TenantContext.setTenantId(1L);
		User farmer = buildUser(10L, null, "+919876543210", RoleName.ROLE_FARMER);
		when(userRepository.findByMobileNumberAndTenantId("+919876543210", 1L))
				.thenReturn(Optional.of(farmer));

		// Simulate 4 failed attempts using varied Indian mobile formats
		String[] mobileInputs = { "9876543210", "09876543210", "919876543210", "+91 98765-43210" };
		for (int i = 0; i < mobileInputs.length; i++) {
			listener.onAuthenticationFailure(badCredsEvent(mobileInputs[i]));
			assertEquals(i + 1, farmer.getFailedLoginAttempts());
			assertNull(farmer.getLockedUntil());
		}

		// 5th failed attempt locks the farmer account
		listener.onAuthenticationFailure(badCredsEvent("9876543210"));
		assertEquals(5, farmer.getFailedLoginAttempts());
		assertNotNull(farmer.getLockedUntil());
		verify(auditLogService).log(eq(1L), eq(10L), eq(null), eq("ACCOUNT_LOCKED"),
				eq("User"), eq("10"), eq(null), any());
	}

	@Test
	void failedEmailLoginCountsAttemptsAndLocksAccount() {
		TenantContext.setTenantId(2L);
		User advisor = buildUser(20L, "advisor@agri.in", null, RoleName.ROLE_ADVISOR);
		when(userRepository.findByEmailIgnoreCaseAndTenantId("advisor@agri.in", 2L))
				.thenReturn(Optional.of(advisor));

		for (int i = 0; i < 5; i++) {
			listener.onAuthenticationFailure(badCredsEvent("  advisor@agri.in "));
		}

		assertEquals(5, advisor.getFailedLoginAttempts());
		assertNotNull(advisor.getLockedUntil());
		verify(auditLogService).log(eq(2L), eq(20L), eq(null), eq("ACCOUNT_LOCKED"),
				eq("User"), eq("20"), eq(null), any());
	}

	@Test
	void unknownOrInvalidIdentifiersDoNotThrowOrExposeAccountExistence() {
		TenantContext.setTenantId(1L);
		when(userRepository.findByEmailIgnoreCaseAndTenantId("missing@agri.in", 1L)).thenReturn(Optional.empty());
		when(userRepository.findByMobileNumberAndTenantId("+919999988888", 1L)).thenReturn(Optional.empty());
		when(userRepository.findByMobileNumberAndTenantId("not-a-valid-phone", 1L)).thenReturn(Optional.empty());

		assertDoesNotThrow(() -> listener.onAuthenticationFailure(badCredsEvent("missing@agri.in")));
		assertDoesNotThrow(() -> listener.onAuthenticationFailure(badCredsEvent("9999988888")));
		assertDoesNotThrow(() -> listener.onAuthenticationFailure(badCredsEvent("not-a-valid-phone")));
		assertDoesNotThrow(() -> listener.onAuthenticationFailure(badCredsEvent("   ")));

		verify(userRepository, never()).save(any());
		verify(auditLogService, never()).log(any(), any(), any(), any(), any(), any(), any(), any());
	}

	@Test
	void successfulAuthenticationResetsFailedAttemptsAndClearsLock() {
		User farmer = buildUser(10L, null, "+919876543210", RoleName.ROLE_FARMER);
		farmer.setFailedLoginAttempts(4);
		farmer.setLockedUntil(Instant.now().minus(1, ChronoUnit.MINUTES));
		CustomUserPrincipal principal = new CustomUserPrincipal(farmer, true);

		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));

		var auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
		listener.onAuthenticationSuccess(new AuthenticationSuccessEvent(auth));

		assertEquals(0, farmer.getFailedLoginAttempts());
		assertNull(farmer.getLockedUntil());
		assertNotNull(farmer.getLastLoginAt());
		verify(userRepository).save(farmer);
	}

	private AuthenticationFailureBadCredentialsEvent badCredsEvent(String username) {
		var auth = new UsernamePasswordAuthenticationToken(username, "wrong-pass");
		return new AuthenticationFailureBadCredentialsEvent(auth, new BadCredentialsException("Bad credentials"));
	}

	private User buildUser(Long id, String email, String mobile, RoleName roleName) {
		User user = new User();
		user.setId(id);
		user.setTenantId(TenantContext.getTenantId() != null ? TenantContext.getTenantId() : 1L);
		user.setFullName("Test User");
		user.setEmail(email);
		user.setMobileNumber(mobile);
		user.setStatus(UserStatus.ACTIVE);
		user.setEmailVerified(true);
		user.setMobileVerified(true);
		Role role = new Role();
		role.setName(roleName);
		user.setRoles(Set.of(role));
		return user;
	}
}
