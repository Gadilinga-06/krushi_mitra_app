package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Aggregated farm resource operations snapshot covering labour wages, input inventory, and equipment.
 */
public record FarmOperationsSummaryDto(
		BigDecimal pendingWagesTotal,
		BigDecimal paidWagesTotal,
		int lowStockCount,
		int maintenanceDueCount,
		List<LabourRecordDto> labourRecords,
		List<InventoryItemDto> inventoryItems,
		List<EquipmentItemDto> equipmentItems
) {

	public record LabourRecordDto(
			Long id,
			Long farmId,
			String farmName,
			String workerName,
			String workerPhone,
			String workType,
			LocalDate workDate,
			BigDecimal hoursWorked,
			BigDecimal wageAmount,
			String paymentStatus,
			LocalDate paidDate,
			String notes
	) {
	}

	public record InventoryItemDto(
			Long id,
			Long farmId,
			String farmName,
			String itemName,
			String category,
			BigDecimal quantity,
			String unit,
			BigDecimal reorderThreshold,
			BigDecimal unitCost,
			LocalDate expiryDate,
			boolean lowStock,
			boolean expiringSoon
	) {
	}

	public record EquipmentItemDto(
			Long id,
			Long farmId,
			String farmName,
			String name,
			String equipmentType,
			LocalDate purchaseDate,
			LocalDate lastMaintenanceDate,
			LocalDate nextMaintenanceDate,
			String conditionStatus,
			String maintenanceNotes,
			boolean maintenanceDue
	) {
	}
}
