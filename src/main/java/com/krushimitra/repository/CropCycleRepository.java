package com.krushimitra.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.entity.CropCycle;

public interface CropCycleRepository extends JpaRepository<CropCycle, Long> {

	List<CropCycle> findAllByTenantIdAndFarmerIdOrderBySowingDateDesc(Long tenantId, Long farmerId);

	Optional<CropCycle> findByIdAndTenantIdAndFarmerId(Long id, Long tenantId, Long farmerId);

	List<CropCycle> findAllByTenantIdAndFieldIdOrderBySowingDateDesc(Long tenantId, Long fieldId);

	boolean existsByTenantIdAndFieldFarmId(Long tenantId, Long farmId);

	List<CropCycle> findAllByStatusAndExpectedHarvestDateBetween(
			String status, LocalDate startDate, LocalDate endDate);

	@Query("""
			SELECT c FROM CropCycle c
			JOIN FETCH c.farmer
			JOIN FETCH c.crop
			WHERE c.status = 'HARVESTED'
			  AND COALESCE(c.actualHarvestDate, c.expectedHarvestDate) BETWEEN :fromDate AND :toDate
			""")
	List<CropCycle> findHarvestedCyclesBetween(
			@Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);
}
