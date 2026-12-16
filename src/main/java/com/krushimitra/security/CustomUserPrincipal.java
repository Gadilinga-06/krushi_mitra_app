package com.krushimitra.security;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.entity.User;

/**
 * Authenticated Spring Security principal carrying tenant ID and role metadata.
 */
public class CustomUserPrincipal implements UserDetails {

	private final Long userId;
	private final Long tenantId;
	private final String username;
	private final String fullName;
	private final String email;
	private final String mobileNumber;
	private final String passwordHash;
	private final String preferredLanguage;
	private final boolean enabled;
	private final boolean accountNonLocked;
	private final Set<GrantedAuthority> authorities;

	public CustomUserPrincipal(User user, boolean advisorApproved) {
		this.userId = user.getId();
		this.tenantId = user.getTenantId();
		this.username = user.getEmail() != null ? user.getEmail() : user.getMobileNumber();
		this.fullName = user.getFullName();
		this.email = user.getEmail();
		this.mobileNumber = user.getMobileNumber();
		this.passwordHash = user.getPasswordHash() != null ? user.getPasswordHash() : "";
		this.preferredLanguage = user.getPreferredLanguage();
		boolean isAdvisor = user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_ADVISOR);
		boolean isActive = user.getStatus() == UserStatus.ACTIVE;
		this.enabled = isActive && (!isAdvisor || (user.isEmailVerified() && advisorApproved));
		this.accountNonLocked = user.getLockedUntil() == null || user.getLockedUntil().isBefore(Instant.now());
		this.authorities = user.getRoles().stream()
				.map(role -> new SimpleGrantedAuthority(role.getName().name()))
				.collect(Collectors.toUnmodifiableSet());
	}

	public Long getUserId() {
		return userId;
	}

	public Long getTenantId() {
		return tenantId;
	}

	public String getFullName() {
		return fullName;
	}

	public String getEmail() {
		return email;
	}

	public String getMobileNumber() {
		return mobileNumber;
	}

	public String getPreferredLanguage() {
		return preferredLanguage;
	}

	public boolean hasRole(RoleName roleName) {
		return authorities.stream().anyMatch(a -> a.getAuthority().equals(roleName.name()));
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return authorities;
	}

	@Override
	public String getPassword() {
		return passwordHash;
	}

	@Override
	public String getUsername() {
		return username;
	}

	@Override
	public boolean isAccountNonExpired() {
		return true;
	}

	@Override
	public boolean isAccountNonLocked() {
		return accountNonLocked;
	}

	@Override
	public boolean isCredentialsNonExpired() {
		return true;
	}

	@Override
	public boolean isEnabled() {
		return enabled;
	}
}
