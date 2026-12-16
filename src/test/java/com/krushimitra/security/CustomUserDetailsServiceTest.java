package com.krushimitra.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.repository.AdvisorProfileRepository;
import com.krushimitra.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private AdvisorProfileRepository advisorProfileRepository;

	private CustomUserDetailsService service;

	@BeforeEach
	void setUp() {
		service = new CustomUserDetailsService(userRepository, advisorProfileRepository);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void resolvesNormalizedMobileNumberAndEnforcesLockState() {
		TenantContext.setTenantId(1L);
		User farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);
		farmer.setFullName("Ramesh");
		farmer.setMobileNumber("+919876543210");
		farmer.setPasswordHash("$2a$12$hash");
		farmer.setStatus(UserStatus.ACTIVE);
		farmer.setLockedUntil(Instant.now().plus(10, ChronoUnit.MINUTES));
		Role role = new Role();
		role.setName(RoleName.ROLE_FARMER);
		farmer.setRoles(Set.of(role));

		when(userRepository.findByMobileNumberAndTenantId("+919876543210", 1L))
				.thenReturn(Optional.of(farmer));

		var details = service.loadUserByUsername("09876543210");
		assertEquals("+919876543210", details.getUsername());
		assertTrue(details.isEnabled());
		assertFalse(details.isAccountNonLocked());

		farmer.setLockedUntil(null);
		var unlockedDetails = service.loadUserByUsername("9876543210");
		assertTrue(unlockedDetails.isAccountNonLocked());
	}

	@Test
	void invalidOrUnknownMobileDoesNotLeakValidationException() {
		TenantContext.setTenantId(1L);
		when(userRepository.findByMobileNumberAndTenantId("bad-input", 1L)).thenReturn(Optional.empty());
		assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("bad-input"));
	}
}
