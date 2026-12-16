package com.krushimitra.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.constants.OtpPurpose;
import com.krushimitra.entity.OtpVerification;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {

	Optional<OtpVerification> findTopByTenantIdAndMobileNumberAndPurposeAndVerifiedFalseOrderByCreatedAtDesc(
			Long tenantId,
			String mobileNumber,
			OtpPurpose purpose
	);

	Optional<OtpVerification> findTopByTenantIdAndMobileNumberAndPurposeOrderByCreatedAtDesc(
			Long tenantId,
			String mobileNumber,
			OtpPurpose purpose
	);
}
