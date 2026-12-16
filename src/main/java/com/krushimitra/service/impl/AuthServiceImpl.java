package com.krushimitra.service.impl;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.ApprovalStatus;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.TokenType;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.dto.AdvisorRegisterRequest;
import com.krushimitra.dto.AuthLoginRequest;
import com.krushimitra.dto.AuthTokenResponse;
import com.krushimitra.dto.FarmerRegisterRequest;
import com.krushimitra.dto.ForgotPasswordRequest;
import com.krushimitra.dto.ResetPasswordRequest;
import com.krushimitra.dto.UserSummaryDto;
import com.krushimitra.entity.AdvisorProfile;
import com.krushimitra.entity.FarmerProfile;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.entity.VerificationToken;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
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
import com.krushimitra.security.LoginPortalPolicy;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.service.AuthService;
import com.krushimitra.service.TenantSubscriptionService;
import com.krushimitra.utils.PhoneNumberUtils;
import com.krushimitra.utils.TokenHashUtils;

@Service
public class AuthServiceImpl implements AuthService {

	private static final String STRONG_PASSWORD_PATTERN =
			"^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#^()_+=-]).{8,72}$";

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final FarmerProfileRepository farmerProfileRepository;
	private final AdvisorProfileRepository advisorProfileRepository;
	private final VerificationTokenRepository verificationTokenRepository;
	private final TenantResolverService tenantResolverService;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final JwtTokenProvider jwtTokenProvider;
	private final EmailGateway emailGateway;
	private final UserMapper userMapper;
	private final AuditLogService auditLogService;
	private final AppProperties appProperties;
	private final TenantSubscriptionService tenantSubscriptionService;

	public AuthServiceImpl(
			UserRepository userRepository,
			RoleRepository roleRepository,
			FarmerProfileRepository farmerProfileRepository,
			AdvisorProfileRepository advisorProfileRepository,
			VerificationTokenRepository verificationTokenRepository,
			TenantResolverService tenantResolverService,
			PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager,
			JwtTokenProvider jwtTokenProvider,
			EmailGateway emailGateway,
			UserMapper userMapper,
			AuditLogService auditLogService,
			AppProperties appProperties) {
		this(userRepository, roleRepository, farmerProfileRepository, advisorProfileRepository,
				verificationTokenRepository, tenantResolverService, passwordEncoder, authenticationManager,
				jwtTokenProvider, emailGateway, userMapper, auditLogService, appProperties, null);
	}

	@Autowired
	public AuthServiceImpl(
			UserRepository userRepository,
			RoleRepository roleRepository,
			FarmerProfileRepository farmerProfileRepository,
			AdvisorProfileRepository advisorProfileRepository,
			VerificationTokenRepository verificationTokenRepository,
			TenantResolverService tenantResolverService,
			PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager,
			JwtTokenProvider jwtTokenProvider,
			EmailGateway emailGateway,
			UserMapper userMapper,
			AuditLogService auditLogService,
			AppProperties appProperties,
			TenantSubscriptionService tenantSubscriptionService) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.farmerProfileRepository = farmerProfileRepository;
		this.advisorProfileRepository = advisorProfileRepository;
		this.verificationTokenRepository = verificationTokenRepository;
		this.tenantResolverService = tenantResolverService;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.jwtTokenProvider = jwtTokenProvider;
		this.emailGateway = emailGateway;
		this.userMapper = userMapper;
		this.auditLogService = auditLogService;
		this.appProperties = appProperties;
		this.tenantSubscriptionService = tenantSubscriptionService;
	}

	@Override
	@Transactional
	public UserSummaryDto registerFarmer(FarmerRegisterRequest request) {
		if (!request.isAcceptTerms()) {
			throw new BusinessValidationException("Please accept the Terms of Service and Privacy Policy.");
		}
		if (!StringUtils.hasText(request.getPassword()) || !request.getPassword().matches(STRONG_PASSWORD_PATTERN)) {
			throw new BusinessValidationException(
					"Password must be 8-72 characters with uppercase, lowercase, number, and special character.");
		}
		if (!request.getPassword().equals(request.getConfirmPassword())) {
			throw new BusinessValidationException("Password and confirm password do not match.");
		}

		Tenant tenant = tenantResolverService.resolveActiveTenantByCodeOrDefault(request.getTenantCode());
		Long previousTenantId = TenantContext.getTenantId();
		TenantContext.setTenantId(tenant.getId());
		try {
			if (tenantSubscriptionService != null) {
				tenantSubscriptionService.assertCanRegisterFarmer(tenant.getId());
			}

			String normalizedMobile = PhoneNumberUtils.normalizeIndianMobile(request.getMobileNumber());
			if (userRepository.existsByMobileNumber(normalizedMobile)) {
				throw new BusinessValidationException("This mobile number is already registered. Please sign in.");
			}

			String normalizedEmail = null;
			if (StringUtils.hasText(request.getEmail())) {
				normalizedEmail = request.getEmail().trim().toLowerCase();
				if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
					throw new BusinessValidationException("An account with this email already exists.");
				}
			}

			Role farmerRole = roleRepository.findByName(RoleName.ROLE_FARMER)
					.orElseThrow(() -> new IllegalStateException("ROLE_FARMER is missing in database."));

			User user = new User();
			user.setTenantId(tenant.getId());
			user.setFullName(request.getFullName().trim());
			user.setMobileNumber(normalizedMobile);
			if (normalizedEmail != null) {
				user.setEmail(normalizedEmail);
				user.setEmailVerified(true);
			}
			user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
			user.setPreferredLanguage(StringUtils.hasText(request.getPreferredLanguage())
					? request.getPreferredLanguage().trim()
					: "kn");
			user.setStatus(UserStatus.ACTIVE);
			user.setMobileVerified(false);
			user.getRoles().add(farmerRole);
			user = userRepository.save(user);

			FarmerProfile profile = new FarmerProfile();
			profile.setTenantId(tenant.getId());
			profile.setUser(user);
			profile.setVillage(request.getVillage());
			profile.setTaluk(request.getTaluk());
			profile.setDistrict(request.getDistrict().trim());
			profile.setState(request.getState().trim());
			profile.setPincode(request.getPincode());
			farmerProfileRepository.save(profile);

			auditLogService.log(tenant.getId(), user.getId(), RoleName.ROLE_FARMER.name(),
					"FARMER_REGISTERED", "User", String.valueOf(user.getId()), null,
					"Farmer registered with mobile " + normalizedMobile);

			return userMapper.toSummaryDto(user);
		} finally {
			if (previousTenantId != null) {
				TenantContext.setTenantId(previousTenantId);
			} else {
				TenantContext.clear();
			}
		}
	}

	@Override
	@Transactional(readOnly = true)
	public AuthTokenResponse issueJwtForPrincipal(CustomUserPrincipal principal) {
		User user = userRepository.findByIdAndTenantId(principal.getUserId(), principal.getTenantId())
				.orElseThrow(() -> new ResourceNotFoundException("User not found."));
		String token = jwtTokenProvider.generateToken(principal);
		return new AuthTokenResponse(token, "Bearer", jwtTokenProvider.getExpirationMs(), userMapper.toSummaryDto(user));
	}

	@Override
	public AuthTokenResponse loginWithEmailAndPassword(AuthLoginRequest request) {
		String requestedPortal = LoginPortalPolicy.normalizePortalOrNull(request.getLoginRole());
		Tenant tenant = tenantResolverService.resolveActiveTenantByCodeOrDefault(request.getTenantCode());
		Long previousTenantId = TenantContext.getTenantId();
		TenantContext.setTenantId(tenant.getId());
		try {
			String identifier = request.getEmail().trim();
			Authentication authentication = authenticationManager.authenticate(
					new UsernamePasswordAuthenticationToken(identifier, request.getPassword()));
			CustomUserPrincipal principal = (CustomUserPrincipal) authentication.getPrincipal();
			LoginPortalPolicy.assertPortalMatches(requestedPortal, identifier, principal);
			return issueJwtForPrincipal(principal);
		} finally {
			if (previousTenantId != null) {
				TenantContext.setTenantId(previousTenantId);
			} else {
				TenantContext.clear();
			}
		}
	}

	@Override
	@Transactional
	public UserSummaryDto registerAdvisor(AdvisorRegisterRequest request) {
		if (!request.getPassword().equals(request.getConfirmPassword())) {
			throw new BusinessValidationException("Password and confirm password do not match.");
		}

		Tenant tenant = tenantResolverService.resolveActiveTenantByCodeOrDefault(request.getTenantCode());
		Long previousTenantId = TenantContext.getTenantId();
		TenantContext.setTenantId(tenant.getId());
		try {
			if (tenantSubscriptionService != null) {
				tenantSubscriptionService.assertCanRegisterAdvisor(tenant.getId());
			}

			String normalizedEmail = request.getEmail().trim().toLowerCase();
			if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
				throw new BusinessValidationException("An account with this email already exists.");
			}

			String normalizedMobile = null;
			if (StringUtils.hasText(request.getMobileNumber())) {
				normalizedMobile = PhoneNumberUtils.normalizeIndianMobile(request.getMobileNumber());
				if (userRepository.existsByMobileNumber(normalizedMobile)) {
					throw new BusinessValidationException("This mobile number is already registered.");
				}
			}

			Role advisorRole = roleRepository.findByName(RoleName.ROLE_ADVISOR)
					.orElseThrow(() -> new IllegalStateException("ROLE_ADVISOR is missing in database."));

			User user = new User();
			user.setTenantId(tenant.getId());
			user.setFullName(request.getFullName().trim());
			user.setEmail(normalizedEmail);
			user.setMobileNumber(normalizedMobile);
			user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
			user.setPreferredLanguage("en");
			user.setStatus(UserStatus.PENDING_VERIFICATION);
			user.setEmailVerified(false);
			user.getRoles().add(advisorRole);
			user = userRepository.save(user);

		AdvisorProfile profile = new AdvisorProfile();
		profile.setTenantId(tenant.getId());
		profile.setUser(user);
		profile.setQualification(request.getQualification().trim());
		profile.setSpecialization(request.getSpecialization().trim());
		profile.setExperienceYears(request.getExperienceYears());
		profile.setRegistrationNumber(request.getRegistrationNumber());
		profile.setDistrict(request.getDistrict());
		profile.setState(request.getState().trim());
		profile.setLanguagesSpoken(request.getLanguagesSpoken());
		profile.setBio(request.getBio());
		profile.setApprovalStatus(ApprovalStatus.PENDING);
		advisorProfileRepository.save(profile);

		String rawToken = TokenHashUtils.generateSecureToken();
		VerificationToken tokenEntity = new VerificationToken();
		tokenEntity.setTenantId(tenant.getId());
		tokenEntity.setUser(user);
		tokenEntity.setTokenHash(TokenHashUtils.sha256Hex(rawToken));
		tokenEntity.setTokenType(TokenType.EMAIL_VERIFICATION);
		tokenEntity.setExpiresAt(Instant.now().plus(
				appProperties.getSecurity().getEmailVerificationExpiryHours(), ChronoUnit.HOURS));
		verificationTokenRepository.save(tokenEntity);

		String verifyUrl = appProperties.getApp().getBaseUrl() + "/auth/verify-email?token=" + rawToken;
		emailGateway.sendEmail(
				normalizedEmail,
				"Verify your Krushi Mitra Advisor Email",
				"<p>Hello " + user.getFullName() + ",</p>"
						+ "<p>Please verify your email address to submit your advisor profile for admin approval:</p>"
						+ "<p><a href=\"" + verifyUrl + "\">Verify Email Address</a></p>"
		);

			auditLogService.log(tenant.getId(), user.getId(), RoleName.ROLE_ADVISOR.name(),
					"ADVISOR_REGISTERED", "User", String.valueOf(user.getId()), null,
					"Advisor registered and verification email sent");

			return userMapper.toSummaryDto(user);
		} finally {
			if (previousTenantId != null) {
				TenantContext.setTenantId(previousTenantId);
			} else {
				TenantContext.clear();
			}
		}
	}

	@Override
	@Transactional
	public void verifyEmailToken(String rawToken) {
		if (!StringUtils.hasText(rawToken)) {
			throw new BusinessValidationException("Verification token is required.");
		}
		String hash = TokenHashUtils.sha256Hex(rawToken.trim());
		VerificationToken token = verificationTokenRepository.findByTokenHashAndTokenType(
				hash, TokenType.EMAIL_VERIFICATION)
				.orElseThrow(() -> new BusinessValidationException("Invalid verification token."));

		if (token.getUsedAt() != null) {
			throw new BusinessValidationException("This verification link has already been used.");
		}
		if (token.getExpiresAt().isBefore(Instant.now())) {
			throw new BusinessValidationException("This verification link has expired.");
		}

		User user = token.getUser();
		TenantContext.setTenantId(user.getTenantId());
		user.setEmailVerified(true);
		if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
			user.setStatus(UserStatus.ACTIVE);
		}
		userRepository.save(user);

		token.setUsedAt(Instant.now());
		verificationTokenRepository.save(token);

		auditLogService.log(user.getTenantId(), user.getId(), null,
				"EMAIL_VERIFIED", "User", String.valueOf(user.getId()), null,
				"User verified email address");
	}

	@Override
	@Transactional
	public void requestPasswordReset(ForgotPasswordRequest request) {
		String email = request.getEmail().trim().toLowerCase();
		userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
			TenantContext.setTenantId(user.getTenantId());
			String rawToken = TokenHashUtils.generateSecureToken();
			VerificationToken resetToken = new VerificationToken();
			resetToken.setTenantId(user.getTenantId());
			resetToken.setUser(user);
			resetToken.setTokenHash(TokenHashUtils.sha256Hex(rawToken));
			resetToken.setTokenType(TokenType.PASSWORD_RESET);
			resetToken.setExpiresAt(Instant.now().plus(
					appProperties.getSecurity().getPasswordResetExpiryMinutes(), ChronoUnit.MINUTES));
			verificationTokenRepository.save(resetToken);

			String resetUrl = appProperties.getApp().getBaseUrl() + "/auth/reset-password?token=" + rawToken;
			emailGateway.sendEmail(
					email,
					"Krushi Mitra Password Reset Request",
					"<p>Hello " + user.getFullName() + ",</p>"
							+ "<p>Use the link below to reset your password (valid for "
							+ appProperties.getSecurity().getPasswordResetExpiryMinutes() + " minutes):</p>"
							+ "<p><a href=\"" + resetUrl + "\">Reset Password</a></p>"
			);

			auditLogService.log(user.getTenantId(), user.getId(), null,
					"PASSWORD_RESET_REQUESTED", "User", String.valueOf(user.getId()), null,
					"Password reset link dispatched");
		});
	}

	@Override
	@Transactional
	public void resetPassword(ResetPasswordRequest request) {
		if (!request.getNewPassword().equals(request.getConfirmPassword())) {
			throw new BusinessValidationException("New password and confirm password do not match.");
		}
		String hash = TokenHashUtils.sha256Hex(request.getToken().trim());
		VerificationToken token = verificationTokenRepository.findByTokenHashAndTokenType(
				hash, TokenType.PASSWORD_RESET)
				.orElseThrow(() -> new BusinessValidationException("Invalid or expired password reset token."));

		if (token.getUsedAt() != null) {
			throw new BusinessValidationException("This password reset link has already been used.");
		}
		if (token.getExpiresAt().isBefore(Instant.now())) {
			throw new BusinessValidationException("This password reset link has expired.");
		}

		User user = token.getUser();
		TenantContext.setTenantId(user.getTenantId());
		user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
		user.setFailedLoginAttempts(0);
		user.setLockedUntil(null);
		userRepository.save(user);

		token.setUsedAt(Instant.now());
		verificationTokenRepository.save(token);

		auditLogService.log(user.getTenantId(), user.getId(), null,
				"PASSWORD_RESET_COMPLETED", "User", String.valueOf(user.getId()), null,
				"Password successfully reset");
	}
}
