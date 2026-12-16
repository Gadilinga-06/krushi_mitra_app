package com.krushimitra.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.entity.Farm;

public interface FarmRepository extends JpaRepository<Farm, Long> {

	List<Farm> findAllByTenantIdAndFarmerIdOrderByCreatedAtDesc(Long tenantId, Long farmerId);

	List<Farm> findAllByTenantIdAndFarmerIdAndArchivedFalseOrderByCreatedAtDesc(Long tenantId, Long farmerId);

	List<Farm> findAllByTenantIdAndFarmerIdOrderByArchivedAscCreatedAtDesc(Long tenantId, Long farmerId);

	Optional<Farm> findByIdAndTenantIdAndFarmerId(Long id, Long tenantId, Long farmerId);

	long countByTenantId(Long tenantId);

	long countByTenantIdAndFarmerIdAndArchivedFalse(Long tenantId, Long farmerId);
}
