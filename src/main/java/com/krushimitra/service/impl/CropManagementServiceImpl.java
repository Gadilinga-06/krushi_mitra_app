package com.krushimitra.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krushimitra.constants.RoleName;
import com.krushimitra.dto.CropActivityDto;
import com.krushimitra.dto.CropActivityRequest;
import com.krushimitra.dto.CropCatalogItemDto;
import com.krushimitra.dto.CropCycleCreateRequest;
import com.krushimitra.dto.CropCycleDetailDto;
import com.krushimitra.dto.CropCycleUpdateRequest;
import com.krushimitra.dto.FarmCropReportDto;
import com.krushimitra.entity.Crop;
import com.krushimitra.entity.CropActivity;
import com.krushimitra.entity.CropCycle;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmField;
import com.krushimitra.entity.FarmerExpense;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.CropActivityRepository;
import com.krushimitra.repository.CropCycleRepository;
import com.krushimitra.repository.CropRepository;
import com.krushimitra.repository.FarmFieldRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerExpenseRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.service.CropManagementService;
import com.krushimitra.utils.DateTimeUtils;

@Service
public class CropManagementServiceImpl implements CropManagementService {

	private static final Set<String> VALID_CYCLE_STATUSES = Set.of(
			"PLANNED", "GROWING", "HARVESTED", "FAILED", "CANCELLED");

	private final CropRepository cropRepository;
	private final CropCycleRepository cropCycleRepository;
	private final CropActivityRepository cropActivityRepository;
	private final FarmFieldRepository farmFieldRepository;
	private final FarmRepository farmRepository;
	private final FarmerExpenseRepository farmerExpenseRepository;
	private final UserRepository userRepository;
	private final TenantIsolationGuard tenantIsolationGuard;
	private final AuditLogService auditLogService;

	public CropManagementServiceImpl(
			CropRepository cropRepository,
			CropCycleRepository cropCycleRepository,
			CropActivityRepository cropActivityRepository,
			FarmFieldRepository farmFieldRepository,
			FarmRepository farmRepository,
			FarmerExpenseRepository farmerExpenseRepository,
			UserRepository userRepository,
			TenantIsolationGuard tenantIsolationGuard,
			AuditLogService auditLogService) {
		this.cropRepository = cropRepository;
		this.cropCycleRepository = cropCycleRepository;
		this.cropActivityRepository = cropActivityRepository;
		this.farmFieldRepository = farmFieldRepository;
		this.farmRepository = farmRepository;
		this.farmerExpenseRepository = farmerExpenseRepository;
		this.userRepository = userRepository;
		this.tenantIsolationGuard = tenantIsolationGuard;
		this.auditLogService = auditLogService;
	}

	@Override
	@Transactional(readOnly = true)
	public List<CropCatalogItemDto> getActiveCropCatalogue() {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return cropRepository.findAvailableCropsForTenant(tenantId).stream()
				.map(c -> new CropCatalogItemDto(
						c.getId(), c.getNameEn(), c.getNameKn(), c.getCategory(), c.getSeason(),
						c.getDurationDays(), c.getSuitableSoilTypes(), c.getWaterRequirement(),
						c.getMinTempCelsius(), c.getMaxTempCelsius(), c.getDescription(),
						c.getFertilizerGuidance(), c.getIrrigationGuidance(), c.getGuidanceSource()))
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<CropCycleDetailDto> getCropCyclesForFarmer(Long farmerId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return cropCycleRepository.findAllByTenantIdAndFarmerIdOrderBySowingDateDesc(tenantId, farmerId).stream()
				.map(cc -> toCycleDetail(cc, tenantId, farmerId))
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public CropCycleDetailDto getCropCycleDetails(Long farmerId, Long cycleId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		CropCycle cycle = cropCycleRepository.findByIdAndTenantIdAndFarmerId(cycleId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Crop cycle not found in your account."));
		return toCycleDetail(cycle, tenantId, farmerId);
	}

	@Override
	@Transactional
	public CropCycleDetailDto createCropCycle(Long farmerId, CropCycleCreateRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User farmer = userRepository.findByIdAndTenantId(farmerId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Farmer account not found."));

		FarmField field = farmFieldRepository.findByIdAndTenantIdAndFarmFarmerId(
				request.getFieldId(), tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Field not found in your farms."));
		if (field.isArchived() || field.getFarm().isArchived()) {
			throw new BusinessValidationException("Cannot start a crop cycle on an archived field or farm.");
		}

		Crop crop = cropRepository.findById(request.getCropId())
				.filter(c -> c.isActive() && (c.getTenantId() == null || c.getTenantId().equals(tenantId)))
				.orElseThrow(() -> new ResourceNotFoundException("Crop not found in active catalogue."));

		LocalDate expectedHarvest = request.getExpectedHarvestDate() != null
				? request.getExpectedHarvestDate()
				: request.getSowingDate().plusDays(crop.getDurationDays());

		if (expectedHarvest.isBefore(request.getSowingDate())) {
			throw new BusinessValidationException("Expected harvest date cannot be earlier than sowing date.");
		}

		CropCycle cycle = new CropCycle();
		cycle.setTenantId(tenantId);
		cycle.setFarmer(farmer);
		cycle.setField(field);
		cycle.setCrop(crop);
		cycle.setSeason(request.getSeason().trim());
		cycle.setSowingDate(request.getSowingDate());
		cycle.setExpectedHarvestDate(expectedHarvest);
		cycle.setSeedVariety(request.getSeedVariety());
		cycle.setSeedQuantity(request.getSeedQuantity());
		cycle.setSeedUnit(request.getSeedUnit() != null && !request.getSeedUnit().isBlank()
				? request.getSeedUnit().trim().toUpperCase() : "KG");
		cycle.setExpectedYieldQuintals(request.getExpectedYieldQuintals());
		cycle.setYieldUnit(request.getYieldUnit() != null && !request.getYieldUnit().isBlank()
				? request.getYieldUnit().trim().toUpperCase() : "QUINTAL");
		cycle.setNotes(request.getNotes());
		cycle.setStatus("GROWING");
		cycle = cropCycleRepository.save(cycle);

		auditLogService.log(tenantId, farmerId, RoleName.ROLE_FARMER.name(),
				"CROP_CYCLE_CREATED", "CropCycle", String.valueOf(cycle.getId()), null,
				"Started crop cycle for " + crop.getNameEn());
		return toCycleDetail(cycle, tenantId, farmerId);
	}

	@Override
	@Transactional
	public CropCycleDetailDto updateCropCycle(Long farmerId, Long cycleId, CropCycleUpdateRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		CropCycle cycle = cropCycleRepository.findByIdAndTenantIdAndFarmerId(cycleId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Crop cycle not found in your account."));

		String normalizedStatus = request.getStatus().trim().toUpperCase();
		if (!VALID_CYCLE_STATUSES.contains(normalizedStatus)) {
			throw new BusinessValidationException("Invalid crop cycle status.");
		}
		if (request.getExpectedHarvestDate() != null
				&& request.getExpectedHarvestDate().isBefore(cycle.getSowingDate())) {
			throw new BusinessValidationException("Expected harvest date cannot be earlier than sowing date.");
		}
		if (request.getActualHarvestDate() != null
				&& request.getActualHarvestDate().isBefore(cycle.getSowingDate())) {
			throw new BusinessValidationException("Actual harvest date cannot be earlier than sowing date.");
		}

		if (request.getExpectedHarvestDate() != null) {
			cycle.setExpectedHarvestDate(request.getExpectedHarvestDate());
		}
		cycle.setActualHarvestDate(request.getActualHarvestDate());
		cycle.setActualYieldQuintals(request.getActualYieldQuintals());
		if (request.getYieldUnit() != null && !request.getYieldUnit().isBlank()) {
			cycle.setYieldUnit(request.getYieldUnit().trim().toUpperCase());
		}
		cycle.setStatus(normalizedStatus);
		cycle.setNotes(request.getNotes());
		cycle = cropCycleRepository.save(cycle);

		return toCycleDetail(cycle, tenantId, farmerId);
	}

	@Override
	@Transactional
	public CropActivityDto addCropActivity(Long farmerId, Long cycleId, CropActivityRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		CropCycle cycle = cropCycleRepository.findByIdAndTenantIdAndFarmerId(cycleId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Crop cycle not found in your account."));

		if (request.getScheduledDate().isBefore(cycle.getSowingDate().minusDays(60))) {
			throw new BusinessValidationException("Activity date is too far before sowing date.");
		}

		CropActivity activity = new CropActivity();
		activity.setTenantId(tenantId);
		activity.setCropCycle(cycle);
		activity.setActivityType(request.getActivityType().trim().toUpperCase());
		activity.setTitle(request.getTitle().trim());
		activity.setDescription(request.getDescription());
		activity.setScheduledDate(request.getScheduledDate());
		activity.setQuantity(request.getQuantity());
		activity.setQuantityUnit(request.getQuantityUnit());
		activity.setCost(request.getCost());
		activity.setNotes(request.getNotes());
		activity.setReminderEnabled(request.isReminderEnabled());
		activity.setReminderSent(false);
		activity.setStatus("PENDING");
		activity = cropActivityRepository.save(activity);

		if (request.getCost() != null && request.getCost().compareTo(BigDecimal.ZERO) > 0) {
			FarmerExpense expense = new FarmerExpense();
			expense.setTenantId(tenantId);
			expense.setFarmer(cycle.getFarmer());
			expense.setFarm(cycle.getField().getFarm());
			expense.setCropCycle(cycle);
			expense.setEntryType("EXPENSE");
			expense.setCategory(activity.getActivityType());
			expense.setAmount(request.getCost());
			expense.setTransactionDate(request.getScheduledDate());
			expense.setDescription(activity.getTitle());
			expense.setPaymentMode("CASH");
			farmerExpenseRepository.save(expense);
		}

		return toActivityDto(activity);
	}

	@Override
	@Transactional
	public void markActivityCompleted(Long farmerId, Long activityId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		CropActivity activity = cropActivityRepository
				.findByIdAndTenantIdAndCropCycleFarmerId(activityId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Crop activity not found."));
		activity.setStatus("COMPLETED");
		activity.setCompletedDate(DateTimeUtils.todayIst());
		cropActivityRepository.save(activity);
	}

	@Override
	@Transactional
	public void deleteActivity(Long farmerId, Long activityId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		CropActivity activity = cropActivityRepository
				.findByIdAndTenantIdAndCropCycleFarmerId(activityId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Crop activity not found."));
		cropActivityRepository.delete(activity);
	}

	@Override
	@Transactional(readOnly = true)
	public FarmCropReportDto getFarmAndCropReports(Long farmerId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		List<Farm> farms = farmRepository.findAllByTenantIdAndFarmerIdOrderByArchivedAscCreatedAtDesc(tenantId, farmerId);
		List<CropCycle> cycles = cropCycleRepository.findAllByTenantIdAndFarmerIdOrderBySowingDateDesc(tenantId, farmerId);
		List<FarmerExpense> allEntries = farmerExpenseRepository.findAllByTenantIdAndFarmerIdOrderByTransactionDateDesc(
				tenantId, farmerId);

		BigDecimal totalExpenses = sumByType(allEntries, "EXPENSE");
		BigDecimal totalIncome = sumByType(allEntries, "INCOME");

		Map<Long, List<FarmerExpense>> byFarm = allEntries.stream()
				.filter(e -> e.getFarm() != null)
				.collect(Collectors.groupingBy(e -> e.getFarm().getId()));
		List<FarmCropReportDto.FarmFinanceRow> farmRows = farms.stream()
				.map(f -> {
					List<FarmerExpense> entries = byFarm.getOrDefault(f.getId(), List.of());
					BigDecimal exp = sumByType(entries, "EXPENSE");
					BigDecimal inc = sumByType(entries, "INCOME");
					return new FarmCropReportDto.FarmFinanceRow(f.getId(), f.getName(), exp, inc, inc.subtract(exp));
				})
				.toList();

		Map<Long, List<FarmerExpense>> byCycle = allEntries.stream()
				.filter(e -> e.getCropCycle() != null)
				.collect(Collectors.groupingBy(e -> e.getCropCycle().getId()));
		List<FarmCropReportDto.CropCycleReportRow> cycleRows = cycles.stream()
				.map(cc -> {
					List<FarmerExpense> entries = byCycle.getOrDefault(cc.getId(), List.of());
					BigDecimal exp = sumByType(entries, "EXPENSE");
					BigDecimal inc = sumByType(entries, "INCOME");
					return new FarmCropReportDto.CropCycleReportRow(
							cc.getId(), cc.getField().getFarm().getName(), cc.getField().getName(),
							cc.getCrop().getNameEn(), cc.getSeason(), cc.getSowingDate(),
							cc.getExpectedHarvestDate(), cc.getActualHarvestDate(),
							cc.getExpectedYieldQuintals(), cc.getActualYieldQuintals(), cc.getYieldUnit(),
							cc.getStatus(), exp, inc, inc.subtract(exp));
				})
				.toList();

		List<FarmCropReportDto.CropCycleReportRow> harvestHistory = cycleRows.stream()
				.filter(r -> "HARVESTED".equals(r.status()) || r.actualHarvestDate() != null)
				.toList();

		return new FarmCropReportDto(
				totalExpenses, totalIncome, totalIncome.subtract(totalExpenses),
				farmRows, cycleRows, harvestHistory);
	}

	private CropCycleDetailDto toCycleDetail(CropCycle cc, Long tenantId, Long farmerId) {
		List<CropActivityDto> activities = cropActivityRepository
				.findAllByTenantIdAndCropCycleIdOrderByScheduledDateAscCreatedAtAsc(tenantId, cc.getId())
				.stream()
				.map(this::toActivityDto)
				.toList();

		List<FarmerExpense> entries = farmerExpenseRepository
				.findAllByTenantIdAndFarmerIdAndCropCycleIdOrderByTransactionDateDesc(tenantId, farmerId, cc.getId());

		return new CropCycleDetailDto(
				cc.getId(), cc.getField().getFarm().getId(), cc.getField().getFarm().getName(),
				cc.getField().getId(), cc.getField().getName(),
				cc.getCrop().getId(), cc.getCrop().getNameEn(), cc.getCrop().getNameKn(),
				cc.getSeason(), cc.getSowingDate(), cc.getExpectedHarvestDate(), cc.getActualHarvestDate(),
				cc.getSeedVariety(), cc.getSeedQuantity(), cc.getSeedUnit(),
				cc.getExpectedYieldQuintals(), cc.getActualYieldQuintals(), cc.getYieldUnit(),
				cc.getStatus(), cc.getNotes(), activities,
				sumByType(entries, "EXPENSE"), sumByType(entries, "INCOME")
		);
	}

	private CropActivityDto toActivityDto(CropActivity a) {
		return new CropActivityDto(
				a.getId(), a.getActivityType(), a.getTitle(), a.getDescription(),
				a.getScheduledDate(), a.getCompletedDate(), a.getQuantity(),
				a.getQuantityUnit(), a.getCost(), a.getNotes(), a.getStatus(), a.isReminderEnabled());
	}

	private BigDecimal sumByType(List<FarmerExpense> list, String type) {
		return list.stream()
				.filter(e -> type.equalsIgnoreCase(e.getEntryType()))
				.map(FarmerExpense::getAmount)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
	}
}
