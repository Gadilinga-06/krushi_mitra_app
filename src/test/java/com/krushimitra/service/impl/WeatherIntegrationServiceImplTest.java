package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.ResourceAccessException;

import com.krushimitra.config.AppProperties;
import com.krushimitra.dto.ExternalWeatherDto;
import com.krushimitra.entity.WeatherRecord;
import com.krushimitra.exception.TenantIsolationException;
import com.krushimitra.integration.WeatherProviderAdapter;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerProfileRepository;
import com.krushimitra.repository.WeatherRecordRepository;
import com.krushimitra.utils.DateTimeUtils;

@ExtendWith(MockitoExtension.class)
class WeatherIntegrationServiceImplTest {

	@Mock private WeatherProviderAdapter adapter;
	@Mock private WeatherRecordRepository weatherRecordRepository;
	@Mock private FarmRepository farmRepository;
	@Mock private FarmerProfileRepository farmerProfileRepository;

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void upsertsWithoutDuplicatesAndMarksStaleObservations() {
		TenantContext.setTenantId(1L);
		AppProperties props = new AppProperties();
		var service = new WeatherIntegrationServiceImpl(
				List.of(adapter), weatherRecordRepository, farmRepository,
				farmerProfileRepository, new TenantIsolationGuard(), props);

		when(adapter.isEnabled()).thenReturn(true);
		LocalDate today = DateTimeUtils.todayIst();
		ExternalWeatherDto dto = new ExternalWeatherDto(
				"karnataka_mandya", "Karnataka", "Mandya",
				new BigDecimal("12.52"), new BigDecimal("76.89"), "OBSERVATION",
				Instant.now(), today, new BigDecimal("28.5"), null, null, 68,
				BigDecimal.ZERO, new BigDecimal("10"), "180°", "Clear Sky",
				"Normal conditions", false, null, "OPEN_METEO", "karnataka_mandya"
		);
		when(adapter.fetchWeather(eq("Karnataka"), eq("Mandya"), any(), any())).thenReturn(List.of(dto));

		WeatherRecord existing = new WeatherRecord();
		existing.setId(44L);
		existing.setRetrievedAt(Instant.now().minus(10, ChronoUnit.HOURS));
		existing.setRecordedAt(Instant.now().minus(10, ChronoUnit.HOURS));
		existing.setSourceProvider("OPEN_METEO");
		existing.setRecordType("OBSERVATION");
		existing.setForecastDate(today);

		when(weatherRecordRepository.findBySourceProviderAndLocationKeyAndRecordTypeAndForecastDate(
				"OPEN_METEO", "karnataka_mandya", "OBSERVATION", today)).thenReturn(Optional.of(existing));

		int count = service.syncLocation("Karnataka", "Mandya", new BigDecimal("12.52"), new BigDecimal("76.89"));
		assertEquals(1, count);
		verify(weatherRecordRepository).save(existing);

		// Verify stale detection when DB observation is older than 6 hours
		WeatherRecord staleObs = new WeatherRecord();
		staleObs.setTemperatureCelsius(new BigDecimal("27.0"));
		staleObs.setRetrievedAt(Instant.now().minus(8, ChronoUnit.HOURS));
		staleObs.setRecordedAt(Instant.now().minus(8, ChronoUnit.HOURS));
		staleObs.setSourceProvider("OPEN_METEO");
		staleObs.setRecordType("OBSERVATION");
		staleObs.setForecastDate(today);

		when(adapter.isEnabled()).thenReturn(false);
		when(farmRepository.findAllByTenantIdAndFarmerIdAndArchivedFalseOrderByCreatedAtDesc(1L, 10L))
				.thenReturn(List.of());
		when(farmerProfileRepository.findByUserIdAndTenantId(10L, 1L)).thenReturn(Optional.empty());
		when(weatherRecordRepository.findTopByStateIgnoreCaseAndDistrictIgnoreCaseAndRecordTypeOrderByRecordedAtDesc(
				"Karnataka", "Mandya", "OBSERVATION")).thenReturn(Optional.of(staleObs));
		when(weatherRecordRepository.findAllByStateIgnoreCaseAndDistrictIgnoreCaseAndRecordTypeAndForecastDateGreaterThanEqualOrderByForecastDateAsc(
				"Karnataka", "Mandya", "FORECAST", today)).thenReturn(List.of());
		when(weatherRecordRepository.findTop5ByStateIgnoreCaseAndDistrictIgnoreCaseAndAlertTrueAndForecastDateGreaterThanEqualOrderByRecordedAtDesc(
				"Karnataka", "Mandya", today)).thenReturn(List.of());

		var dashboard = service.getFarmerWeather(10L, null, null, null, null, false);
		assertTrue(dashboard.available());
		assertEquals("STALE", dashboard.freshnessStatus());
	}

	@Test
	void handlesProviderTimeoutGracefullyAndRequiresTenantContext() {
		AppProperties props = new AppProperties();
		var service = new WeatherIntegrationServiceImpl(
				List.of(adapter), weatherRecordRepository, farmRepository,
				farmerProfileRepository, new TenantIsolationGuard(), props);

		TenantContext.clear();
		assertThrows(TenantIsolationException.class,
				() -> service.getFarmerWeather(10L, null, null, null, null, false));

		TenantContext.setTenantId(1L);
		when(adapter.isEnabled()).thenReturn(true);
		when(adapter.fetchWeather(any(), any(), any(), any()))
				.thenThrow(new ResourceAccessException("Read timed out"));
		when(farmRepository.findAllByTenantIdAndFarmerIdAndArchivedFalseOrderByCreatedAtDesc(1L, 10L))
				.thenReturn(List.of());
		when(farmerProfileRepository.findByUserIdAndTenantId(10L, 1L)).thenReturn(Optional.empty());
		when(weatherRecordRepository.findTopByStateIgnoreCaseAndDistrictIgnoreCaseAndRecordTypeOrderByRecordedAtDesc(
				any(), any(), eq("OBSERVATION"))).thenReturn(Optional.empty());

		var result = service.getFarmerWeather(10L, null, null, null, null, true);
		assertFalse(result.available());
		assertEquals("UNAVAILABLE", result.freshnessStatus());
	}
}
