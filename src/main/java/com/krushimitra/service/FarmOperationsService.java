package com.krushimitra.service;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.krushimitra.dto.EquipmentItemRequest;
import com.krushimitra.dto.FarmOperationsSummaryDto;
import com.krushimitra.dto.InventoryItemRequest;
import com.krushimitra.dto.LabourRecordRequest;

public interface FarmOperationsService {

	FarmOperationsSummaryDto getOperationsSummary(Long farmerUserId);

	FarmOperationsSummaryDto.LabourRecordDto addLabourRecord(Long farmerUserId, LabourRecordRequest request);

	FarmOperationsSummaryDto.LabourRecordDto markLabourPaid(Long farmerUserId, Long recordId);

	void deleteLabourRecord(Long farmerUserId, Long recordId);

	FarmOperationsSummaryDto.InventoryItemDto addInventoryItem(Long farmerUserId, InventoryItemRequest request);

	FarmOperationsSummaryDto.InventoryItemDto adjustInventoryQuantity(Long farmerUserId, Long itemId, BigDecimal delta);

	void deleteInventoryItem(Long farmerUserId, Long itemId);

	FarmOperationsSummaryDto.EquipmentItemDto addEquipmentItem(Long farmerUserId, EquipmentItemRequest request);

	FarmOperationsSummaryDto.EquipmentItemDto recordEquipmentMaintenance(
			Long farmerUserId, Long equipmentId, LocalDate nextMaintenanceDate, String conditionStatus, String notes);

	void deleteEquipmentItem(Long farmerUserId, Long equipmentId);
}
