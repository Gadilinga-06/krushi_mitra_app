package com.krushimitra.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.entity.AdvisorQuery;

public interface AdvisorQueryRepository extends JpaRepository<AdvisorQuery, Long> {

	List<AdvisorQuery> findTop10ByTenantIdAndFarmerIdOrderByCreatedAtDesc(Long tenantId, Long farmerId);

	Optional<AdvisorQuery> findByIdAndTenantId(Long id, Long tenantId);

	long countByTenantId(Long tenantId);

	long countByTenantIdAndStatus(Long tenantId, String status);

	@Query("""
			SELECT COUNT(DISTINCT q.farmer.id) FROM AdvisorQuery q
			WHERE q.tenantId = :tenantId AND q.advisor.id = :advisorId
			""")
	long countDistinctAssignedFarmers(@Param("tenantId") Long tenantId, @Param("advisorId") Long advisorId);

	@Query("""
			SELECT q FROM AdvisorQuery q
			WHERE q.tenantId = :tenantId
			  AND (q.advisor IS NULL OR q.advisor.id = :advisorId)
			  AND (:status IS NULL OR :status = '' OR q.status = :status)
			  AND (:search IS NULL OR :search = ''
			       OR LOWER(q.subject) LIKE LOWER(CONCAT('%', :search, '%'))
			       OR LOWER(q.question) LIKE LOWER(CONCAT('%', :search, '%'))
			       OR LOWER(q.farmer.fullName) LIKE LOWER(CONCAT('%', :search, '%')))
			""")
	Page<AdvisorQuery> searchAdvisorQueries(
			@Param("tenantId") Long tenantId,
			@Param("advisorId") Long advisorId,
			@Param("status") String status,
			@Param("search") String search,
			Pageable pageable
	);

	@Query("""
			SELECT DISTINCT q.farmer FROM AdvisorQuery q
			WHERE q.tenantId = :tenantId AND q.advisor.id = :advisorId
			""")
	List<com.krushimitra.entity.User> findAssignedFarmers(
			@Param("tenantId") Long tenantId,
			@Param("advisorId") Long advisorId
	);
}
