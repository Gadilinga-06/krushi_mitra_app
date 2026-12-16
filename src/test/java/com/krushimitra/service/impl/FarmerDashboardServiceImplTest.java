package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

import com.krushimitra.dto.CropCycleCreateRequest;
import com.krushimitra.dto.FarmerDashboardDto;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.AdvisorArticleRepository;
import com.krushimitra.repository.AdvisorQueryRepository;
import com.krushimitra.repository.AgriculturalAnnouncementRepository;
import com.krushimitra.repository.CropActivityRepository;
import com.krushimitra.repository.CropCycleRepository;
import com.krushimitra.repository.CropRepository;
import com.krushimitra.repository.DiseaseRecordRepository;
import com.krushimitra.repository.FarmFieldRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerExpenseRepository;
import com.krushimitra.repository.FarmerProfileRepository;
import com.krushimitra.repository.GovernmentSchemeRepository;
import com.krushimitra.repository.MarketPriceRepository;
import com.krushimitra.repository.NotificationRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.repository.WeatherRecordRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.service.CropManagementService;
import com.krushimitra.service.FarmManagementService;

@ExtendWith(MockitoExtension.class)
class FarmerDashboardServiceImplTest {

	@Mock private UserRepository userRepository;
	@Mock private FarmerProfileRepository farmerProfileRepository;
	@Mock private FarmRepository farmRepository;
	@Mock private FarmFieldRepository farmFieldRepository;
	@Mock private CropRepository cropRepository;
	@Mock private CropCycleRepository cropCycleRepository;
	@Mock private CropActivityRepository cropActivityRepository;
	@Mock private WeatherRecordRepository weatherRecordRepository;
	@Mock private MarketPriceRepository marketPriceRepository;
	@Mock private DiseaseRecordRepository diseaseRecordRepository;
	@Mock private FarmerExpenseRepository farmerExpenseRepository;
	@Mock private GovernmentSchemeRepository governmentSchemeRepository;
	@Mock private AgriculturalAnnouncementRepository announcementRepository;
	@Mock private NotificationRepository notificationRepository;
	@Mock private AdvisorQueryRepository advisorQueryRepository;
	@Mock private AdvisorArticleRepository advisorArticleRepository;
	@Mock private AuditLogService auditLogService;
	@Mock private FarmManagementService farmManagementService;
	@Mock private CropManagementService cropManagementService;

	private FarmerDashboardServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new FarmerDashboardServiceImpl(
				userRepository, farmerProfileRepository, farmRepository, farmFieldRepository,
				cropRepository, cropCycleRepository, cropActivityRepository, weatherRecordRepository,
				marketPriceRepository, diseaseRecordRepository, farmerExpenseRepository,
				governmentSchemeRepository, announcementRepository, notificationRepository,
				advisorQueryRepository, advisorArticleRepository, new TenantIsolationGuard(),
				auditLogService, farmManagementService, cropManagementService
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void calculatesProfitLossAndDoesNotFabricateWeatherOrMarketPrices() {
		TenantContext.setTenantId(1L);
		User farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);
		farmer.setFullName("Siddappa Gowda");
		farmer.setPreferredLanguage("kn");

		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));
		when(farmerProfileRepository.findByUserIdAndTenantId(10L, 1L)).thenReturn(Optional.empty());
		when(farmerExpenseRepository.sumByTenantAndFarmerAndEntryType(1L, 10L, "EXPENSE"))
				.thenReturn(new BigDecimal("12500.00"));
		when(farmerExpenseRepository.sumByTenantAndFarmerAndEntryType(1L, 10L, "INCOME"))
				.thenReturn(new BigDecimal("35000.00"));
		when(weatherRecordRepository.findTopByOrderByRecordedAtDesc()).thenReturn(Optional.empty());
		when(marketPriceRepository.findByMarketLocationStateIgnoreCaseOrderByPriceDateDescSourceUpdatedAtDesc(
				eq("Karnataka"), any())).thenReturn(List.of());
		when(marketPriceRepository.findAllByOrderByPriceDateDescSourceUpdatedAtDesc(any())).thenReturn(List.of());

		FarmerDashboardDto dto = service.getDashboard(10L);

		assertEquals("SG", dto.initials());
		assertEquals(new BigDecimal("22500.00"), dto.netProfitLoss());
		assertNull(dto.weather());
		assertTrue(dto.marketPrices().isEmpty());
	}

	@Test
	void delegatesCropCycleCreationToCropManagementService() {
		CropCycleCreateRequest req = new CropCycleCreateRequest();
		req.setFieldId(1L);
		req.setCropId(2L);
		req.setSowingDate(LocalDate.now());

		service.addCropCycle(10L, req);
		verify(cropManagementService).createCropCycle(10L, req);
	}
}
