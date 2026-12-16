package com.krushimitra.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.entity.LabourRecord;

public interface LabourRecordRepository extends JpaRepository<LabourRecord, Long> {

	List<LabourRecord> findAllByTenantIdAndFarmerIdOrderByWorkDateDescIdDesc(Long tenantId, Long farmerId);

	Optional<LabourRecord> findByIdAndTenantIdAndFarmerId(Long id, Long tenantId, Long farmerId);
}
