package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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

import com.krushimitra.dto.EquipmentItemRequest;
import com.krushimitra.dto.InventoryItemRequest;
import com.krushimitra.dto.LabourRecordRequest;
import com.krushimitra.entity.EquipmentItem;
import com.krushimitra.entity.InventoryItem;
import com.krushimitra.entity.LabourRecord;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.EquipmentRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.InventoryRepository;
import com.krushimitra.repository.LabourRecordRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.utils.DateTimeUtils;

@ExtendWith(MockitoExtension.class)
class FarmOperationsServiceImplTest {

	@Mock private LabourRecordRepository labourRecordRepository;
	@Mock private InventoryRepository inventoryRepository;
	@Mock private EquipmentRepository equipmentRepository;
	@Mock private UserRepository userRepository;
	@Mock private FarmRepository farmRepository;

	private FarmOperationsServiceImpl service;
	private User farmer;

	@BeforeEach
	void setUp() {
		TenantContext.setTenantId(1L);
		service = new FarmOperationsServiceImpl(
				labourRecordRepository,
				inventoryRepository,
				equipmentRepository,
				userRepository,
				farmRepository,
				new TenantIsolationGuard());

		farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);
		farmer.setFullName("Ramesh");
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void summaryAggregatesPendingPaidWagesLowStockAndMaintenanceDue() {
		LabourRecord pending = new LabourRecord();
		pending.setId(1L);
		pending.setWorkerName("Kiran");
		pending.setWorkType("Weeding");
		pending.setWorkDate(DateTimeUtils.todayIst());
		pending.setHoursWorked(new BigDecimal("8.00"));
		pending.setWageAmount(new BigDecimal("600.00"));
		pending.setPaymentStatus("PENDING");

		LabourRecord paid = new LabourRecord();
		paid.setId(2L);
		paid.setWorkerName("Lakshmi");
		paid.setWorkType("Transplanting");
		paid.setWorkDate(DateTimeUtils.todayIst().minusDays(1));
		paid.setHoursWorked(new BigDecimal("8.00"));
		paid.setWageAmount(new BigDecimal("750.00"));
		paid.setPaymentStatus("PAID");
		paid.setPaidDate(DateTimeUtils.todayIst());

		InventoryItem lowItem = new InventoryItem();
		lowItem.setId(3L);
		lowItem.setItemName("Byadgi Chilli Seeds");
		lowItem.setCategory("SEEDS");
		lowItem.setQuantity(new BigDecimal("2.00"));
		lowItem.setReorderThreshold(new BigDecimal("5.00"));
		lowItem.setUnit("Kg");
		lowItem.setExpiryDate(DateTimeUtils.todayIst().plusDays(15));

		EquipmentItem eq = new EquipmentItem();
		eq.setId(4L);
		eq.setName("Knapsack Sprayer");
		eq.setEquipmentType("SPRAYER");
		eq.setConditionStatus("NEEDS_REPAIR");
		eq.setNextMaintenanceDate(DateTimeUtils.todayIst().plusDays(2));

		when(labourRecordRepository.findAllByTenantIdAndFarmerIdOrderByWorkDateDescIdDesc(1L, 10L))
				.thenReturn(List.of(pending, paid));
		when(inventoryRepository.findAllByTenantIdAndFarmerIdOrderByItemNameAscIdDesc(1L, 10L))
				.thenReturn(List.of(lowItem));
		when(equipmentRepository.findAllByTenantIdAndFarmerIdOrderByNextMaintenanceDateAscNameAsc(1L, 10L))
				.thenReturn(List.of(eq));

		var summary = service.getOperationsSummary(10L);
		assertEquals(new BigDecimal("600.00"), summary.pendingWagesTotal());
		assertEquals(new BigDecimal("750.00"), summary.paidWagesTotal());
		assertEquals(1, summary.lowStockCount());
		assertEquals(1, summary.maintenanceDueCount());
		assertTrue(summary.inventoryItems().get(0).lowStock());
		assertTrue(summary.inventoryItems().get(0).expiringSoon());
		assertTrue(summary.equipmentItems().get(0).maintenanceDue());
	}

	@Test
	void addAndAdjustOperationsRejectNegativeInventoryAndCrossFarmerAccess() {
		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));
		when(labourRecordRepository.save(any(LabourRecord.class))).thenAnswer(inv -> {
			LabourRecord r = inv.getArgument(0);
			r.setId(55L);
			return r;
		});
		LabourRecordRequest req = new LabourRecordRequest();
		req.setWorkerName("Manjunath");
		req.setWorkType("Harvesting");
		req.setWageAmount(new BigDecimal("850.00"));
		var saved = service.addLabourRecord(10L, req);
		assertEquals(55L, saved.id());
		assertEquals("PENDING", saved.paymentStatus());

		InventoryItem item = new InventoryItem();
		item.setId(77L);
		item.setItemName("Urea");
		item.setCategory("FERTILIZER");
		item.setQuantity(new BigDecimal("10.00"));
		item.setUnit("Kg");
		when(inventoryRepository.findByIdAndTenantIdAndFarmerId(77L, 1L, 10L)).thenReturn(Optional.of(item));
		when(inventoryRepository.save(any(InventoryItem.class))).thenAnswer(inv -> inv.getArgument(0));

		assertThrows(BusinessValidationException.class,
				() -> service.adjustInventoryQuantity(10L, 77L, new BigDecimal("-12.00")));
		var adjusted = service.adjustInventoryQuantity(10L, 77L, new BigDecimal("-4.00"));
		assertEquals(new BigDecimal("6.00"), adjusted.quantity());

		when(equipmentRepository.findByIdAndTenantIdAndFarmerId(99L, 1L, 10L)).thenReturn(Optional.empty());
		assertThrows(ResourceNotFoundException.class,
				() -> service.recordEquipmentMaintenance(10L, 99L, LocalDate.now(), "GOOD", "Checked"));
	}

	@Test
	void addInventoryAndEquipmentPersistUnderTenant() {
		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));
		when(inventoryRepository.save(any(InventoryItem.class))).thenAnswer(inv -> {
			InventoryItem i = inv.getArgument(0);
			i.setId(88L);
			return i;
		});
		when(equipmentRepository.save(any(EquipmentItem.class))).thenAnswer(inv -> {
			EquipmentItem e = inv.getArgument(0);
			e.setId(89L);
			return e;
		});

		InventoryItemRequest invReq = new InventoryItemRequest();
		invReq.setItemName("NPK 19:19:19");
		invReq.setCategory("fertilizer");
		invReq.setQuantity(new BigDecimal("25.00"));
		invReq.setUnit("Kg");
		var invDto = service.addInventoryItem(10L, invReq);
		assertEquals("FERTILIZER", invDto.category());

		EquipmentItemRequest eqReq = new EquipmentItemRequest();
		eqReq.setName("Drip Booster Pump");
		eqReq.setEquipmentType("pump_set");
		var eqDto = service.addEquipmentItem(10L, eqReq);
		assertEquals("PUMP_SET", eqDto.equipmentType());
	}
}
