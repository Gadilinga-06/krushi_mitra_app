package com.krushimitra.security;

import java.util.Optional;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krushimitra.constants.ApprovalStatus;
import com.krushimitra.constants.RoleName;
import com.krushimitra.entity.AdvisorProfile;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.repository.AdvisorProfileRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.utils.PhoneNumberUtils;

/**
 * Loads user principals by email or mobile number while respecting tenant context and advisor approval.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

	private final UserRepository userRepository;
	private final AdvisorProfileRepository advisorProfileRepository;

	public CustomUserDetailsService(
			UserRepository userRepository,
			AdvisorProfileRepository advisorProfileRepository) {
		this.userRepository = userRepository;
		this.advisorProfileRepository = advisorProfileRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		String trimmed = username == null ? "" : username.trim();
		Long tenantId = TenantContext.getTenantId();

		Optional<User> userOpt;
		if (trimmed.contains("@")) {
			userOpt = tenantId != null
					? userRepository.findByEmailIgnoreCaseAndTenantId(trimmed, tenantId)
					: userRepository.findByEmailIgnoreCase(trimmed);
		} else {
			String mobileLookup = PhoneNumberUtils.normalizeMobileOrRaw(trimmed);
			userOpt = tenantId != null
					? userRepository.findByMobileNumberAndTenantId(mobileLookup, tenantId)
					: userRepository.findByMobileNumber(mobileLookup);
		}

		User user = userOpt.orElseThrow(() -> new UsernameNotFoundException("Invalid credentials."));
		return buildPrincipal(user);
	}

	@Transactional(readOnly = true)
	public CustomUserPrincipal loadUserByIdAndTenant(Long userId, Long tenantId) {
		User user = userRepository.findByIdAndTenantId(userId, tenantId)
				.orElseThrow(() -> new UsernameNotFoundException("User not found in active tenant."));
		return buildPrincipal(user);
	}

	public CustomUserPrincipal buildPrincipal(User user) {
		boolean advisorApproved = true;
		boolean isAdvisor = user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_ADVISOR);
		if (isAdvisor) {
			advisorApproved = advisorProfileRepository.findByUserIdAndTenantId(user.getId(), user.getTenantId())
					.map(AdvisorProfile::getApprovalStatus)
					.map(status -> status == ApprovalStatus.APPROVED)
					.orElse(false);
		}
		return new CustomUserPrincipal(user, advisorApproved);
	}
}
