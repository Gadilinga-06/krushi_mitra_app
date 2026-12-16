package com.krushimitra.service.impl;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krushimitra.constants.RoleName;
import com.krushimitra.dto.FarmCreateRequest;
import com.krushimitra.dto.FarmDetailDto;
import com.krushimitra.dto.FarmSummaryDto;
import com.krushimitra.dto.FieldDetailDto;
import com.krushimitra.dto.FieldRequest;
import com.krushimitra.entity.CropCycle;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmField;
import com.krushimitra.entity.FarmerExpense;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.CropCycleRepository;
import com.krushimitra.repository.FarmFieldRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerExpenseRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.service.FarmManagementService;
import com.krushimitra.service.TenantSubscriptionService;

@Service
public class FarmManagementServiceImpl implements FarmManagementService {

	private static final Set<String> VALID_AREA_UNITS = Set.of("ACRE", "HECTARE", "GUNTA");

	private final FarmRepository farmRepository;
	private final FarmFieldRepository farmFieldRepository;
	private final CropCycleRepository cropCycleRepository;
	private final FarmerExpenseRepository farmerExpenseRepository;
	private final UserRepository userRepository;
	private final TenantIsolationGuard tenantIsolationGuard;
	private final AuditLogService auditLogService;
	private final TenantSubscriptionService tenantSubscriptionService;

	public FarmManagementServiceImpl(
			FarmRepository farmRepository,
			FarmFieldRepository farmFieldRepository,
			CropCycleRepository cropCycleRepository,
			FarmerExpenseRepository farmerExpenseRepository,
			UserRepository userRepository,
			TenantIsolationGuard tenantIsolationGuard,
			AuditLogService auditLogService) {
		this(farmRepository, farmFieldRepository, cropCycleRepository,
				farmerExpenseRepository, userRepository, tenantIsolationGuard, auditLogService, null);
	}

	@Autowired
	public FarmManagementServiceImpl(
			FarmRepository farmRepository,
			FarmFieldRepository farmFieldRepository,
			CropCycleRepository cropCycleRepository,
			FarmerExpenseRepository farmerExpenseRepository,
			UserRepository userRepository,
			TenantIsolationGuard tenantIsolationGuard,
			AuditLogService auditLogService,
			TenantSubscriptionService tenantSubscriptionService) {
		this.farmRepository = farmRepository;
		this.farmFieldRepository = farmFieldRepository;
		this.cropCycleRepository = cropCycleRepository;
		this.farmerExpenseRepository = farmerExpenseRepository;
		this.userRepository = userRepository;
		this.tenantIsolationGuard = tenantIsolationGuard;
		this.auditLogService = auditLogService;
		this.tenantSubscriptionService = tenantSubscriptionService;
	}

	@Override
	@Transactional(readOnly = true)
	public List<FarmSummaryDto> getFarmerFarms(Long farmerId, boolean includeArchived) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		List<Farm> farms = includeArchived
				? farmRepository.findAllByTenantIdAndFarmerIdOrderByArchivedAscCreatedAtDesc(tenantId, farmerId)
				: farmRepository.findAllByTenantIdAndFarmerIdAndArchivedFalseOrderByCreatedAtDesc(tenantId, farmerId);

		return farms.stream()
				.map(f -> toFarmSummary(f, farmFieldRepository
						.findAllByTenantIdAndFarmIdAndArchivedFalseOrderByNameAsc(tenantId, f.getId()).size()))
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public FarmDetailDto getFarmDetails(Long farmerId, Long farmId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		Farm farm = farmRepository.findByIdAndTenantIdAndFarmerId(farmId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Farm not found in your account."));

		List<FarmField> fields = farmFieldRepository.findAllByTenantIdAndFarmIdOrderByArchivedAscNameAsc(tenantId, farmId);
		List<FieldDetailDto> fieldDtos = fields.stream()
				.map(fl -> toFieldDetail(fl, tenantId))
				.toList();

		List<FarmerExpense> expenses = farmerExpenseRepository
				.findAllByTenantIdAndFarmerIdAndFarmIdOrderByTransactionDateDesc(tenantId, farmerId, farmId);
		BigDecimal totalExpenses = sumByType(expenses, "EXPENSE");
		BigDecimal totalIncome = sumByType(expenses, "INCOME");

		long activeFields = fields.stream().filter(f -> !f.isArchived()).count();
		return new FarmDetailDto(toFarmSummary(farm, activeFields), fieldDtos, totalExpenses, totalIncome);
	}

	@Override
	@Transactional
	public FarmSummaryDto createFarm(Long farmerId, FarmCreateRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		if (tenantSubscriptionService != null) {
			tenantSubscriptionService.assertCanCreateFarm(tenantId, farmerId);
		}
		User farmer = userRepository.findByIdAndTenantId(farmerId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Farmer account not found."));

		Farm farm = new Farm();
		farm.setTenantId(tenantId);
		farm.setFarmer(farmer);
		applyFarmFields(farm, request);
		farm.setArchived(false);
		farm = farmRepository.save(farm);

		FarmField initialField = new FarmField();
		initialField.setTenantId(tenantId);
		initialField.setFarm(farm);
		initialField.setName(request.getInitialFieldName() != null && !request.getInitialFieldName().isBlank()
				? request.getInitialFieldName().trim()
				: "Main Field");
		initialField.setAreaAcres(request.getTotalAreaAcres());
		initialField.setAreaUnit(normalizeAreaUnit(request.getAreaUnit()));
		initialField.setSoilType(request.getSoilType() != null && !request.getSoilType().isBlank()
				? request.getSoilType().trim()
				: "Red Loam");
		initialField.setIrrigationType(request.getIrrigationType());
		initialField.setArchived(false);
		farmFieldRepository.save(initialField);

		auditLogService.log(tenantId, farmerId, RoleName.ROLE_FARMER.name(),
				"FARM_CREATED", "Farm", String.valueOf(farm.getId()), null, "Created farm " + farm.getName());
		return toFarmSummary(farm, 1L);
	}

	@Override
	@Transactional
	public FarmSummaryDto updateFarm(Long farmerId, Long farmId, FarmCreateRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		Farm farm = farmRepository.findByIdAndTenantIdAndFarmerId(farmId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Farm not found in your account."));
		applyFarmFields(farm, request);
		farm = farmRepository.save(farm);

		auditLogService.log(tenantId, farmerId, RoleName.ROLE_FARMER.name(),
				"FARM_UPDATED", "Farm", String.valueOf(farm.getId()), null, "Updated farm " + farm.getName());
		long activeFields = farmFieldRepository
				.findAllByTenantIdAndFarmIdAndArchivedFalseOrderByNameAsc(tenantId, farmId).size();
		return toFarmSummary(farm, activeFields);
	}

	@Override
	@Transactional
	public void archiveFarm(Long farmerId, Long farmId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		Farm farm = farmRepository.findByIdAndTenantIdAndFarmerId(farmId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Farm not found in your account."));
		farm.setArchived(true);
		farmRepository.save(farm);

		List<FarmField> fields = farmFieldRepository.findAllByTenantIdAndFarmIdAndArchivedFalseOrderByNameAsc(
				tenantId, farmId);
		for (FarmField field : fields) {
			field.setArchived(true);
		}
		farmFieldRepository.saveAll(fields);

		auditLogService.log(tenantId, farmerId, RoleName.ROLE_FARMER.name(),
				"FARM_ARCHIVED", "Farm", String.valueOf(farm.getId()), null, "Archived farm " + farm.getName());
	}

	@Override
	@Transactional
	public FieldDetailDto createField(Long farmerId, Long farmId, FieldRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		Farm farm = farmRepository.findByIdAndTenantIdAndFarmerId(farmId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Farm not found in your account."));
		if (farm.isArchived()) {
			throw new BusinessValidationException("Cannot add a field to an archived farm.");
		}

		FarmField field = new FarmField();
		field.setTenantId(tenantId);
		field.setFarm(farm);
		applyFieldAttributes(field, request);
		field.setArchived(false);
		field = farmFieldRepository.save(field);

		return toFieldDetail(field, tenantId);
	}

	@Override
	@Transactional
	public FieldDetailDto updateField(Long farmerId, Long fieldId, FieldRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		FarmField field = farmFieldRepository.findByIdAndTenantIdAndFarmFarmerId(fieldId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Field not found in your farms."));
		applyFieldAttributes(field, request);
		field = farmFieldRepository.save(field);
		return toFieldDetail(field, tenantId);
	}

	@Override
	@Transactional
	public void archiveField(Long farmerId, Long fieldId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		FarmField field = farmFieldRepository.findByIdAndTenantIdAndFarmFarmerId(fieldId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Field not found in your farms."));
		field.setArchived(true);
		farmFieldRepository.save(field);
	}

	private void applyFarmFields(Farm farm, FarmCreateRequest request) {
		farm.setName(request.getName().trim());
		farm.setAddressLine(request.getAddressLine());
		farm.setVillage(request.getVillage());
		farm.setTaluk(request.getTaluk());
		farm.setDistrict(request.getDistrict().trim());
		farm.setState(request.getState().trim());
		farm.setPincode(request.getPincode());
		farm.setLatitude(request.getLatitude());
		farm.setLongitude(request.getLongitude());
		farm.setTotalAreaAcres(request.getTotalAreaAcres());
		farm.setAreaUnit(normalizeAreaUnit(request.getAreaUnit()));
		farm.setSoilType(request.getSoilType());
		farm.setOwnershipType(request.getOwnershipType());
		farm.setWaterSource(request.getWaterSource() != null && !request.getWaterSource().isBlank()
				? request.getWaterSource()
				: request.getIrrigationType());
	}

	private void applyFieldAttributes(FarmField field, FieldRequest request) {
		field.setName(request.getName().trim());
		field.setSurveyNumber(request.getSurveyNumber());
		field.setAreaAcres(request.getAreaAcres());
		field.setAreaUnit(normalizeAreaUnit(request.getAreaUnit()));
		field.setSoilType(request.getSoilType().trim());
		field.setSoilPh(request.getSoilPh());
		field.setIrrigationType(request.getIrrigationType());
		field.setWaterAvailability(request.getWaterAvailability());
		field.setNotes(request.getNotes());
	}

	private String normalizeAreaUnit(String rawUnit) {
		String unit = rawUnit == null ? "ACRE" : rawUnit.trim().toUpperCase();
		if (!VALID_AREA_UNITS.contains(unit)) {
			throw new BusinessValidationException("Area unit must be ACRE, HECTARE, or GUNTA.");
		}
		return unit;
	}

	private FarmSummaryDto toFarmSummary(Farm farm, long fieldCount) {
		return new FarmSummaryDto(
				farm.getId(), farm.getName(), farm.getAddressLine(), farm.getVillage(), farm.getTaluk(),
				farm.getDistrict(), farm.getState(), farm.getPincode(), farm.getLatitude(), farm.getLongitude(),
				farm.getTotalAreaAcres(), farm.getAreaUnit(), farm.getSoilType(),
				farm.getOwnershipType(), farm.getWaterSource(), farm.isArchived(), fieldCount
		);
	}

	private FieldDetailDto toFieldDetail(FarmField field, Long tenantId) {
		List<CropCycle> cycles = cropCycleRepository.findAllByTenantIdAndFieldIdOrderBySowingDateDesc(
				tenantId, field.getId());
		String currentCrop = cycles.stream()
				.filter(c -> "GROWING".equals(c.getStatus()) || "PLANNED".equals(c.getStatus()))
				.map(c -> c.getCrop().getNameEn())
				.findFirst()
				.orElse(null);
		List<String> previousCrops = cycles.stream()
				.filter(c -> !"GROWING".equals(c.getStatus()) && !"PLANNED".equals(c.getStatus()))
				.map(c -> c.getCrop().getNameEn() + " (" + c.getSeason() + " " + c.getSowingDate().getYear() + ")")
				.toList();

		return new FieldDetailDto(
				field.getId(), field.getFarm().getId(), field.getName(), field.getSurveyNumber(),
				field.getAreaAcres(), field.getAreaUnit(), field.getSoilType(), field.getSoilPh(),
				field.getIrrigationType(), field.getWaterAvailability(), field.getNotes(),
				field.isArchived(), currentCrop, previousCrops
		);
	}

	private BigDecimal sumByType(List<FarmerExpense> list, String type) {
		return list.stream()
				.filter(e -> type.equalsIgnoreCase(e.getEntryType()))
				.map(FarmerExpense::getAmount)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
	}
}
