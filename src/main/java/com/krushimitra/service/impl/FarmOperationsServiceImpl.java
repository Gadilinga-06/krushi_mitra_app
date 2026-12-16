package com.krushimitra.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.krushimitra.dto.EquipmentItemRequest;
import com.krushimitra.dto.FarmOperationsSummaryDto;
import com.krushimitra.dto.FarmOperationsSummaryDto.EquipmentItemDto;
import com.krushimitra.dto.FarmOperationsSummaryDto.InventoryItemDto;
import com.krushimitra.dto.FarmOperationsSummaryDto.LabourRecordDto;
import com.krushimitra.dto.InventoryItemRequest;
import com.krushimitra.dto.LabourRecordRequest;
import com.krushimitra.entity.EquipmentItem;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.InventoryItem;
import com.krushimitra.entity.LabourRecord;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.EquipmentRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.InventoryRepository;
import com.krushimitra.repository.LabourRecordRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.FarmOperationsService;
import com.krushimitra.utils.DateTimeUtils;

@Service
public class FarmOperationsServiceImpl implements FarmOperationsService {

	private final LabourRecordRepository labourRecordRepository;
	private final InventoryRepository inventoryRepository;
	private final EquipmentRepository equipmentRepository;
	private final UserRepository userRepository;
	private final FarmRepository farmRepository;
	private final TenantIsolationGuard tenantIsolationGuard;

	public FarmOperationsServiceImpl(
			LabourRecordRepository labourRecordRepository,
			InventoryRepository inventoryRepository,
			EquipmentRepository equipmentRepository,
			UserRepository userRepository,
			FarmRepository farmRepository,
			TenantIsolationGuard tenantIsolationGuard) {
		this.labourRecordRepository = labourRecordRepository;
		this.inventoryRepository = inventoryRepository;
		this.equipmentRepository = equipmentRepository;
		this.userRepository = userRepository;
		this.farmRepository = farmRepository;
		this.tenantIsolationGuard = tenantIsolationGuard;
	}

	@Override
	@Transactional(readOnly = true)
	public FarmOperationsSummaryDto getOperationsSummary(Long farmerUserId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		LocalDate today = DateTimeUtils.todayIst();

		List<LabourRecordDto> labour = labourRecordRepository
				.findAllByTenantIdAndFarmerIdOrderByWorkDateDescIdDesc(tenantId, farmerUserId)
				.stream()
				.map(this::toLabourDto)
				.toList();

		BigDecimal pendingWages = labour.stream()
				.filter(l -> !"PAID".equalsIgnoreCase(l.paymentStatus()))
				.map(LabourRecordDto::wageAmount)
				.reduce(BigDecimal.ZERO, BigDecimal::add);

		BigDecimal paidWages = labour.stream()
				.filter(l -> "PAID".equalsIgnoreCase(l.paymentStatus()))
				.map(LabourRecordDto::wageAmount)
				.reduce(BigDecimal.ZERO, BigDecimal::add);

		List<InventoryItemDto> inventory = inventoryRepository
				.findAllByTenantIdAndFarmerIdOrderByItemNameAscIdDesc(tenantId, farmerUserId)
				.stream()
				.map(item -> toInventoryDto(item, today))
				.toList();

		int lowStockCount = (int) inventory.stream().filter(InventoryItemDto::lowStock).count();

		List<EquipmentItemDto> equipment = equipmentRepository
				.findAllByTenantIdAndFarmerIdOrderByNextMaintenanceDateAscNameAsc(tenantId, farmerUserId)
				.stream()
				.map(eq -> toEquipmentDto(eq, today))
				.toList();

		int maintenanceDueCount = (int) equipment.stream().filter(EquipmentItemDto::maintenanceDue).count();

		return new FarmOperationsSummaryDto(
				pendingWages, paidWages, lowStockCount, maintenanceDueCount, labour, inventory, equipment);
	}

	@Override
	@Transactional
	public LabourRecordDto addLabourRecord(Long farmerUserId, LabourRecordRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User farmer = loadFarmer(tenantId, farmerUserId);
		Farm farm = resolveOptionalFarm(request.getFarmId(), tenantId, farmerUserId);

		LabourRecord record = new LabourRecord();
		record.setTenantId(tenantId);
		record.setFarmer(farmer);
		record.setFarm(farm);
		record.setWorkerName(request.getWorkerName().trim());
		record.setWorkerPhone(trimOrNull(request.getWorkerPhone()));
		record.setWorkType(request.getWorkType().trim());
		record.setWorkDate(request.getWorkDate() != null ? request.getWorkDate() : DateTimeUtils.todayIst());
		record.setHoursWorked(request.getHoursWorked() != null ? request.getHoursWorked() : new BigDecimal("8.00"));
		record.setWageAmount(request.getWageAmount());
		String status = normalizePaymentStatus(request.getPaymentStatus());
		record.setPaymentStatus(status);
		record.setPaidDate("PAID".equals(status)
				? (request.getPaidDate() != null ? request.getPaidDate() : DateTimeUtils.todayIst())
				: null);
		record.setNotes(trimOrNull(request.getNotes()));

		return toLabourDto(labourRecordRepository.save(record));
	}

	@Override
	@Transactional
	public LabourRecordDto markLabourPaid(Long farmerUserId, Long recordId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		LabourRecord record = labourRecordRepository.findByIdAndTenantIdAndFarmerId(recordId, tenantId, farmerUserId)
				.orElseThrow(() -> new ResourceNotFoundException("Labour record not found."));
		record.setPaymentStatus("PAID");
		if (record.getPaidDate() == null) {
			record.setPaidDate(DateTimeUtils.todayIst());
		}
		return toLabourDto(labourRecordRepository.save(record));
	}

	@Override
	@Transactional
	public void deleteLabourRecord(Long farmerUserId, Long recordId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		LabourRecord record = labourRecordRepository.findByIdAndTenantIdAndFarmerId(recordId, tenantId, farmerUserId)
				.orElseThrow(() -> new ResourceNotFoundException("Labour record not found."));
		labourRecordRepository.delete(record);
	}

	@Override
	@Transactional
	public InventoryItemDto addInventoryItem(Long farmerUserId, InventoryItemRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User farmer = loadFarmer(tenantId, farmerUserId);
		Farm farm = resolveOptionalFarm(request.getFarmId(), tenantId, farmerUserId);

		InventoryItem item = new InventoryItem();
		item.setTenantId(tenantId);
		item.setFarmer(farmer);
		item.setFarm(farm);
		item.setItemName(request.getItemName().trim());
		item.setCategory(request.getCategory().trim().toUpperCase(Locale.ROOT));
		item.setQuantity(request.getQuantity() != null ? request.getQuantity() : BigDecimal.ZERO);
		item.setUnit(request.getUnit().trim());
		item.setReorderThreshold(request.getReorderThreshold() != null ? request.getReorderThreshold() : BigDecimal.ZERO);
		item.setUnitCost(request.getUnitCost());
		item.setExpiryDate(request.getExpiryDate());

		return toInventoryDto(inventoryRepository.save(item), DateTimeUtils.todayIst());
	}

	@Override
	@Transactional
	public InventoryItemDto adjustInventoryQuantity(Long farmerUserId, Long itemId, BigDecimal delta) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		if (delta == null) {
			throw new BusinessValidationException("Adjustment quantity is required.");
		}
		InventoryItem item = inventoryRepository.findByIdAndTenantIdAndFarmerId(itemId, tenantId, farmerUserId)
				.orElseThrow(() -> new ResourceNotFoundException("Inventory item not found."));
		BigDecimal updated = item.getQuantity().add(delta);
		if (updated.signum() < 0) {
			throw new BusinessValidationException("Inventory quantity cannot drop below zero.");
		}
		item.setQuantity(updated);
		return toInventoryDto(inventoryRepository.save(item), DateTimeUtils.todayIst());
	}

	@Override
	@Transactional
	public void deleteInventoryItem(Long farmerUserId, Long itemId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		InventoryItem item = inventoryRepository.findByIdAndTenantIdAndFarmerId(itemId, tenantId, farmerUserId)
				.orElseThrow(() -> new ResourceNotFoundException("Inventory item not found."));
		inventoryRepository.delete(item);
	}

	@Override
	@Transactional
	public EquipmentItemDto addEquipmentItem(Long farmerUserId, EquipmentItemRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User farmer = loadFarmer(tenantId, farmerUserId);
		Farm farm = resolveOptionalFarm(request.getFarmId(), tenantId, farmerUserId);

		EquipmentItem eq = new EquipmentItem();
		eq.setTenantId(tenantId);
		eq.setFarmer(farmer);
		eq.setFarm(farm);
		eq.setName(request.getName().trim());
		eq.setEquipmentType(request.getEquipmentType().trim().toUpperCase(Locale.ROOT));
		eq.setPurchaseDate(request.getPurchaseDate());
		eq.setLastMaintenanceDate(request.getLastMaintenanceDate());
		eq.setNextMaintenanceDate(request.getNextMaintenanceDate());
		eq.setConditionStatus(normalizeConditionStatus(request.getConditionStatus()));
		eq.setMaintenanceNotes(trimOrNull(request.getMaintenanceNotes()));

		return toEquipmentDto(equipmentRepository.save(eq), DateTimeUtils.todayIst());
	}

	@Override
	@Transactional
	public EquipmentItemDto recordEquipmentMaintenance(
			Long farmerUserId, Long equipmentId, LocalDate nextMaintenanceDate, String conditionStatus, String notes) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		EquipmentItem eq = equipmentRepository.findByIdAndTenantIdAndFarmerId(equipmentId, tenantId, farmerUserId)
				.orElseThrow(() -> new ResourceNotFoundException("Equipment record not found."));
		LocalDate today = DateTimeUtils.todayIst();
		eq.setLastMaintenanceDate(today);
		eq.setNextMaintenanceDate(nextMaintenanceDate != null ? nextMaintenanceDate : today.plusMonths(3));
		if (StringUtils.hasText(conditionStatus)) {
			eq.setConditionStatus(normalizeConditionStatus(conditionStatus));
		} else {
			eq.setConditionStatus("GOOD");
		}
		if (StringUtils.hasText(notes)) {
			eq.setMaintenanceNotes(notes.trim());
		}
		return toEquipmentDto(equipmentRepository.save(eq), today);
	}

	@Override
	@Transactional
	public void deleteEquipmentItem(Long farmerUserId, Long equipmentId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		EquipmentItem eq = equipmentRepository.findByIdAndTenantIdAndFarmerId(equipmentId, tenantId, farmerUserId)
				.orElseThrow(() -> new ResourceNotFoundException("Equipment record not found."));
		equipmentRepository.delete(eq);
	}

	private User loadFarmer(Long tenantId, Long farmerUserId) {
		return userRepository.findByIdAndTenantId(farmerUserId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Farmer account not found in tenant."));
	}

	private Farm resolveOptionalFarm(Long farmId, Long tenantId, Long farmerUserId) {
		if (farmId == null) {
			return null;
		}
		return farmRepository.findByIdAndTenantIdAndFarmerId(farmId, tenantId, farmerUserId)
				.orElseThrow(() -> new ResourceNotFoundException("Selected farm was not found."));
	}

	private LabourRecordDto toLabourDto(LabourRecord r) {
		return new LabourRecordDto(
				r.getId(),
				r.getFarm() != null ? r.getFarm().getId() : null,
				r.getFarm() != null ? r.getFarm().getName() : "All Farms",
				r.getWorkerName(),
				r.getWorkerPhone(),
				r.getWorkType(),
				r.getWorkDate(),
				r.getHoursWorked(),
				r.getWageAmount(),
				r.getPaymentStatus(),
				r.getPaidDate(),
				r.getNotes()
		);
	}

	private InventoryItemDto toInventoryDto(InventoryItem i, LocalDate today) {
		boolean lowStock = i.getReorderThreshold() != null
				&& i.getQuantity().compareTo(i.getReorderThreshold()) <= 0;
		boolean expiringSoon = i.getExpiryDate() != null
				&& !i.getExpiryDate().isAfter(today.plusDays(30));
		return new InventoryItemDto(
				i.getId(),
				i.getFarm() != null ? i.getFarm().getId() : null,
				i.getFarm() != null ? i.getFarm().getName() : "All Farms",
				i.getItemName(),
				i.getCategory(),
				i.getQuantity(),
				i.getUnit(),
				i.getReorderThreshold(),
				i.getUnitCost(),
				i.getExpiryDate(),
				lowStock,
				expiringSoon
		);
	}

	private EquipmentItemDto toEquipmentDto(EquipmentItem e, LocalDate today) {
		boolean due = (e.getNextMaintenanceDate() != null && !e.getNextMaintenanceDate().isAfter(today.plusDays(7)))
				|| "NEEDS_REPAIR".equalsIgnoreCase(e.getConditionStatus());
		return new EquipmentItemDto(
				e.getId(),
				e.getFarm() != null ? e.getFarm().getId() : null,
				e.getFarm() != null ? e.getFarm().getName() : "All Farms",
				e.getName(),
				e.getEquipmentType(),
				e.getPurchaseDate(),
				e.getLastMaintenanceDate(),
				e.getNextMaintenanceDate(),
				e.getConditionStatus(),
				e.getMaintenanceNotes(),
				due
		);
	}

	private String normalizePaymentStatus(String status) {
		if (StringUtils.hasText(status) && "PAID".equalsIgnoreCase(status.trim())) {
			return "PAID";
		}
		return "PENDING";
	}

	private String normalizeConditionStatus(String status) {
		if (!StringUtils.hasText(status)) {
			return "GOOD";
		}
		String upper = status.trim().toUpperCase(Locale.ROOT);
		return switch (upper) {
			case "EXCELLENT", "GOOD", "FAIR", "NEEDS_REPAIR", "OUT_OF_SERVICE" -> upper;
			default -> "GOOD";
		};
	}

	private String trimOrNull(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
