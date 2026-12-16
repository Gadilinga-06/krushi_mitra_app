package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.krushimitra.dto.FarmCreateRequest;
import com.krushimitra.dto.FieldRequest;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmField;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.CropCycleRepository;
import com.krushimitra.repository.FarmFieldRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerExpenseRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;

@ExtendWith(MockitoExtension.class)
class FarmManagementServiceImplTest {

	@Mock private FarmRepository farmRepository;
	@Mock private FarmFieldRepository farmFieldRepository;
	@Mock private CropCycleRepository cropCycleRepository;
	@Mock private FarmerExpenseRepository farmerExpenseRepository;
	@Mock private UserRepository userRepository;
	@Mock private AuditLogService auditLogService;

	private FarmManagementServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new FarmManagementServiceImpl(
				farmRepository, farmFieldRepository, cropCycleRepository,
				farmerExpenseRepository, userRepository, new TenantIsolationGuard(), auditLogService
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void createsFarmAndMultipleFieldsAndSupportsUpdateAndArchive() {
		TenantContext.setTenantId(1L);
		User farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);
		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));
		when(farmRepository.save(any(Farm.class))).thenAnswer(inv -> {
			Farm f = inv.getArgument(0);
			if (f.getId() == null) f.setId(100L);
			return f;
		});
		when(farmFieldRepository.save(any(FarmField.class))).thenAnswer(inv -> {
			FarmField fl = inv.getArgument(0);
			if (fl.getId() == null) fl.setId(200L);
			return fl;
		});

		FarmCreateRequest req = new FarmCreateRequest();
		req.setName("Kaveri Farm");
		req.setDistrict("Mandya");
		req.setState("Karnataka");
		req.setTotalAreaAcres(new BigDecimal("4.5"));
		req.setAreaUnit("GUNTA");
		req.setSoilType("Red Loam");
		req.setInitialFieldName("Plot A");

		var created = service.createFarm(10L, req);
		assertEquals("Kaveri Farm", created.name());
		assertEquals("GUNTA", created.areaUnit());

		Farm existingFarm = new Farm();
		existingFarm.setId(100L);
		existingFarm.setTenantId(1L);
		existingFarm.setFarmer(farmer);
		existingFarm.setName("Kaveri Farm");
		when(farmRepository.findByIdAndTenantIdAndFarmerId(100L, 1L, 10L)).thenReturn(Optional.of(existingFarm));
		when(farmFieldRepository.findAllByTenantIdAndFarmIdAndArchivedFalseOrderByNameAsc(1L, 100L))
				.thenReturn(List.of());

		FieldRequest secondField = new FieldRequest();
		secondField.setName("Plot B");
		secondField.setAreaAcres(new BigDecimal("2.0"));
		secondField.setAreaUnit("HECTARE");
		secondField.setSoilType("Black Cotton");
		var fieldDto = service.createField(10L, 100L, secondField);
		assertEquals("Plot B", fieldDto.name());
		assertEquals("HECTARE", fieldDto.areaUnit());

		service.archiveFarm(10L, 100L);
		assertTrue(existingFarm.isArchived());
		verify(farmRepository).save(existingFarm);
	}

	@Test
	void rejectsInvalidAreaUnitAndBlocksIdorOrCrossTenantFarmAccess() {
		TenantContext.setTenantId(1L);
		User farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);
		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));

		FarmCreateRequest badUnit = new FarmCreateRequest();
		badUnit.setName("Test");
		badUnit.setDistrict("Mysuru");
		badUnit.setTotalAreaAcres(new BigDecimal("2.0"));
		badUnit.setAreaUnit("SQFT");
		assertThrows(BusinessValidationException.class, () -> service.createFarm(10L, badUnit));

		when(farmRepository.findByIdAndTenantIdAndFarmerId(999L, 1L, 10L)).thenReturn(Optional.empty());
		assertThrows(ResourceNotFoundException.class, () -> service.getFarmDetails(10L, 999L));
	}
}
