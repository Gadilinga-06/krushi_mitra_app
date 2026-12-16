package com.krushimitra.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.krushimitra.constants.AssistantLanguage;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.VoiceIntent;
import com.krushimitra.dto.AdvisorQueryCreateRequest;
import com.krushimitra.dto.CropActivityDto;
import com.krushimitra.dto.CropCatalogItemDto;
import com.krushimitra.dto.CropCycleDetailDto;
import com.krushimitra.dto.DiseaseCatalogDto;
import com.krushimitra.dto.DiseaseIdentificationResultDto;
import com.krushimitra.dto.FarmSummaryDto;
import com.krushimitra.dto.FarmerDashboardDto;
import com.krushimitra.dto.MarketPriceDetailDto;
import com.krushimitra.dto.MarketPriceFilterOptionsDto;
import com.krushimitra.dto.SchemeCatalogSummaryDto;
import com.krushimitra.dto.VoiceAssistantActionConfirmRequest;
import com.krushimitra.dto.VoiceAssistantQueryRequest;
import com.krushimitra.dto.VoiceAssistantResponseDto;
import com.krushimitra.dto.WeatherDashboardDto;
import com.krushimitra.entity.AdvisorArticle;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.integration.ExternalAgronomyLlmAdapter;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.AdvisorArticleRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.service.CropManagementService;
import com.krushimitra.service.DiseaseIdentificationService;
import com.krushimitra.service.FarmManagementService;
import com.krushimitra.service.FarmerDashboardService;
import com.krushimitra.service.GovernmentSchemeService;
import com.krushimitra.service.MarketPriceIntegrationService;
import com.krushimitra.service.TenantSubscriptionService;
import com.krushimitra.service.VoiceAssistantService;
import com.krushimitra.service.VoiceIntentClassifier;
import com.krushimitra.service.WeatherIntegrationService;

@Service
public class VoiceAssistantServiceImpl implements VoiceAssistantService {

	private static final String SAFETY_PESTICIDE_NOTE =
			"Do not apply unverified pesticide mixtures or invented chemical doses; confirm exact product and dosage with a qualified Agricultural Advisor or local KVK.";

	private final VoiceIntentClassifier intentClassifier;
	private final WeatherIntegrationService weatherService;
	private final MarketPriceIntegrationService marketService;
	private final FarmManagementService farmService;
	private final CropManagementService cropService;
	private final DiseaseIdentificationService diseaseService;
	private final GovernmentSchemeService schemeService;
	private final FarmerDashboardService dashboardService;
	private final AdvisorArticleRepository advisorArticleRepository;
	private final ExternalAgronomyLlmAdapter externalLlmAdapter;
	private final TenantIsolationGuard tenantIsolationGuard;
	private final AuditLogService auditLogService;
	private final TenantSubscriptionService tenantSubscriptionService;

	public VoiceAssistantServiceImpl(
			VoiceIntentClassifier intentClassifier,
			WeatherIntegrationService weatherService,
			MarketPriceIntegrationService marketService,
			FarmManagementService farmService,
			CropManagementService cropService,
			DiseaseIdentificationService diseaseService,
			GovernmentSchemeService schemeService,
			FarmerDashboardService dashboardService,
			AdvisorArticleRepository advisorArticleRepository,
			ExternalAgronomyLlmAdapter externalLlmAdapter,
			TenantIsolationGuard tenantIsolationGuard,
			AuditLogService auditLogService) {
		this(intentClassifier, weatherService, marketService, farmService, cropService,
				diseaseService, schemeService, dashboardService, advisorArticleRepository,
				externalLlmAdapter, tenantIsolationGuard, auditLogService, null);
	}

	@Autowired
	public VoiceAssistantServiceImpl(
			VoiceIntentClassifier intentClassifier,
			WeatherIntegrationService weatherService,
			MarketPriceIntegrationService marketService,
			FarmManagementService farmService,
			CropManagementService cropService,
			DiseaseIdentificationService diseaseService,
			GovernmentSchemeService schemeService,
			FarmerDashboardService dashboardService,
			AdvisorArticleRepository advisorArticleRepository,
			ExternalAgronomyLlmAdapter externalLlmAdapter,
			TenantIsolationGuard tenantIsolationGuard,
			AuditLogService auditLogService,
			TenantSubscriptionService tenantSubscriptionService) {
		this.intentClassifier = intentClassifier;
		this.weatherService = weatherService;
		this.marketService = marketService;
		this.farmService = farmService;
		this.cropService = cropService;
		this.diseaseService = diseaseService;
		this.schemeService = schemeService;
		this.dashboardService = dashboardService;
		this.advisorArticleRepository = advisorArticleRepository;
		this.externalLlmAdapter = externalLlmAdapter;
		this.tenantIsolationGuard = tenantIsolationGuard;
		this.auditLogService = auditLogService;
		this.tenantSubscriptionService = tenantSubscriptionService;
	}

	@Override
	public boolean isExternalLlmEnabled() {
		return externalLlmAdapter.isEnabled();
	}

	@Override
	@Transactional(readOnly = true)
	public VoiceAssistantResponseDto handleQuery(Long farmerId, VoiceAssistantQueryRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		if (tenantSubscriptionService != null) {
			tenantSubscriptionService.assertVoiceAssistantEnabled(tenantId);
		}
		AssistantLanguage language = AssistantLanguage.fromCode(request.getLanguageCode());
		String queryText = request.getQueryText().trim();
		VoiceIntent intent = intentClassifier.classify(queryText);

		return switch (intent) {
			case WEATHER_QUERY -> handleWeatherQuery(farmerId, language, queryText);
			case MARKET_PRICE_QUERY -> handleMarketPriceQuery(language, queryText);
			case FARM_LIST -> handleFarmList(farmerId, language, queryText);
			case CROP_STATUS -> handleCropStatus(farmerId, language, queryText);
			case CROP_REMINDER -> handleCropReminders(farmerId, language, queryText);
			case DISEASE_HISTORY -> handleDiseaseHistory(farmerId, language, queryText);
			case SCHEME_SEARCH -> handleSchemeSearch(farmerId, language, queryText);
			case EXPENSE_SUMMARY -> handleExpenseSummary(farmerId, language, queryText);
			case MARK_ACTIVITY_COMPLETE -> prepareMarkActivityConfirmation(farmerId, language, queryText);
			case SUBMIT_ADVISOR_QUERY -> prepareSubmitAdvisorQueryConfirmation(language, queryText);
			case GENERAL_AGRICULTURE_QUESTION -> handleGeneralQuestion(tenantId, language, queryText);
		};
	}

	@Override
	@Transactional
	public VoiceAssistantResponseDto executeConfirmedAction(
			Long farmerId,
			VoiceAssistantActionConfirmRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		if (tenantSubscriptionService != null) {
			tenantSubscriptionService.assertVoiceAssistantEnabled(tenantId);
		}
		AssistantLanguage language = AssistantLanguage.fromCode(request.getLanguageCode());
		if (!request.isConfirmed()) {
			return simpleResponse(
					VoiceIntent.GENERAL_AGRICULTURE_QUESTION, language, "",
					language == AssistantLanguage.KANNADA
							? "ಕಾರ್ಯವನ್ನು ರದ್ದುಗೊಳಿಸಲಾಗಿದೆ. ಯಾವುದೇ ಬದಲಾವಣೆ ಮಾಡಲಾಗಿಲ್ಲ."
							: "Action cancelled. No changes were made to your records.",
					List.of(), "ACTION_CANCELLED", "Krushi Mitra", "/farmer/assistant", false
			);
		}

		String actionType = request.getActionType().trim().toUpperCase(Locale.ROOT);
		if ("MARK_ACTIVITY_COMPLETE".equals(actionType)) {
			if (request.getTargetId() == null) {
				throw new BusinessValidationException("Activity identifier is required to complete an activity.");
			}
			cropService.markActivityCompleted(farmerId, request.getTargetId());
			auditLogService.log(tenantId, farmerId, RoleName.ROLE_FARMER.name(),
					"VOICE_ASSISTANT_ACTION", "CropActivity", String.valueOf(request.getTargetId()), null,
					"Marked crop activity completed via confirmed voice assistant action");
			String reply = language == AssistantLanguage.KANNADA
					? "ಬೆಳೆ ಚಟುವಟಿಕೆಯನ್ನು ಪೂರ್ಣಗೊಂಡಿದೆ ಎಂದು ದಾಖಲಿಸಲಾಗಿದೆ."
					: "Crop activity has been marked as COMPLETED.";
			return new VoiceAssistantResponseDto(
					VoiceIntent.MARK_ACTIVITY_COMPLETE, language.getBcp47Tag(), "", reply,
					List.of("Activity #" + request.getTargetId() + " -> COMPLETED"),
					"AUTHENTICATED_RECORD_ACTION", "Krushi Mitra Crop Service", "/farmer/crops",
					false, null, null, null, null, true, false, Instant.now());
		}

		if ("SUBMIT_ADVISOR_QUERY".equals(actionType)) {
			String questionText = StringUtils.hasText(request.getPayloadText())
					? request.getPayloadText().trim()
					: "Farmer question from Voice Assistant";
			AdvisorQueryCreateRequest qReq = new AdvisorQueryCreateRequest();
			qReq.setSubject("Voice Assistant Question");
			qReq.setQuestion(questionText);
			dashboardService.submitAdvisorQuery(farmerId, qReq);
			auditLogService.log(tenantId, farmerId, RoleName.ROLE_FARMER.name(),
					"VOICE_ASSISTANT_ACTION", "AdvisorQuery", "NEW", null,
					"Submitted advisor query via confirmed voice assistant action");
			String reply = language == AssistantLanguage.KANNADA
					? "ನಿಮ್ಮ ಪ್ರಶ್ನೆಯನ್ನು ಕೃಷಿ ಸಲಹೆಗಾರರಿಗೆ ಕಳುಹಿಸಲಾಗಿದೆ."
					: "Your question has been sent to an Agricultural Advisor.";
			return new VoiceAssistantResponseDto(
					VoiceIntent.SUBMIT_ADVISOR_QUERY, language.getBcp47Tag(), questionText, reply,
					List.of("Advisor query submitted: " + questionText),
					"AUTHENTICATED_RECORD_ACTION", "Krushi Mitra Advisor Service", "/farmer/dashboard#advisor-section",
					false, null, null, null, null, true, false, Instant.now());
		}

		throw new BusinessValidationException("Unsupported confirmation action type.");
	}

	private VoiceAssistantResponseDto handleWeatherQuery(
			Long farmerId, AssistantLanguage language, String queryText) {
		WeatherDashboardDto weather = weatherService.getFarmerWeather(farmerId, null, null, null, null, false);
		if (!weather.available() || weather.currentObservation() == null) {
			String msg = language == AssistantLanguage.KANNADA
					? weather.district() + " ಜಿಲ್ಲೆಗೆ ಪ್ರಸ್ತುತ ಹವಾಮಾನ ಮಾಹಿತಿ ಸಿಂಕ್ ಆಗಿಲ್ಲ. " + weather.statusMessage()
					: "Weather data is currently unavailable for " + weather.district() + ", " + weather.state()
							+ ". " + weather.statusMessage();
			return simpleResponse(VoiceIntent.WEATHER_QUERY, language, queryText, msg,
					List.of("Location: " + weather.district() + ", " + weather.state()),
					"LIVE_OR_CACHED_SERVICE", weather.sourceProvider(), "/farmer/weather", false);
		}
		var obs = weather.currentObservation();
		List<String> facts = new ArrayList<>();
		facts.add("Location: " + weather.district() + ", " + weather.state());
		facts.add("Temperature: " + obs.temperatureCelsius() + " °C (" + obs.weatherCondition() + ")");
		if (obs.humidityPercent() != null) facts.add("Humidity: " + obs.humidityPercent() + "%");
		if (obs.rainfallMm() != null) facts.add("Rainfall: " + obs.rainfallMm() + " mm");
		if (StringUtils.hasText(obs.advisoryMessage())) facts.add("Advisory: " + obs.advisoryMessage());
		facts.add("Source: " + weather.sourceProvider() + " (" + weather.freshnessStatus() + ")");

		String reply = language == AssistantLanguage.KANNADA
				? String.format("%s, %s ನಲ್ಲಿ ಪ್ರಸ್ತುತ ತಾಪಮಾನ %s °C (%s). ಮಳೆ: %s mm. ಮೂಲ: %s.",
						weather.district(), weather.state(), obs.temperatureCelsius(), obs.weatherCondition(),
						obs.rainfallMm() != null ? obs.rainfallMm() : "0", weather.sourceProvider())
				: String.format("Weather for %s, %s: %s °C, %s, rainfall %s mm. %s (Source: %s, %s).",
						weather.district(), weather.state(), obs.temperatureCelsius(), obs.weatherCondition(),
						obs.rainfallMm() != null ? obs.rainfallMm() : "0",
						StringUtils.hasText(obs.advisoryMessage()) ? obs.advisoryMessage() : "",
						weather.sourceProvider(), weather.freshnessStatus());
		return simpleResponse(VoiceIntent.WEATHER_QUERY, language, queryText, reply, facts,
				"VERIFIED_WEATHER_DATA", weather.sourceProvider(), "/farmer/weather", false);
	}

	private VoiceAssistantResponseDto handleMarketPriceQuery(AssistantLanguage language, String queryText) {
		MarketPriceFilterOptionsDto options = marketService.getFilterOptions(null, null);
		String lower = queryText.toLowerCase(Locale.ROOT);

		String matchedCommodity = options.commodities().stream()
				.filter(c -> lower.contains(c.toLowerCase(Locale.ROOT)))
				.findFirst()
				.orElse(null);
		String matchedDistrict = options.districts().stream()
				.filter(d -> lower.contains(d.toLowerCase(Locale.ROOT)))
				.findFirst()
				.orElse(null);

		Page<MarketPriceDetailDto> page = marketService.searchMarketPrices(
				null, matchedDistrict, null, matchedCommodity, null, 0, 5);
		if (page.isEmpty() && (matchedCommodity != null || matchedDistrict != null)) {
			page = marketService.searchMarketPrices(null, null, null, matchedCommodity, null, 0, 5);
		}
		if (page.isEmpty()) {
			String msg = language == AssistantLanguage.KANNADA
					? "ನಿಮ್ಮ ಹುಡುಕಾಟಕ್ಕೆ ದೃಢೀಕೃತ APMC ಮಾರುಕಟ್ಟೆ ದರಗಳು ಲಭ್ಯವಿಲ್ಲ. ದಯವಿಟ್ಟು ಮಾರುಕಟ್ಟೆ ದರ ಪುಟವನ್ನು ಪರಿಶೀಲಿಸಿ."
					: "No synced APMC market prices matched your query right now. Open Live Market Prices to check available mandis.";
			return simpleResponse(VoiceIntent.MARKET_PRICE_QUERY, language, queryText, msg,
					List.of("Requested commodity: " + (matchedCommodity != null ? matchedCommodity : "Any"),
							"Requested location: " + (matchedDistrict != null ? matchedDistrict : "Any")),
					"MARKET_DATA_UNAVAILABLE", "APMC / Agmarknet Sync", "/farmer/market-prices", false);
		}

		MarketPriceDetailDto top = page.getContent().get(0);
		List<String> facts = page.getContent().stream()
				.limit(3)
				.map(p -> p.commodityName() + " at " + p.marketName() + " (" + p.district() + "): Modal ₹"
						+ p.modalPrice() + "/" + p.normalizedUnit()
						+ " [Min ₹" + p.minPrice() + " - Max ₹" + p.maxPrice() + ", Date: " + p.priceDate() + "]")
				.toList();

		String reply = language == AssistantLanguage.KANNADA
				? String.format("%s (%s) ಮಾರುಕಟ್ಟೆಯಲ್ಲಿ %s ಬೆಲೆ: ಮಾದರಿ ದರ ₹%s / %s (ದಿನಾಂಕ: %s, ಮೂಲ: %s).",
						top.marketName(), top.district(),
						StringUtils.hasText(top.commodityNameKn()) ? top.commodityNameKn() : top.commodityName(),
						top.modalPrice(), top.normalizedUnit(), top.priceDate(), top.dataSource())
				: String.format("%s in %s (%s): Modal price ₹%s per %s (Min ₹%s, Max ₹%s as of %s, source: %s).",
						top.commodityName(), top.marketName(), top.district(),
						top.modalPrice(), top.normalizedUnit(), top.minPrice(), top.maxPrice(),
						top.priceDate(), top.dataSource());
		return simpleResponse(VoiceIntent.MARKET_PRICE_QUERY, language, queryText, reply, facts,
				"VERIFIED_MARKET_DATA", top.dataSource(), "/farmer/market-prices", false);
	}

	private VoiceAssistantResponseDto handleFarmList(Long farmerId, AssistantLanguage language, String queryText) {
		List<FarmSummaryDto> farms = farmService.getFarmerFarms(farmerId, false);
		if (farms.isEmpty()) {
			String msg = language == AssistantLanguage.KANNADA
					? "ನಿಮ್ಮ ಖಾತೆಯಲ್ಲಿ ಇನ್ನೂ ಯಾವುದೇ ಜಮೀನು ದಾಖಲಾಗಿಲ್ಲ. ದಯವಿಟ್ಟು ಹೊಸ ಜಮೀನು ಸೇರಿಸಿ."
					: "You have no active farms saved yet. Add your first farm in My Farms.";
			return simpleResponse(VoiceIntent.FARM_LIST, language, queryText, msg, List.of(),
					"AUTHENTICATED_FARMER_RECORD", "Krushi Mitra Farms", "/farmer/farms", false);
		}
		List<String> facts = farms.stream()
				.map(f -> f.name() + " — " + f.district() + ", " + f.state()
						+ " (" + f.totalAreaAcres() + " " + f.areaUnit() + ", " + f.fieldCount() + " fields)")
				.toList();
		String reply = language == AssistantLanguage.KANNADA
				? "ನಿಮ್ಮ ಖಾತೆಯಲ್ಲಿ " + farms.size() + " ಸಕ್ರಿಯ ಜಮೀನುಗಳಿವೆ: " + String.join("; ", facts)
				: "You have " + farms.size() + " active farm(s): " + String.join("; ", facts) + ".";
		return simpleResponse(VoiceIntent.FARM_LIST, language, queryText, reply, facts,
				"AUTHENTICATED_FARMER_RECORD", "Krushi Mitra Farms", "/farmer/farms", false);
	}

	private VoiceAssistantResponseDto handleCropStatus(Long farmerId, AssistantLanguage language, String queryText) {
		List<CropCycleDetailDto> cycles = cropService.getCropCyclesForFarmer(farmerId);
		if (cycles.isEmpty()) {
			String msg = language == AssistantLanguage.KANNADA
					? "ನಿಮ್ಮ ಜಮೀನಿನಲ್ಲಿ ಇನ್ನೂ ಯಾವುದೇ ಬೆಳೆ ಚಕ್ರ ದಾಖಲಾಗಿಲ್ಲ."
					: "You have no crop cycles recorded yet. Start one in Crops & Timeline.";
			return simpleResponse(VoiceIntent.CROP_STATUS, language, queryText, msg, List.of(),
					"AUTHENTICATED_FARMER_RECORD", "Krushi Mitra Crops", "/farmer/crops", false);
		}
		List<String> facts = cycles.stream()
				.limit(4)
				.map(c -> c.cropNameEn() + " on " + c.farmName() + "/" + c.fieldName()
						+ " [" + c.status() + ", sown " + c.sowingDate()
						+ (c.expectedHarvestDate() != null ? ", expected harvest " + c.expectedHarvestDate() : "") + "]")
				.toList();
		CropCycleDetailDto first = cycles.get(0);
		String reply = language == AssistantLanguage.KANNADA
				? String.format("ನಿಮ್ಮ %s ಬೆಳೆ (%s) ಸ್ಥಿತಿ: %s. ನಿರೀಕ್ಷಿತ ಕೊಯ್ಲು ದಿನಾಂಕ: %s.",
						StringUtils.hasText(first.cropNameKn()) ? first.cropNameKn() : first.cropNameEn(),
						first.fieldName(), first.status(),
						first.expectedHarvestDate() != null ? first.expectedHarvestDate() : "ನಿಗದಿಯಾಗಿಲ್ಲ")
				: String.format("Latest crop: %s in %s (%s) is %s. Sown on %s%s.",
						first.cropNameEn(), first.fieldName(), first.farmName(), first.status(), first.sowingDate(),
						first.expectedHarvestDate() != null ? ", expected harvest on " + first.expectedHarvestDate() : "");
		return simpleResponse(VoiceIntent.CROP_STATUS, language, queryText, reply, facts,
				"AUTHENTICATED_FARMER_RECORD", "Krushi Mitra Crops", "/farmer/crops", false);
	}

	private VoiceAssistantResponseDto handleCropReminders(Long farmerId, AssistantLanguage language, String queryText) {
		FarmerDashboardDto dashboard = dashboardService.getDashboard(farmerId);
		var upcoming = dashboard.upcomingActivities();
		if (upcoming == null || upcoming.isEmpty()) {
			String msg = language == AssistantLanguage.KANNADA
					? "ಪ್ರಸ್ತುತ ಯಾವುದೇ ಬಾಕಿ ಇರುವ ಬೆಳೆ ಚಟುವಟಿಕೆಗಳು ದಾಖಲಾಗಿಲ್ಲ."
					: "You have no pending upcoming crop activities scheduled.";
			return simpleResponse(VoiceIntent.CROP_REMINDER, language, queryText, msg, List.of(),
					"AUTHENTICATED_FARMER_RECORD", "Krushi Mitra Crop Activities", "/farmer/crops", false);
		}
		List<String> facts = upcoming.stream()
				.limit(5)
				.map(a -> a.title() + " (" + a.cropName() + " - " + a.activityType()
						+ ") due " + a.scheduledDate() + " [" + a.status() + "]")
				.toList();
		String reply = language == AssistantLanguage.KANNADA
				? "ನಿಮ್ಮ ಬಾಕಿ ಇರುವ ಬೆಳೆ ಚಟುವಟಿಕೆಗಳು (" + upcoming.size() + "): " + String.join("; ", facts)
				: "You have " + upcoming.size() + " pending crop activity item(s): " + String.join("; ", facts) + ".";
		return simpleResponse(VoiceIntent.CROP_REMINDER, language, queryText, reply, facts,
				"AUTHENTICATED_FARMER_RECORD", "Krushi Mitra Crop Activities", "/farmer/crops", false);
	}

	private VoiceAssistantResponseDto handleDiseaseHistory(
			Long farmerId, AssistantLanguage language, String queryText) {
		List<DiseaseIdentificationResultDto> history = diseaseService.getFarmerDiseaseHistory(farmerId);
		if (history.isEmpty()) {
			String msg = language == AssistantLanguage.KANNADA
					? "ಇನ್ನೂ ಯಾವುದೇ ಬೆಳೆ ರೋಗ ತಪಾಸಣೆ ದಾಖಲಾಗಿಲ್ಲ. ಎಲೆ ಫೋಟೋ ಅಪ್‌ಲೋಡ್ ಮಾಡಿ ಪರೀಕ್ಷಿಸಬಹುದು."
					: "You have no crop disease uploads yet. Upload a clear leaf photo in Disease Check.";
			return simpleResponse(VoiceIntent.DISEASE_HISTORY, language, queryText, msg, List.of(),
					"AUTHENTICATED_FARMER_RECORD", "Krushi Mitra Disease Check", "/farmer/diseases", false);
		}
		DiseaseIdentificationResultDto latest = history.get(0);
		List<String> facts = new ArrayList<>();
		facts.add("Crop: " + latest.cropName() + " | Status: " + latest.status());
		facts.add("Assessment: " + latest.predictedCondition()
				+ (latest.confidenceScore() != null ? " (" + latest.confidenceScore() + "%)" : ""));
		if (StringUtils.hasText(latest.preventiveMeasures())) {
			facts.add("Preventive Guidance: " + latest.preventiveMeasures());
		}
		if (StringUtils.hasText(latest.advisorNotes())) {
			facts.add("Advisor Notes: " + latest.advisorNotes());
		}
		facts.add("Disclaimer: " + latest.disclaimerText());

		String reply = language == AssistantLanguage.KANNADA
				? String.format("ನಿಮ್ಮ ಇತ್ತೀಚಿನ %s ರೋಗ ವರದಿ: %s (%s). ತಡೆಗಟ್ಟುವ ಕ್ರಮ: %s. %s",
						latest.cropName(),
						StringUtils.hasText(latest.predictedConditionKn())
								? latest.predictedConditionKn() : latest.predictedCondition(),
						latest.status(),
						latest.preventiveMeasures(),
						latest.advisorNotes() != null ? "ಸಲಹೆಗಾರರ ಟಿಪ್ಪಣಿ: " + latest.advisorNotes() : "")
				: String.format("Your latest %s report (%s): %s. Preventive guidance: %s. %s",
						latest.cropName(), latest.status(), latest.predictedCondition(),
						latest.preventiveMeasures(),
						latest.advisorNotes() != null ? "Advisor notes: " + latest.advisorNotes() : latest.disclaimerText());
		return simpleResponse(VoiceIntent.DISEASE_HISTORY, language, queryText, reply, facts,
				"AUTHENTICATED_FARMER_RECORD", "Krushi Mitra Disease Check",
				"/farmer/diseases/" + latest.id(), latest.expertConsultationRecommended());
	}

	private VoiceAssistantResponseDto handleSchemeSearch(
			Long farmerId, AssistantLanguage language, String queryText) {
		List<SchemeCatalogSummaryDto> schemes = schemeService.searchAndRecommendSchemes(
				farmerId, "", "", "", "", "");
		if (schemes.isEmpty()) {
			String msg = "No active government schemes found currently. Check Government Schemes Assistant for updates.";
			return simpleResponse(VoiceIntent.SCHEME_SEARCH, language, queryText, msg, List.of(),
					"VERIFIED_SCHEME_CATALOGUE", "Government Schemes Assistant", "/farmer/schemes", false);
		}
		List<String> facts = schemes.stream()
				.limit(4)
				.map(s -> s.titleEn() + " [" + (s.evaluation() != null ? s.evaluation().statusLabel() : s.level())
						+ "] — Source: " + s.officialSourceName())
				.toList();
		String reply = language == AssistantLanguage.KANNADA
				? "ನಿಮಗೆ ಸೂಕ್ತವಾದ ಪ್ರಮುಖ ಸರ್ಕಾರಿ ಯೋಜನೆಗಳು: " + String.join("; ", facts)
						+ ". ಇದು ಮಾಹಿತಿ ಮಾರ್ಗದರ್ಶನ ಮಾತ್ರ; ಅಧಿಕೃತ ಪೋರ್ಟಲ್‌ನಲ್ಲಿ ಅರ್ಜಿ ಸಲ್ಲಿಸಿ."
				: "Top government scheme matches for your profile: " + String.join("; ", facts)
						+ ". Eligibility is informational guidance only; verify and apply on the official portal.";
		return simpleResponse(VoiceIntent.SCHEME_SEARCH, language, queryText, reply, facts,
				"VERIFIED_SCHEME_CATALOGUE", "Official Govt Portals / myScheme", "/farmer/schemes", false);
	}

	private VoiceAssistantResponseDto handleExpenseSummary(
			Long farmerId, AssistantLanguage language, String queryText) {
		FarmerDashboardDto dashboard = dashboardService.getDashboard(farmerId);
		List<String> facts = List.of(
				"Total Recorded Expenses: ₹" + dashboard.totalExpenses(),
				"Total Recorded Income: ₹" + dashboard.totalIncome(),
				"Net Profit / Loss: ₹" + dashboard.netProfitLoss()
		);
		String reply = language == AssistantLanguage.KANNADA
				? String.format("ನಿಮ್ಮ ದಾಖಲಾದ ಒಟ್ಟು ಕೃಷಿ ಖರ್ಚು ₹%s, ಆದಾಯ ₹%s, ಮತ್ತು ನಿವ್ವಳ ಲಾಭ/ನಷ್ಟ ₹%s.",
						dashboard.totalExpenses(), dashboard.totalIncome(), dashboard.netProfitLoss())
				: String.format("Your recorded total crop expenses are ₹%s, total income is ₹%s, and net profit/loss is ₹%s.",
						dashboard.totalExpenses(), dashboard.totalIncome(), dashboard.netProfitLoss());
		return simpleResponse(VoiceIntent.EXPENSE_SUMMARY, language, queryText, reply, facts,
				"AUTHENTICATED_FARMER_RECORD", "Krushi Mitra Farm Finance", "/farmer/reports", false);
	}

	private VoiceAssistantResponseDto prepareMarkActivityConfirmation(
			Long farmerId, AssistantLanguage language, String queryText) {
		List<CropCycleDetailDto> cycles = cropService.getCropCyclesForFarmer(farmerId);
		Optional<CropActivityDto> pending = cycles.stream()
				.flatMap(c -> c.activities().stream())
				.filter(a -> "PENDING".equalsIgnoreCase(a.status()))
				.findFirst();
		if (pending.isEmpty()) {
			String msg = language == AssistantLanguage.KANNADA
					? "ಪೂರ್ಣಗೊಳಿಸಲು ಯಾವುದೇ ಬಾಕಿ ಚಟುವಟಿಕೆಗಳು ಕಂಡುಬಂದಿಲ್ಲ."
					: "No pending crop activities were found to mark completed.";
			return simpleResponse(VoiceIntent.CROP_REMINDER, language, queryText, msg, List.of(),
					"AUTHENTICATED_FARMER_RECORD", "Krushi Mitra Crops", "/farmer/crops", false);
		}
		CropActivityDto act = pending.get();
		String summary = "Mark activity '" + act.title() + "' (scheduled " + act.scheduledDate() + ") as COMPLETED?";
		String reply = language == AssistantLanguage.KANNADA
				? "ದೃಢೀಕರಣ ಅಗತ್ಯವಿದೆ: '" + act.title() + "' ಚಟುವಟಿಕೆಯನ್ನು ಪೂರ್ಣಗೊಂಡಿದೆ ಎಂದು ಗುರುತಿಸಬೇಕೆ? ದಯವಿಟ್ಟು Confirm ಬಟನ್ ಒತ್ತಿರಿ."
				: "Confirmation required: " + summary + " Press Confirm Action to update your record.";
		return new VoiceAssistantResponseDto(
				VoiceIntent.MARK_ACTIVITY_COMPLETE, language.getBcp47Tag(), queryText, reply,
				List.of("Target Activity ID: " + act.id(), "Title: " + act.title()),
				"CONFIRMATION_REQUIRED", "Krushi Mitra Crop Service", "/farmer/crops",
				true, "MARK_ACTIVITY_COMPLETE", act.id(), null, summary,
				false, false, Instant.now());
	}

	private VoiceAssistantResponseDto prepareSubmitAdvisorQueryConfirmation(
			AssistantLanguage language, String queryText) {
		String summary = "Send your question to an Agricultural Advisor: \"" + queryText + "\"?";
		String reply = language == AssistantLanguage.KANNADA
				? "ದೃಢೀಕರಣ ಅಗತ್ಯವಿದೆ: ನಿಮ್ಮ ಪ್ರಶ್ನೆಯನ್ನು ಕೃಷಿ ಸಲಹೆಗಾರರಿಗೆ ಕಳುಹಿಸಬೇಕೆ? ದಯವಿಟ್ಟು Confirm ಬಟನ್ ಒತ್ತಿರಿ."
				: "Confirmation required: " + summary + " Press Confirm Action to submit.";
		return new VoiceAssistantResponseDto(
				VoiceIntent.SUBMIT_ADVISOR_QUERY, language.getBcp47Tag(), queryText, reply,
				List.of("Question: " + queryText),
				"CONFIRMATION_REQUIRED", "Krushi Mitra Advisor Service", "/farmer/dashboard#advisor-section",
				true, "SUBMIT_ADVISOR_QUERY", null, queryText, summary,
				false, false, Instant.now());
	}

	private VoiceAssistantResponseDto handleGeneralQuestion(
			Long tenantId, AssistantLanguage language, String queryText) {
		String lower = queryText.toLowerCase(Locale.ROOT);
		List<String> verifiedFacts = new ArrayList<>();

		// 1. Search verified Crop catalogue guidance (ICAR/UAS)
		List<CropCatalogItemDto> crops = cropService.getActiveCropCatalogue();
		for (CropCatalogItemDto crop : crops) {
			if (lower.contains(crop.nameEn().toLowerCase(Locale.ROOT))) {
				verifiedFacts.add(crop.nameEn() + " Fertilizer Guidance: "
						+ (StringUtils.hasText(crop.fertilizerGuidance()) ? crop.fertilizerGuidance() : "Check soil test"));
				verifiedFacts.add(crop.nameEn() + " Irrigation Guidance: "
						+ (StringUtils.hasText(crop.irrigationGuidance()) ? crop.irrigationGuidance() : "Schedule by soil moisture"));
				String reply = language == AssistantLanguage.KANNADA
						? String.format("%s ಕುರಿತು ದೃಢೀಕೃತ ಕೃಷಿ ಮಾಹಿತಿ (%s): ರಸಗೊಬ್ಬರ - %s; ನೀರಾವರಿ - %s. %s",
								StringUtils.hasText(crop.nameKn()) ? crop.nameKn() : crop.nameEn(),
								crop.guidanceSource(), crop.fertilizerGuidance(), crop.irrigationGuidance(), SAFETY_PESTICIDE_NOTE)
						: String.format("Verified guidance for %s (%s): Fertilizer: %s. Irrigation: %s. %s",
								crop.nameEn(), crop.guidanceSource(), crop.fertilizerGuidance(), crop.irrigationGuidance(), SAFETY_PESTICIDE_NOTE);
				return new VoiceAssistantResponseDto(
						VoiceIntent.GENERAL_AGRICULTURE_QUESTION, language.getBcp47Tag(), queryText, reply,
						verifiedFacts, "VERIFIED_REFERENCE", crop.guidanceSource(),
						"/farmer/crops", false, null, null, null, null, false, true, Instant.now());
			}
		}

		// 2. Search verified Disease catalogue
		List<DiseaseCatalogDto> diseases = diseaseService.getActiveDiseaseCatalogue();
		for (DiseaseCatalogDto dc : diseases) {
			if (lower.contains(dc.nameEn().toLowerCase(Locale.ROOT))) {
				verifiedFacts.add(dc.nameEn() + " Symptoms: " + dc.symptoms());
				verifiedFacts.add("Preventive Measures: " + dc.preventiveMeasures());
				verifiedFacts.add("Safety Precautions: " + dc.safetyPrecautions());
				String reply = "Verified Disease Reference (" + dc.referenceSource() + ") for " + dc.nameEn()
						+ ": " + dc.preventiveMeasures() + " " + dc.treatmentGuidance() + " " + dc.safetyPrecautions();
				return new VoiceAssistantResponseDto(
						VoiceIntent.GENERAL_AGRICULTURE_QUESTION, language.getBcp47Tag(), queryText, reply,
						verifiedFacts, "VERIFIED_REFERENCE", dc.referenceSource(),
						"/farmer/diseases", false, null, null, null, null, false, true, Instant.now());
			}
		}

		// 3. Search advisor-published verified articles
		List<AdvisorArticle> articles = advisorArticleRepository
				.findTop5ByTenantIdAndPublishedTrueOrderByPublishedAtDesc(tenantId);
		for (AdvisorArticle art : articles) {
			if (StringUtils.hasText(art.getTitle())
					&& (lower.contains(art.getCategory().toLowerCase(Locale.ROOT))
							|| lower.contains(art.getTitle().toLowerCase(Locale.ROOT)))) {
				verifiedFacts.add("Advisor Article: " + art.getTitle() + " (" + art.getCategory() + ")");
				return new VoiceAssistantResponseDto(
						VoiceIntent.GENERAL_AGRICULTURE_QUESTION, language.getBcp47Tag(), queryText,
						art.getTitle() + ": " + art.getContent(),
						verifiedFacts, "ADVISOR_PUBLISHED_GUIDE", "Agricultural Advisor Guidance",
						"/farmer/dashboard#advisor-section", false, null, null, null, null, false, false, Instant.now());
			}
		}

		// 4. Optional external agronomy LLM (privacy-safe, general query only, disabled by default)
		String externalReply = externalLlmAdapter.askGeneralAgronomyQuestion(queryText, language);
		if (StringUtils.hasText(externalReply)) {
			return new VoiceAssistantResponseDto(
					VoiceIntent.GENERAL_AGRICULTURE_QUESTION, language.getBcp47Tag(), queryText,
					externalReply + " (General guidance — confirm exact field or chemical treatment with your Agricultural Advisor / KVK.)",
					List.of("General AI Guidance (not personal farm data)", SAFETY_PESTICIDE_NOTE),
					"GENERAL_AI_GUIDANCE", "External Agronomy AI + ICAR/KVK Caution",
					"/farmer/dashboard#advisor-section", false, null, null, null, null, false, true, Instant.now());
		}

		// 5. Honest fallback recommending advisor consultation
		String fallbackReply = language == AssistantLanguage.KANNADA
				? "ಈ ಪ್ರಶ್ನೆಗೆ ದೃಢೀಕೃತ ಸ್ಥಳೀಯ ಉತ್ತರ ಲಭ್ಯವಿಲ್ಲ. ಸುರಕ್ಷಿತ ಬೆಳೆ ಮತ್ತು ರಸಗೊಬ್ಬರ/ಕೀಟನಾಶಕ ಸಲಹೆಗಾಗಿ ದಯವಿಟ್ಟು ನಮ್ಮ ಕೃಷಿ ಸಲಹೆಗಾರರು ಅಥವಾ ಹತ್ತಿರದ ಕೃಷಿ ವಿಜ್ಞಾನ ಕೇಂದ್ರ (KVK) ವನ್ನು ಸಂಪರ್ಕಿಸಿ."
				: "I do not have a verified local reference matching that specific question, and I do not invent pesticide or fertilizer dosages. Please ask a qualified Agricultural Advisor or your nearest Krishi Vigyan Kendra (KVK).";
		return new VoiceAssistantResponseDto(
				VoiceIntent.GENERAL_AGRICULTURE_QUESTION, language.getBcp47Tag(), queryText, fallbackReply,
				List.of(SAFETY_PESTICIDE_NOTE, "Trusted references: ICAR, Krishi Vigyan Kendra (KVK), State Agriculture Dept"),
				"ADVISOR_RECOMMENDED", "ICAR / KVK Safety Fallback",
				"/farmer/dashboard#advisor-section", false, null, null, null, null, false, true, Instant.now());
	}

	private VoiceAssistantResponseDto simpleResponse(
			VoiceIntent intent,
			AssistantLanguage language,
			String queryText,
			String replyText,
			List<String> facts,
			String knowledgeType,
			String sourceLabel,
			String actionUrl,
			boolean advisorRecommended) {
		return new VoiceAssistantResponseDto(
				intent, language.getBcp47Tag(), queryText, replyText, facts,
				knowledgeType, sourceLabel, actionUrl,
				false, null, null, null, null, false, advisorRecommended, Instant.now());
	}
}
