package com.krushimitra.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.constants.ApprovalStatus;
import com.krushimitra.entity.AdvisorProfile;

public interface AdvisorProfileRepository extends JpaRepository<AdvisorProfile, Long> {

	Optional<AdvisorProfile> findByUserIdAndTenantId(Long userId, Long tenantId);

	Optional<AdvisorProfile> findByUserId(Long userId);

	Optional<AdvisorProfile> findByIdAndTenantId(Long id, Long tenantId);

	List<AdvisorProfile> findAllByTenantIdAndApprovalStatusOrderByCreatedAtAsc(
			Long tenantId,
			ApprovalStatus approvalStatus
	);

	List<AdvisorProfile> findAllByTenantIdOrderByCreatedAtDesc(Long tenantId);

	Page<AdvisorProfile> findAllByTenantIdOrderByCreatedAtDesc(Long tenantId, Pageable pageable);

	long countByTenantIdAndApprovalStatus(Long tenantId, ApprovalStatus approvalStatus);
}
