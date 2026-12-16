package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import com.krushimitra.constants.VoiceIntent;
import com.krushimitra.dto.CropActivityDto;
import com.krushimitra.dto.CropCycleDetailDto;
import com.krushimitra.dto.MarketPriceDetailDto;
import com.krushimitra.dto.MarketPriceFilterOptionsDto;
import com.krushimitra.dto.VoiceAssistantActionConfirmRequest;
import com.krushimitra.dto.VoiceAssistantQueryRequest;
import com.krushimitra.dto.WeatherDashboardDto;
import com.krushimitra.dto.WeatherForecastItemDto;
import com.krushimitra.exception.TenantIsolationException;
import com.krushimitra.integration.ExternalAgronomyLlmAdapter;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.AdvisorArticleRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.service.CropManagementService;
import com.krushimitra.service.DiseaseIdentificationService;
import com.krushimitra.service.FarmManagementService;
import com.krushimitra.service.FarmerDashboardService;
import com.krushimitra.service.GovernmentSchemeService;
import com.krushimitra.service.MarketPriceIntegrationService;
import com.krushimitra.service.VoiceIntentClassifier;
import com.krushimitra.service.WeatherIntegrationService;

@ExtendWith(MockitoExtension.class)
class VoiceAssistantServiceImplTest {

	@Mock private WeatherIntegrationService weatherService;
	@Mock private MarketPriceIntegrationService marketService;
	@Mock private FarmManagementService farmService;
	@Mock private CropManagementService cropService;
	@Mock private DiseaseIdentificationService diseaseService;
	@Mock private GovernmentSchemeService schemeService;
	@Mock private FarmerDashboardService dashboardService;
	@Mock private AdvisorArticleRepository advisorArticleRepository;
	@Mock private ExternalAgronomyLlmAdapter externalLlmAdapter;
	@Mock private AuditLogService auditLogService;

	private VoiceAssistantServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new VoiceAssistantServiceImpl(
				new VoiceIntentClassifier(),
				weatherService, marketService, farmService, cropService,
				diseaseService, schemeService, dashboardService,
				advisorArticleRepository, externalLlmAdapter,
				new TenantIsolationGuard(), auditLogService
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void queriesAuthenticatedWeatherAndMarketPricesWithoutFabrication() {
		TenantContext.setTenantId(1L);
		var obs = new WeatherForecastItemDto(
				LocalDate.now(), "CURRENT", new BigDecimal("29.5"), new BigDecimal("21.0"),
				new BigDecimal("31.0"), 62, BigDecimal.ZERO, new BigDecimal("11.0"), "SW",
				"Partly Cloudy", "Dry weather suitable for spraying", false, "NONE",
				"Open-Meteo", Instant.now(), Instant.now(), "FRESH");
		when(weatherService.getFarmerWeather(10L, null, null, null, null, false))
				.thenReturn(new WeatherDashboardDto("Karnataka", "Mandya", true, true, "OK", "Open-Meteo", "FRESH", obs, List.of(), List.of()));

		VoiceAssistantQueryRequest weatherReq = new VoiceAssistantQueryRequest();
		weatherReq.setQueryText("What is today's weather in my farm?");
		weatherReq.setLanguageCode("en-IN");

		var weatherRes = service.handleQuery(10L, weatherReq);
		assertEquals(VoiceIntent.WEATHER_QUERY, weatherRes.intent());
		assertTrue(weatherRes.replyText().contains("29.5"));
		assertTrue(weatherRes.replyText().contains("Mandya"));

		when(marketService.getFilterOptions(null, null))
				.thenReturn(new MarketPriceFilterOptionsDto(List.of("Karnataka"), List.of("Ballari"), List.of(), List.of("Dry Chilli")));
		var priceItem = new MarketPriceDetailDto(
				1L, "Karnataka", "Ballari", 5L, "Ballari APMC", "Dry Chilli", "ಒಣ ಮೆಣಸಿನಕಾಯಿ",
				"Byadgi", "FAQ", LocalDate.now(), new BigDecimal("14000"), new BigDecimal("18500"),
				new BigDecimal("16200"), new BigDecimal("120"), "Quintal", "Quintal",
				"Agmarknet", Instant.now(), Instant.now(), "FRESH", false);
		when(marketService.searchMarketPrices(null, "Ballari", null, "Dry Chilli", null, 0, 5))
				.thenReturn(new PageImpl<>(List.of(priceItem)));

		VoiceAssistantQueryRequest marketReq = new VoiceAssistantQueryRequest();
		marketReq.setQueryText("What is the dry chilli price in Ballari market?");
		marketReq.setLanguageCode("kn-IN");

		var marketRes = service.handleQuery(10L, marketReq);
		assertEquals(VoiceIntent.MARKET_PRICE_QUERY, marketRes.intent());
		assertTrue(marketRes.replyText().contains("16200"));
		assertTrue(marketRes.replyText().contains("Ballari"));
	}

	@Test
	void requiresConfirmationBeforeModifyingRecordsAndExecutesOnlyAfterConfirmation() {
		TenantContext.setTenantId(1L);
		CropActivityDto pendingAct = new CropActivityDto(
				77L, "IRRIGATION", "Drip Irrigation", "Irrigate plot A",
				LocalDate.now(), null, null, null, null, null, "PENDING", true);
		CropCycleDetailDto cycle = new CropCycleDetailDto(
				9L, 1L, "Green Farm", 2L, "Plot A", 3L, "Ragi", "ರಾಗಿ",
				"Kharif", LocalDate.now().minusDays(20), LocalDate.now().plusDays(80), null,
				null, null, null, null, null, "Quintal", "GROWING", null,
				List.of(pendingAct), BigDecimal.ZERO, BigDecimal.ZERO);
		when(cropService.getCropCyclesForFarmer(10L)).thenReturn(List.of(cycle));

		VoiceAssistantQueryRequest req = new VoiceAssistantQueryRequest();
		req.setQueryText("Mark irrigation activity as completed");
		req.setLanguageCode("en-IN");

		var promptRes = service.handleQuery(10L, req);
		assertTrue(promptRes.requiresConfirmation());
		assertEquals("MARK_ACTIVITY_COMPLETE", promptRes.pendingActionType());
		assertEquals(77L, promptRes.pendingTargetId());
		verify(cropService, never()).markActivityCompleted(any(), any());

		VoiceAssistantActionConfirmRequest cancelReq = new VoiceAssistantActionConfirmRequest();
		cancelReq.setActionType("MARK_ACTIVITY_COMPLETE");
		cancelReq.setTargetId(77L);
		cancelReq.setConfirmed(false);
		var cancelRes = service.executeConfirmedAction(10L, cancelReq);
		assertFalse(cancelRes.actionExecuted());
		verify(cropService, never()).markActivityCompleted(any(), any());

		VoiceAssistantActionConfirmRequest confirmReq = new VoiceAssistantActionConfirmRequest();
		confirmReq.setActionType("MARK_ACTIVITY_COMPLETE");
		confirmReq.setTargetId(77L);
		confirmReq.setConfirmed(true);
		var execRes = service.executeConfirmedAction(10L, confirmReq);
		assertTrue(execRes.actionExecuted());
		verify(cropService).markActivityCompleted(eq(10L), eq(77L));
	}

	@Test
	void handlesExternalProviderFailureSafelyAndEnforcesTenantContext() {
		VoiceAssistantQueryRequest unscoped = new VoiceAssistantQueryRequest();
		unscoped.setQueryText("Show my farms");
		assertThrows(TenantIsolationException.class, () -> service.handleQuery(10L, unscoped));

		TenantContext.setTenantId(1L);
		when(cropService.getActiveCropCatalogue()).thenReturn(List.of());
		when(diseaseService.getActiveDiseaseCatalogue()).thenReturn(List.of());
		when(advisorArticleRepository.findTop5ByTenantIdAndPublishedTrueOrderByPublishedAtDesc(1L)).thenReturn(List.of());
		when(externalLlmAdapter.askGeneralAgronomyQuestion(any(), any())).thenReturn(null);

		VoiceAssistantQueryRequest genReq = new VoiceAssistantQueryRequest();
		genReq.setQueryText("What chemical dose should I mix for unknown insects?");
		genReq.setLanguageCode("en-IN");

		var res = service.handleQuery(10L, genReq);
		assertEquals(VoiceIntent.GENERAL_AGRICULTURE_QUESTION, res.intent());
		assertTrue(res.advisorRecommended());
		assertTrue(res.replyText().contains("do not invent pesticide"));
	}
}
