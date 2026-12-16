package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.TokenType;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.dto.AdvisorRegisterRequest;
import com.krushimitra.dto.AuthLoginRequest;
import com.krushimitra.dto.AuthTokenResponse;
import com.krushimitra.dto.FarmerRegisterRequest;
import com.krushimitra.dto.ResetPasswordRequest;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.entity.VerificationToken;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.integration.EmailGateway;
import com.krushimitra.mapper.UserMapper;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.repository.AdvisorProfileRepository;
import com.krushimitra.repository.FarmerProfileRepository;
import com.krushimitra.repository.RoleRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.repository.VerificationTokenRepository;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.security.JwtTokenProvider;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.utils.TokenHashUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

	@Mock private UserRepository userRepository;
	@Mock private RoleRepository roleRepository;
	@Mock private FarmerProfileRepository farmerProfileRepository;
	@Mock private AdvisorProfileRepository advisorProfileRepository;
	@Mock private VerificationTokenRepository verificationTokenRepository;
	@Mock private TenantResolverService tenantResolverService;
	@Mock private AuthenticationManager authenticationManager;
	@Mock private JwtTokenProvider jwtTokenProvider;
	@Mock private EmailGateway emailGateway;
	@Mock private AuditLogService auditLogService;

	private PasswordEncoder passwordEncoder;
	private AppProperties appProperties;
	private AuthServiceImpl authService;
	private Tenant defaultTenant;

	@BeforeEach
	void setUp() {
		passwordEncoder = new BCryptPasswordEncoder(4);
		appProperties = new AppProperties();
		authService = new AuthServiceImpl(
				userRepository, roleRepository, farmerProfileRepository, advisorProfileRepository,
				verificationTokenRepository, tenantResolverService, passwordEncoder,
				authenticationManager, jwtTokenProvider, emailGateway,
				new UserMapper(), auditLogService, appProperties
		);
		defaultTenant = new Tenant();
		defaultTenant.setId(1L);
		defaultTenant.setCode("DEFAULT_PLATFORM");
		defaultTenant.setStatus(TenantStatus.ACTIVE);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void registerFarmerValidatesTermsStrongPasswordDuplicateMobileAndHashesPassword() {
		FarmerRegisterRequest missingTerms = buildValidFarmerRegisterRequest();
		missingTerms.setAcceptTerms(false);
		assertThrows(BusinessValidationException.class, () -> authService.registerFarmer(missingTerms));

		FarmerRegisterRequest weakPassword = buildValidFarmerRegisterRequest();
		weakPassword.setPassword("farmer123");
		weakPassword.setConfirmPassword("farmer123");
		assertThrows(BusinessValidationException.class, () -> authService.registerFarmer(weakPassword));

		FarmerRegisterRequest mismatch = buildValidFarmerRegisterRequest();
		mismatch.setConfirmPassword("Different@123");
		assertThrows(BusinessValidationException.class, () -> authService.registerFarmer(mismatch));

		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(null)).thenReturn(defaultTenant);
		when(userRepository.existsByMobileNumber("+919876543210")).thenReturn(true);
		assertThrows(BusinessValidationException.class,
				() -> authService.registerFarmer(buildValidFarmerRegisterRequest()));

		Role farmerRole = new Role();
		farmerRole.setName(RoleName.ROLE_FARMER);
		when(userRepository.existsByMobileNumber("+919876543210")).thenReturn(false);
		when(userRepository.existsByEmailIgnoreCase("farmer@agri.in")).thenReturn(false);
		when(roleRepository.findByName(RoleName.ROLE_FARMER)).thenReturn(Optional.of(farmerRole));
		when(userRepository.save(any(User.class))).thenAnswer(inv -> {
			User u = inv.getArgument(0);
			u.setId(55L);
			return u;
		});

		FarmerRegisterRequest validReq = buildValidFarmerRegisterRequest();
		validReq.setEmail("Farmer@Agri.in");
		authService.registerFarmer(validReq);

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(userCaptor.capture());
		User saved = userCaptor.getValue();
		assertEquals("farmer@agri.in", saved.getEmail());
		assertEquals("+919876543210", saved.getMobileNumber());
		assertFalse(saved.isMobileVerified(), "mobileVerified stays false when OTP is disabled");
		assertTrue(passwordEncoder.matches("Farmer@123", saved.getPasswordHash()));
		assertNull(TenantContext.getTenantId());
	}

	@Test
	void advisorCannotEnableLoginUntilEmailVerifiedAndAdminApproved() {
		Role advisorRole = new Role();
		advisorRole.setName(RoleName.ROLE_ADVISOR);

		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(null)).thenReturn(defaultTenant);
		when(userRepository.existsByEmailIgnoreCase("expert@agri.in")).thenReturn(false);
		when(userRepository.existsByMobileNumber("+919876500001")).thenReturn(false);
		when(roleRepository.findByName(RoleName.ROLE_ADVISOR)).thenReturn(Optional.of(advisorRole));
		when(userRepository.save(any(User.class))).thenAnswer(inv -> {
			User u = inv.getArgument(0);
			u.setId(99L);
			return u;
		});

		AdvisorRegisterRequest req = new AdvisorRegisterRequest();
		req.setFullName("Dr. Kavitha");
		req.setEmail("expert@agri.in");
		req.setMobileNumber("9876500001");
		req.setPassword("Strong@123");
		req.setConfirmPassword("Strong@123");
		req.setQualification("PhD Agronomy");
		req.setSpecialization("Paddy & Millet");
		req.setExperienceYears(8);
		req.setState("Karnataka");

		authService.registerAdvisor(req);

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(userCaptor.capture());
		User savedUser = userCaptor.getValue();
		assertEquals(UserStatus.PENDING_VERIFICATION, savedUser.getStatus());
		assertEquals("+919876500001", savedUser.getMobileNumber());
		assertFalse(savedUser.isEmailVerified());
		assertNotEquals("Strong@123", savedUser.getPasswordHash());

		// Principal stays disabled until BOTH emailVerified and advisorApproved are true
		CustomUserPrincipal unapprovedPrincipal = new CustomUserPrincipal(savedUser, false);
		assertFalse(unapprovedPrincipal.isEnabled());

		savedUser.setEmailVerified(true);
		savedUser.setStatus(UserStatus.ACTIVE);
		CustomUserPrincipal emailVerifiedOnly = new CustomUserPrincipal(savedUser, false);
		assertFalse(emailVerifiedOnly.isEnabled());

		CustomUserPrincipal fullyApproved = new CustomUserPrincipal(savedUser, true);
		assertTrue(fullyApproved.isEnabled());
		assertNull(TenantContext.getTenantId());
	}

	@Test
	void loginWithEmailAndPasswordEnforcesPortalRoleWhenSpecified() {
		User farmerUser = buildUser(10L, null, "+919876543210", RoleName.ROLE_FARMER);
		CustomUserPrincipal farmerPrincipal = new CustomUserPrincipal(farmerUser, true);

		User adminUser = buildUser(1L, "admin@krushimitra.org", null, RoleName.ROLE_ADMIN);
		CustomUserPrincipal adminPrincipal = new CustomUserPrincipal(adminUser, true);

		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(null)).thenReturn(defaultTenant);
		when(authenticationManager.authenticate(new UsernamePasswordAuthenticationToken("9876543210", "Farmer@123")))
				.thenReturn(new UsernamePasswordAuthenticationToken(
						farmerPrincipal, null, farmerPrincipal.getAuthorities()));
		when(authenticationManager.authenticate(new UsernamePasswordAuthenticationToken("admin@krushimitra.org", "Admin@123")))
				.thenReturn(new UsernamePasswordAuthenticationToken(
						adminPrincipal, null, adminPrincipal.getAuthorities()));
		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmerUser));
		when(jwtTokenProvider.generateToken(farmerPrincipal)).thenReturn("jwt-token-farmer");
		when(jwtTokenProvider.getExpirationMs()).thenReturn(86400000L);

		AuthLoginRequest validFarmerReq = new AuthLoginRequest();
		validFarmerReq.setEmail("9876543210");
		validFarmerReq.setPassword("Farmer@123");
		validFarmerReq.setLoginRole("FARMER");

		AuthTokenResponse tokenResponse = authService.loginWithEmailAndPassword(validFarmerReq);
		assertEquals("jwt-token-farmer", tokenResponse.accessToken());

		// Farmer cannot escalate via ADMIN portal role
		AuthLoginRequest wrongRoleReq = new AuthLoginRequest();
		wrongRoleReq.setEmail("9876543210");
		wrongRoleReq.setPassword("Farmer@123");
		wrongRoleReq.setLoginRole("ADMIN");
		assertThrows(InsufficientAuthenticationException.class,
				() -> authService.loginWithEmailAndPassword(wrongRoleReq));

		// Admin cannot authenticate via FARMER portal role
		AuthLoginRequest adminAsFarmer = new AuthLoginRequest();
		adminAsFarmer.setEmail("admin@krushimitra.org");
		adminAsFarmer.setPassword("Admin@123");
		adminAsFarmer.setLoginRole("FARMER");
		assertThrows(InsufficientAuthenticationException.class,
				() -> authService.loginWithEmailAndPassword(adminAsFarmer));

		// Unrecognized loginRole rejected cleanly
		AuthLoginRequest bogusRole = new AuthLoginRequest();
		bogusRole.setEmail("admin@krushimitra.org");
		bogusRole.setPassword("Admin@123");
		bogusRole.setLoginRole("SUPERADMIN");
		assertThrows(BadCredentialsException.class,
				() -> authService.loginWithEmailAndPassword(bogusRole));
		assertNull(TenantContext.getTenantId());
	}

	@Test
	void resetPasswordUpdatesBcryptHashUnlocksAccountAndPreventsTokenReuse() {
		User advisor = buildUser(77L, "advisor@agri.in", null, RoleName.ROLE_ADVISOR);
		advisor.setFailedLoginAttempts(5);
		advisor.setLockedUntil(Instant.now().plus(10, ChronoUnit.MINUTES));

		String rawToken = "test-reset-token-123";
		VerificationToken token = new VerificationToken();
		token.setTenantId(1L);
		token.setUser(advisor);
		token.setTokenHash(TokenHashUtils.sha256Hex(rawToken));
		token.setTokenType(TokenType.PASSWORD_RESET);
		token.setExpiresAt(Instant.now().plus(15, ChronoUnit.MINUTES));

		when(verificationTokenRepository.findByTokenHashAndTokenType(
				TokenHashUtils.sha256Hex(rawToken), TokenType.PASSWORD_RESET))
				.thenReturn(Optional.of(token));

		ResetPasswordRequest req = new ResetPasswordRequest();
		req.setToken(rawToken);
		req.setNewPassword("NewPass@2026");
		req.setConfirmPassword("NewPass@2026");

		authService.resetPassword(req);

		assertTrue(passwordEncoder.matches("NewPass@2026", advisor.getPasswordHash()));
		assertEquals(0, advisor.getFailedLoginAttempts());
		assertNotNull(token.getUsedAt());

		// Second use of same one-time token must fail
		assertThrows(BusinessValidationException.class, () -> authService.resetPassword(req));
	}

	private FarmerRegisterRequest buildValidFarmerRegisterRequest() {
		FarmerRegisterRequest req = new FarmerRegisterRequest();
		req.setFullName("Ramesh Gowda");
		req.setMobileNumber("9876543210");
		req.setPassword("Farmer@123");
		req.setConfirmPassword("Farmer@123");
		req.setVillage("Holenarasipura");
		req.setDistrict("Mandya");
		req.setState("Karnataka");
		req.setAcceptTerms(true);
		return req;
	}

	private User buildUser(Long id, String email, String mobile, RoleName roleName) {
		Role role = new Role();
		role.setName(roleName);
		User u = new User();
		u.setId(id);
		u.setTenantId(1L);
		u.setFullName("Test User");
		u.setEmail(email);
		u.setMobileNumber(mobile);
		u.setStatus(UserStatus.ACTIVE);
		u.setEmailVerified(true);
		u.setRoles(Set.of(role));
		return u;
	}
}
