package com.krushimitra.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.entity.DiseaseCatalogItem;

public interface DiseaseCatalogRepository extends JpaRepository<DiseaseCatalogItem, Long> {

	@Query("""
			SELECT d FROM DiseaseCatalogItem d
			WHERE d.active = true AND (d.tenantId IS NULL OR d.tenantId = :tenantId)
			ORDER BY d.nameEn ASC
			""")
	List<DiseaseCatalogItem> findActiveForTenant(@Param("tenantId") Long tenantId);

	@Query("""
			SELECT d FROM DiseaseCatalogItem d
			WHERE (d.tenantId IS NULL OR d.tenantId = :tenantId)
			ORDER BY d.nameEn ASC
			""")
	Page<DiseaseCatalogItem> findManageableForTenant(@Param("tenantId") Long tenantId, Pageable pageable);

	Optional<DiseaseCatalogItem> findByDiseaseCodeIgnoreCase(String diseaseCode);

	Optional<DiseaseCatalogItem> findFirstByNameEnContainingIgnoreCaseAndActiveTrue(String namePart);
}
