package com.krushimitra.scheduler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.NotificationCategory;
import com.krushimitra.constants.NotificationPriority;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.entity.Commodity;
import com.krushimitra.entity.Crop;
import com.krushimitra.entity.CropCycle;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmerExpense;
import com.krushimitra.entity.FarmerProfile;
import com.krushimitra.entity.MarketLocation;
import com.krushimitra.entity.MarketPrice;
import com.krushimitra.entity.MarketPriceAlert;
import com.krushimitra.entity.Notification;
import com.krushimitra.entity.User;
import com.krushimitra.entity.WeatherRecord;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.repository.CropCycleRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerExpenseRepository;
import com.krushimitra.repository.FarmerProfileRepository;
import com.krushimitra.repository.MarketPriceAlertRepository;
import com.krushimitra.repository.MarketPriceRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.repository.WeatherRecordRepository;
import com.krushimitra.service.NotificationDispatchService;
import com.krushimitra.utils.DateTimeUtils;

@ExtendWith(MockitoExtension.class)
class SmartAlertSchedulerTest {

	@Mock private MarketPriceAlertRepository priceAlertRepository;
	@Mock private MarketPriceRepository marketPriceRepository;
	@Mock private WeatherRecordRepository weatherRecordRepository;
	@Mock private FarmerProfileRepository farmerProfileRepository;
	@Mock private FarmRepository farmRepository;
	@Mock private CropCycleRepository cropCycleRepository;
	@Mock private FarmerExpenseRepository expenseRepository;
	@Mock private UserRepository userRepository;
	@Mock private NotificationDispatchService dispatchService;

	private SmartAlertScheduler scheduler;

	@BeforeEach
	void setUp() {
		scheduler = new SmartAlertScheduler(
				priceAlertRepository, marketPriceRepository, weatherRecordRepository,
				farmerProfileRepository, farmRepository, cropCycleRepository, expenseRepository,
				userRepository, dispatchService, new AppProperties()
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void triggersFreshMarketPriceAlertAndSkipsStaleRecords() {
		User farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);

		MarketLocation ml = new MarketLocation();
		ml.setId(4L);
		ml.setMarketName("Yeshwanthpur APMC");
		ml.setDistrict("Bengaluru");

		Commodity onion = new Commodity();
		onion.setNameEn("Onion");

		MarketPrice freshPrice = new MarketPrice();
		freshPrice.setCommodity(onion);
		freshPrice.setMarketLocation(ml);
		freshPrice.setPriceDate(DateTimeUtils.todayIst());
		freshPrice.setModalPrice(new BigDecimal("3250.00"));
		freshPrice.setArrivalUnit("Quintal");
		freshPrice.setDataSource("Agmarknet");

		MarketPriceAlert alert = new MarketPriceAlert();
		alert.setId(1L);
		alert.setTenantId(1L);
		alert.setFarmer(farmer);
		alert.setCommodityName("Onion");
		alert.setMarketLocation(ml);
		alert.setConditionType("ABOVE");
		alert.setTargetPrice(new BigDecimal("3000.00"));

		when(priceAlertRepository.findAllActiveAlertsWithFarmerAndMarket()).thenReturn(List.of(alert));
		when(marketPriceRepository.searchMarketPrices(any(), any(), eq(4L), eq("Onion"), any(), any()))
				.thenReturn(new PageImpl<>(List.of(freshPrice)));
		when(dispatchService.dispatch(eq(farmer), eq(NotificationCategory.MARKET_PRICE_ALERT), any(), any(), any(), any(), anyLong()))
				.thenReturn(new Notification());

		int count = scheduler.evaluateFreshMarketPriceAlerts();
		assertEquals(1, count);

		// Stale market price is skipped cleanly
		freshPrice.setPriceDate(DateTimeUtils.todayIst().minusDays(10));
		alert.setLastTriggeredAt(null);
		int staleCount = scheduler.evaluateFreshMarketPriceAlerts();
		assertEquals(0, staleCount);
	}

	@Test
	void triggersHeavyRainAlertOnlyWhenFreshWeatherExistsAndFinancialReminderForHarvestedCrop() {
		User farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);

		FarmerProfile prof = new FarmerProfile();
		prof.setState("Karnataka");
		prof.setDistrict("Mandya");

		WeatherRecord rainObs = new WeatherRecord();
		rainObs.setRetrievedAt(Instant.now());
		rainObs.setForecastDate(DateTimeUtils.todayIst());
		rainObs.setRainfallMm(new BigDecimal("65.00"));
		rainObs.setWeatherCondition("Heavy Rain");
		rainObs.setSourceProvider("IMD");

		when(userRepository.findUsersByTenantAndRoleAndStatus(null, RoleName.ROLE_FARMER, UserStatus.ACTIVE))
				.thenReturn(List.of(farmer));
		when(farmerProfileRepository.findByUserIdAndTenantId(10L, 1L)).thenReturn(Optional.of(prof));
		when(weatherRecordRepository.findTopByStateIgnoreCaseAndDistrictIgnoreCaseOrderByRecordedAtDesc("Karnataka", "Mandya"))
				.thenReturn(Optional.of(rainObs));
		when(dispatchService.dispatch(eq(farmer), eq(NotificationCategory.HEAVY_RAIN_ALERT),
				eq(NotificationPriority.URGENT), any(), any(), any(), anyLong()))
				.thenReturn(new Notification());

		assertEquals(1, scheduler.evaluateFreshWeatherAlerts());

		// Stale weather is never dispatched
		rainObs.setRetrievedAt(Instant.now().minusSeconds(48 * 3600L));
		assertEquals(0, scheduler.evaluateFreshWeatherAlerts());
		verify(dispatchService, never()).dispatch(eq(farmer), eq(NotificationCategory.EXTREME_TEMP_ALERT),
				any(), any(), any(), any(), anyLong());

		// Financial reminder for harvested crop with expenses & no income
		Crop ragi = new Crop();
		ragi.setNameEn("Ragi");
		CropCycle cycle = new CropCycle();
		cycle.setId(7L);
		cycle.setTenantId(1L);
		cycle.setFarmer(farmer);
		cycle.setCrop(ragi);

		FarmerExpense exp = new FarmerExpense();
		exp.setEntryType("EXPENSE");
		when(cropCycleRepository.findHarvestedCyclesBetween(any(), any()))
				.thenReturn(List.of(cycle));
		when(expenseRepository.findAllByTenantIdAndFarmerIdAndCropCycleIdOrderByTransactionDateDesc(1L, 10L, 7L))
				.thenReturn(List.of(exp));
		when(dispatchService.dispatch(eq(farmer), eq(NotificationCategory.FINANCIAL_REMINDER),
				eq(NotificationPriority.NORMAL), any(), any(), any(), anyLong()))
				.thenReturn(new Notification());

		assertEquals(1, scheduler.evaluateHarvestIncomeReminders());
	}

	@Test
	void nullProfileUsesValidFarmLocationAndSkipsWhenNoValidLocationOrPastForecast() {
		User farmer = new User();
		farmer.setId(22L);
		farmer.setTenantId(1L);

		Farm activeFarm = new Farm();
		activeFarm.setId(5L);
		activeFarm.setTenantId(1L);
		activeFarm.setState("Karnataka");
		activeFarm.setDistrict("Hassan");

		WeatherRecord rainObs = new WeatherRecord();
		rainObs.setRetrievedAt(Instant.now());
		rainObs.setForecastDate(DateTimeUtils.todayIst());
		rainObs.setRainfallMm(new BigDecimal("60.00"));
		rainObs.setWeatherCondition(null);
		rainObs.setSourceProvider("Open-Meteo");

		when(userRepository.findUsersByTenantAndRoleAndStatus(null, RoleName.ROLE_FARMER, UserStatus.ACTIVE))
				.thenReturn(List.of(farmer));
		when(farmerProfileRepository.findByUserIdAndTenantId(22L, 1L)).thenReturn(Optional.empty());
		when(farmRepository.findAllByTenantIdAndFarmerIdAndArchivedFalseOrderByCreatedAtDesc(1L, 22L))
				.thenReturn(List.of(activeFarm));
		when(weatherRecordRepository.findTopByStateIgnoreCaseAndDistrictIgnoreCaseOrderByRecordedAtDesc("Karnataka", "Hassan"))
				.thenReturn(Optional.of(rainObs));
		when(dispatchService.dispatch(eq(farmer), eq(NotificationCategory.HEAVY_RAIN_ALERT),
				eq(NotificationPriority.URGENT), eq("Heavy Rainfall Alerts: Hassan"), any(), eq("/farmer/weather"),
				eq(12L))).thenReturn(new Notification());

		assertEquals(1, scheduler.evaluateFreshWeatherAlerts());

		// Past-dated weather record must not generate false alerts
		rainObs.setForecastDate(DateTimeUtils.todayIst().minusDays(1));
		assertEquals(0, scheduler.evaluateFreshWeatherAlerts());

		// Missing profile and missing farm location must skip cleanly without NullPointerException
		FarmerProfile incompleteProfile = new FarmerProfile();
		incompleteProfile.setState("Karnataka");
		incompleteProfile.setDistrict("   ");
		when(farmerProfileRepository.findByUserIdAndTenantId(22L, 1L)).thenReturn(Optional.of(incompleteProfile));
		when(farmRepository.findAllByTenantIdAndFarmerIdAndArchivedFalseOrderByCreatedAtDesc(1L, 22L))
				.thenReturn(List.of());
		assertEquals(0, scheduler.evaluateFreshWeatherAlerts());
	}
}
