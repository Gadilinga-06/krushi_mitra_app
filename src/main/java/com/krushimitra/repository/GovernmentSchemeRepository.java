package com.krushimitra.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.entity.GovernmentScheme;

public interface GovernmentSchemeRepository extends JpaRepository<GovernmentScheme, Long> {

	@Query("""
			SELECT s FROM GovernmentScheme s
			WHERE s.active = true AND (s.tenantId IS NULL OR s.tenantId = :tenantId)
			ORDER BY s.announcementDate DESC, s.createdAt DESC
			""")
	List<GovernmentScheme> findActiveSchemesForTenant(@Param("tenantId") Long tenantId, Pageable pageable);

	@Query("""
			SELECT s FROM GovernmentScheme s
			WHERE s.active = true AND s.schemeStatus <> 'ARCHIVED'
			  AND (s.tenantId IS NULL OR s.tenantId = :tenantId)
			ORDER BY s.lastVerifiedDate DESC, s.createdAt DESC
			""")
	List<GovernmentScheme> findAllAvailableForTenant(@Param("tenantId") Long tenantId);

	@Query("""
			SELECT s FROM GovernmentScheme s
			WHERE (s.tenantId IS NULL OR s.tenantId = :tenantId)
			ORDER BY s.createdAt DESC
			""")
	Page<GovernmentScheme> findManageableSchemesForTenant(@Param("tenantId") Long tenantId, Pageable pageable);

	@Query("""
			SELECT s FROM GovernmentScheme s
			WHERE s.id = :schemeId AND (s.tenantId IS NULL OR s.tenantId = :tenantId)
			""")
	Optional<GovernmentScheme> findAccessibleScheme(@Param("schemeId") Long schemeId, @Param("tenantId") Long tenantId);

	List<GovernmentScheme> findAllByActiveTrueAndDeadlineDateBetween(LocalDate startDate, LocalDate endDate);

	Optional<GovernmentScheme> findBySchemeCodeIgnoreCase(String schemeCode);

	boolean existsBySchemeCodeIgnoreCase(String schemeCode);
}
