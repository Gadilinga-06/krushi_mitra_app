package com.krushimitra.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.entity.EquipmentItem;

public interface EquipmentRepository extends JpaRepository<EquipmentItem, Long> {

	List<EquipmentItem> findAllByTenantIdAndFarmerIdOrderByNextMaintenanceDateAscNameAsc(Long tenantId, Long farmerId);

	Optional<EquipmentItem> findByIdAndTenantIdAndFarmerId(Long id, Long tenantId, Long farmerId);
}
