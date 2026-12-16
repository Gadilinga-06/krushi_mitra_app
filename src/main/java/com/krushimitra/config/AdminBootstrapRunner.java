package com.krushimitra.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.krushimitra.constants.AppConstants;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.repository.RoleRepository;
import com.krushimitra.repository.UserRepository;

/**
 * Provisions the initial platform administrator only when ADMIN_BOOTSTRAP_EMAIL
 * and ADMIN_BOOTSTRAP_PASSWORD environment variables are provided and no admin exists yet.
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

	private final AppProperties appProperties;
	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final TenantResolverService tenantResolverService;
	private final PasswordEncoder passwordEncoder;

	public AdminBootstrapRunner(
			AppProperties appProperties,
			UserRepository userRepository,
			RoleRepository roleRepository,
			TenantResolverService tenantResolverService,
			PasswordEncoder passwordEncoder) {
		this.appProperties = appProperties;
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.tenantResolverService = tenantResolverService;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		String email = appProperties.getSecurity().getAdminBootstrapEmail();
		String password = appProperties.getSecurity().getAdminBootstrapPassword();
		if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
			return;
		}
		if (userRepository.existsByRoles_Name(RoleName.ROLE_ADMIN)) {
			return;
		}

		Tenant defaultTenant = tenantResolverService.resolveActiveTenantByCodeOrDefault(AppConstants.DEFAULT_TENANT_CODE);
		Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN)
				.orElseThrow(() -> new IllegalStateException("ROLE_ADMIN is missing in database."));

		try {
			TenantContext.setTenantId(defaultTenant.getId());
			User admin = new User();
			admin.setTenantId(defaultTenant.getId());
			admin.setFullName(appProperties.getSecurity().getAdminBootstrapName());
			admin.setEmail(email.trim().toLowerCase());
			admin.setPasswordHash(passwordEncoder.encode(password));
			admin.setPreferredLanguage("en");
			admin.setStatus(UserStatus.ACTIVE);
			admin.setEmailVerified(true);
			admin.getRoles().add(adminRole);
			userRepository.save(admin);
			log.info("Bootstrapped initial platform admin account for {}", admin.getEmail());
		} finally {
			TenantContext.clear();
		}
	}
}
