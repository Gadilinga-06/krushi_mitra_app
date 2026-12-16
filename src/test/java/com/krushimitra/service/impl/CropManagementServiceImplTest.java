package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.krushimitra.dto.CropActivityRequest;
import com.krushimitra.dto.CropCycleCreateRequest;
import com.krushimitra.entity.Crop;
import com.krushimitra.entity.CropActivity;
import com.krushimitra.entity.CropCycle;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmField;
import com.krushimitra.entity.FarmerExpense;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.CropActivityRepository;
import com.krushimitra.repository.CropCycleRepository;
import com.krushimitra.repository.CropRepository;
import com.krushimitra.repository.FarmFieldRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerExpenseRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;

@ExtendWith(MockitoExtension.class)
class CropManagementServiceImplTest {

	@Mock private CropRepository cropRepository;
	@Mock private CropCycleRepository cropCycleRepository;
	@Mock private CropActivityRepository cropActivityRepository;
	@Mock private FarmFieldRepository farmFieldRepository;
	@Mock private FarmRepository farmRepository;
	@Mock private FarmerExpenseRepository farmerExpenseRepository;
	@Mock private UserRepository userRepository;
	@Mock private AuditLogService auditLogService;

	private CropManagementServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new CropManagementServiceImpl(
				cropRepository, cropCycleRepository, cropActivityRepository,
				farmFieldRepository, farmRepository, farmerExpenseRepository,
				userRepository, new TenantIsolationGuard(), auditLogService
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void calculatesExpectedHarvestDateFromCropDurationAndRecordsActivityCost() {
		TenantContext.setTenantId(1L);
		User farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);

		Farm farm = new Farm();
		farm.setId(100L);
		farm.setName("Mandya Farm");
		farm.setArchived(false);

		FarmField field = new FarmField();
		field.setId(200L);
		field.setName("Plot 1");
		field.setFarm(farm);
		field.setArchived(false);

		Crop ragi = new Crop();
		ragi.setId(5L);
		ragi.setNameEn("Ragi");
		ragi.setDurationDays(115);
		ragi.setActive(true);

		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));
		when(farmFieldRepository.findByIdAndTenantIdAndFarmFarmerId(200L, 1L, 10L)).thenReturn(Optional.of(field));
		when(cropRepository.findById(5L)).thenReturn(Optional.of(ragi));
		when(cropCycleRepository.save(any(CropCycle.class))).thenAnswer(inv -> {
			CropCycle cc = inv.getArgument(0);
			cc.setId(300L);
			return cc;
		});
		when(cropActivityRepository.findAllByTenantIdAndCropCycleIdOrderByScheduledDateAscCreatedAtAsc(1L, 300L))
				.thenReturn(List.of());
		when(farmerExpenseRepository.findAllByTenantIdAndFarmerIdAndCropCycleIdOrderByTransactionDateDesc(1L, 10L, 300L))
				.thenReturn(List.of());

		LocalDate sowing = LocalDate.of(2026, 6, 1);
		CropCycleCreateRequest req = new CropCycleCreateRequest();
		req.setFieldId(200L);
		req.setCropId(5L);
		req.setSeason("Kharif");
		req.setSowingDate(sowing);

		var cycleDto = service.createCropCycle(10L, req);
		assertEquals(sowing.plusDays(115), cycleDto.expectedHarvestDate());

		CropCycle savedCycle = new CropCycle();
		savedCycle.setId(300L);
		savedCycle.setTenantId(1L);
		savedCycle.setFarmer(farmer);
		savedCycle.setField(field);
		savedCycle.setCrop(ragi);
		savedCycle.setSowingDate(sowing);
		when(cropCycleRepository.findByIdAndTenantIdAndFarmerId(300L, 1L, 10L)).thenReturn(Optional.of(savedCycle));
		when(cropActivityRepository.save(any(CropActivity.class))).thenAnswer(inv -> {
			CropActivity act = inv.getArgument(0);
			act.setId(400L);
			return act;
		});

		CropActivityRequest actReq = new CropActivityRequest();
		actReq.setActivityType("FERTILIZER");
		actReq.setTitle("Basal DAP");
		actReq.setScheduledDate(sowing.plusDays(10));
		actReq.setCost(new BigDecimal("1850"));

		var actDto = service.addCropActivity(10L, 300L, actReq);
		assertEquals("FERTILIZER", actDto.activityType());
		verify(farmerExpenseRepository).save(any(FarmerExpense.class));
	}

	@Test
	void rejectsHarvestBeforeSowingAndBlocksUnauthorizedFieldAccess() {
		TenantContext.setTenantId(1L);
		User farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);

		Farm farm = new Farm();
		farm.setArchived(false);
		FarmField field = new FarmField();
		field.setFarm(farm);
		field.setArchived(false);
		Crop crop = new Crop();
		crop.setDurationDays(90);
		crop.setActive(true);

		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));
		when(farmFieldRepository.findByIdAndTenantIdAndFarmFarmerId(200L, 1L, 10L)).thenReturn(Optional.of(field));
		when(cropRepository.findById(5L)).thenReturn(Optional.of(crop));

		CropCycleCreateRequest invalidDates = new CropCycleCreateRequest();
		invalidDates.setFieldId(200L);
		invalidDates.setCropId(5L);
		invalidDates.setSowingDate(LocalDate.of(2026, 7, 10));
		invalidDates.setExpectedHarvestDate(LocalDate.of(2026, 7, 1));
		assertThrows(BusinessValidationException.class, () -> service.createCropCycle(10L, invalidDates));

		when(farmFieldRepository.findByIdAndTenantIdAndFarmFarmerId(999L, 1L, 10L)).thenReturn(Optional.empty());
		CropCycleCreateRequest idorReq = new CropCycleCreateRequest();
		idorReq.setFieldId(999L);
		idorReq.setCropId(5L);
		idorReq.setSowingDate(LocalDate.of(2026, 7, 10));
		assertThrows(ResourceNotFoundException.class, () -> service.createCropCycle(10L, idorReq));
	}
}
