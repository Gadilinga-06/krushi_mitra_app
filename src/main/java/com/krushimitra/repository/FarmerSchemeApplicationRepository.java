package com.krushimitra.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.entity.FarmerSchemeApplication;

public interface FarmerSchemeApplicationRepository extends JpaRepository<FarmerSchemeApplication, Long> {

	List<FarmerSchemeApplication> findAllByTenantIdAndFarmerIdOrderByUpdatedAtDesc(Long tenantId, Long farmerId);

	Optional<FarmerSchemeApplication> findByTenantIdAndFarmerIdAndSchemeId(Long tenantId, Long farmerId, Long schemeId);

	Optional<FarmerSchemeApplication> findByIdAndTenantIdAndFarmerId(Long id, Long tenantId, Long farmerId);

	@Query("""
			SELECT a FROM FarmerSchemeApplication a
			JOIN FETCH a.farmer
			JOIN FETCH a.scheme
			WHERE a.followUpDate IS NOT NULL
			  AND a.followUpDate BETWEEN :fromDate AND :toDate
			  AND a.status NOT IN ('APPROVED', 'REJECTED', 'COMPLETED')
			""")
	List<FarmerSchemeApplication> findApplicationsNeedingFollowUp(
			@Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

	@Query("""
			SELECT a FROM FarmerSchemeApplication a
			JOIN FETCH a.farmer
			JOIN FETCH a.scheme
			WHERE a.status IN ('INTERESTED', 'DOCUMENTS_PENDING')
			""")
	List<FarmerSchemeApplication> findPendingDocumentApplications();
}
