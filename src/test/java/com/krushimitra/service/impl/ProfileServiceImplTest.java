package com.krushimitra.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.krushimitra.constants.ApprovalStatus;
import com.krushimitra.dto.AdvisorProfileUpdateRequest;
import com.krushimitra.dto.ChangePasswordRequest;
import com.krushimitra.dto.FarmerProfileUpdateRequest;
import com.krushimitra.entity.AdvisorProfile;
import com.krushimitra.entity.FarmerProfile;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.AdvisorProfileRepository;
import com.krushimitra.repository.FarmerProfileRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;

@ExtendWith(MockitoExtension.class)
class ProfileServiceImplTest {

	@Mock private UserRepository userRepository;
	@Mock private FarmerProfileRepository farmerProfileRepository;
	@Mock private AdvisorProfileRepository advisorProfileRepository;
	@Mock private TenantIsolationGuard tenantIsolationGuard;
	@Mock private AuditLogService auditLogService;

	private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
	private ProfileServiceImpl service;

	@BeforeEach
	void setUp() {
		when(tenantIsolationGuard.requireCurrentTenantId()).thenReturn(1L);
		service = new ProfileServiceImpl(
				userRepository,
				farmerProfileRepository,
				advisorProfileRepository,
				tenantIsolationGuard,
				passwordEncoder,
				auditLogService
		);
	}

	@Test
	void updateFarmerProfilePersistsFieldsAndAudits() {
		User farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);
		farmer.setFullName("Ramesh");
		farmer.setMobileNumber("+919876543210");
		farmer.setPreferredLanguage("kn");

		FarmerProfile profile = new FarmerProfile();
		profile.setId(100L);
		profile.setTenantId(1L);
		profile.setUser(farmer);
		profile.setDistrict("Mandya");
		profile.setState("Karnataka");

		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));
		when(farmerProfileRepository.findByUserIdAndTenantId(10L, 1L)).thenReturn(Optional.of(profile));
		when(userRepository.existsByEmailIgnoreCase("ramesh@example.in")).thenReturn(false);

		FarmerProfileUpdateRequest req = new FarmerProfileUpdateRequest();
		req.setFullName("Ramesh Gowda");
		req.setEmail("ramesh@example.in");
		req.setPreferredLanguage("hi");
		req.setVillage("Maddur");
		req.setTaluk("Maddur");
		req.setDistrict("Mandya");
		req.setState("Karnataka");
		req.setPincode("571428");
		req.setTotalLandAcres(new BigDecimal("4.50"));
		req.setPrimarySoilType("Red Loam");
		req.setIrrigationAccess(true);
		req.setFarmingExperienceYears(12);

		var dto = service.updateFarmerProfile(10L, req);

		assertThat(dto.fullName()).isEqualTo("Ramesh Gowda");
		assertThat(dto.email()).isEqualTo("ramesh@example.in");
		assertThat(dto.preferredLanguage()).isEqualTo("hi");
		assertThat(dto.primarySoilType()).isEqualTo("Red Loam");
		assertThat(dto.irrigationAccess()).isTrue();
		verify(farmerProfileRepository).save(profile);
		verify(auditLogService).log(eq(1L), eq(10L), eq("ROLE_FARMER"), eq("FARMER_PROFILE_UPDATED"),
				eq("FARMER_PROFILE"), eq("10"), any(), any());
	}

	@Test
	void updateAdvisorProfileNormalizesMobileAndRejectsDuplicate() {
		User advisor = new User();
		advisor.setId(20L);
		advisor.setTenantId(1L);
		advisor.setFullName("Dr. Asha");
		advisor.setEmail("asha@example.in");

		AdvisorProfile profile = new AdvisorProfile();
		profile.setId(200L);
		profile.setTenantId(1L);
		profile.setUser(advisor);
		profile.setApprovalStatus(ApprovalStatus.APPROVED);

		when(userRepository.findByIdAndTenantId(20L, 1L)).thenReturn(Optional.of(advisor));
		when(advisorProfileRepository.findByUserIdAndTenantId(20L, 1L)).thenReturn(Optional.of(profile));
		when(userRepository.existsByMobileNumber("+919988776655")).thenReturn(true);

		AdvisorProfileUpdateRequest req = new AdvisorProfileUpdateRequest();
		req.setFullName("Dr. Asha");
		req.setMobileNumber("9988776655");
		req.setQualification("PhD Agronomy");
		req.setSpecialization("Soil Health");
		req.setExperienceYears(9);
		req.setState("Karnataka");

		assertThatThrownBy(() -> service.updateAdvisorProfile(20L, req))
				.isInstanceOf(BusinessValidationException.class)
				.hasMessageContaining("mobile number already exists");
	}

	@Test
	void changePasswordVerifiesCurrentPasswordAndHashesNewPassword() {
		User user = new User();
		user.setId(10L);
		user.setTenantId(1L);
		user.setPasswordHash(passwordEncoder.encode("OldPass@123"));

		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(user));

		ChangePasswordRequest wrong = new ChangePasswordRequest();
		wrong.setCurrentPassword("WrongPass@1");
		wrong.setNewPassword("NewPass@123");
		wrong.setConfirmNewPassword("NewPass@123");

		assertThatThrownBy(() -> service.changePassword(10L, "ROLE_FARMER", wrong))
				.isInstanceOf(BusinessValidationException.class)
				.hasMessageContaining("Current password is incorrect");

		ChangePasswordRequest valid = new ChangePasswordRequest();
		valid.setCurrentPassword("OldPass@123");
		valid.setNewPassword("NewPass@123");
		valid.setConfirmNewPassword("NewPass@123");

		service.changePassword(10L, "ROLE_FARMER", valid);

		assertThat(passwordEncoder.matches("NewPass@123", user.getPasswordHash())).isTrue();
		verify(userRepository).save(user);
		verify(auditLogService).log(eq(1L), eq(10L), eq("ROLE_FARMER"), eq("PASSWORD_CHANGED"),
				eq("USER"), eq("10"), any(), any());
	}
}
