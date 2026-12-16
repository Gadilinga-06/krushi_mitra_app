package com.krushimitra.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.entity.FarmField;

public interface FarmFieldRepository extends JpaRepository<FarmField, Long> {

	List<FarmField> findAllByTenantIdAndFarmIdInOrderByNameAsc(Long tenantId, List<Long> farmIds);

	List<FarmField> findAllByTenantIdAndFarmIdOrderByArchivedAscNameAsc(Long tenantId, Long farmId);

	List<FarmField> findAllByTenantIdAndFarmIdAndArchivedFalseOrderByNameAsc(Long tenantId, Long farmId);

	@EntityGraph(attributePaths = "farm")
	List<FarmField> findAllByTenantIdAndFarmFarmerIdOrderByNameAsc(Long tenantId, Long farmerId);

	@Query("""
			SELECT f FROM FarmField f
			JOIN FETCH f.farm fm
			WHERE f.tenantId = :tenantId
			  AND fm.farmer.id = :farmerId
			  AND f.archived = false
			  AND fm.archived = false
			ORDER BY f.name ASC
			""")
	List<FarmField> findAllByTenantIdAndFarmFarmerIdAndArchivedFalseOrderByNameAsc(
			@Param("tenantId") Long tenantId,
			@Param("farmerId") Long farmerId);

	@EntityGraph(attributePaths = "farm")
	Optional<FarmField> findByIdAndTenantIdAndFarmFarmerId(Long id, Long tenantId, Long farmerId);
}
