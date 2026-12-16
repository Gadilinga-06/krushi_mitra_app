package com.krushimitra.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.entity.DiseaseRecord;

public interface DiseaseRecordRepository extends JpaRepository<DiseaseRecord, Long> {

	List<DiseaseRecord> findTop10ByTenantIdAndFarmerIdOrderByCreatedAtDesc(Long tenantId, Long farmerId);

	List<DiseaseRecord> findAllByTenantIdAndFarmerIdOrderByCreatedAtDesc(Long tenantId, Long farmerId);

	Optional<DiseaseRecord> findByIdAndTenantIdAndFarmerId(Long id, Long tenantId, Long farmerId);

	long countByTenantIdAndFarmerIdAndCreatedAtAfter(Long tenantId, Long farmerId, Instant since);

	long countByTenantIdAndCreatedAtAfter(Long tenantId, Instant since);

	Page<DiseaseRecord> findAllByTenantIdOrderByCreatedAtDesc(Long tenantId, Pageable pageable);

	@Query("""
			SELECT d FROM DiseaseRecord d
			WHERE d.tenantId = :tenantId
			  AND (d.assignedAdvisor IS NULL OR d.assignedAdvisor.id = :advisorId)
			ORDER BY d.advisorReviewRequested DESC, d.createdAt DESC
			""")
	Page<DiseaseRecord> findForAdvisorReview(
			@Param("tenantId") Long tenantId,
			@Param("advisorId") Long advisorId,
			Pageable pageable);

	Optional<DiseaseRecord> findByIdAndTenantId(Long id, Long tenantId);
}
