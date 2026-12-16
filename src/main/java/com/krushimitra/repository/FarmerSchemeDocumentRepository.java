package com.krushimitra.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.entity.FarmerSchemeDocument;

public interface FarmerSchemeDocumentRepository extends JpaRepository<FarmerSchemeDocument, Long> {

	List<FarmerSchemeDocument> findAllByTenantIdAndFarmerIdOrderByCreatedAtDesc(Long tenantId, Long farmerId);

	List<FarmerSchemeDocument> findAllByTenantIdAndFarmerIdAndSchemeIdOrderByCreatedAtDesc(
			Long tenantId, Long farmerId, Long schemeId);

	Optional<FarmerSchemeDocument> findByIdAndTenantIdAndFarmerId(Long id, Long tenantId, Long farmerId);

	long countByTenantIdAndFarmerIdAndApplicationId(Long tenantId, Long farmerId, Long applicationId);

	long countByTenantIdAndFarmerIdAndSchemeId(Long tenantId, Long farmerId, Long schemeId);
}
