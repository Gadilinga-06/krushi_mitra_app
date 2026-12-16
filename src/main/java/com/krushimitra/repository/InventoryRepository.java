package com.krushimitra.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.entity.InventoryItem;

public interface InventoryRepository extends JpaRepository<InventoryItem, Long> {

	List<InventoryItem> findAllByTenantIdAndFarmerIdOrderByItemNameAscIdDesc(Long tenantId, Long farmerId);

	Optional<InventoryItem> findByIdAndTenantIdAndFarmerId(Long id, Long tenantId, Long farmerId);
}
