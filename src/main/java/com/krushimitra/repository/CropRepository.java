package com.krushimitra.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.entity.Crop;

public interface CropRepository extends JpaRepository<Crop, Long> {

	@Query("""
			SELECT c FROM Crop c
			WHERE c.active = true AND (c.tenantId IS NULL OR c.tenantId = :tenantId)
			ORDER BY c.nameEn ASC
			""")
	List<Crop> findAvailableCropsForTenant(@Param("tenantId") Long tenantId);

	@Query("""
			SELECT c FROM Crop c
			WHERE (c.tenantId IS NULL OR c.tenantId = :tenantId)
			ORDER BY c.nameEn ASC
			""")
	Page<Crop> findManageableCropsForTenant(@Param("tenantId") Long tenantId, Pageable pageable);
}
