package com.krushimitra.service.impl;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.AppConstants;
import com.krushimitra.constants.RoleName;
import com.krushimitra.dto.AiProviderSettingsDto;
import com.krushimitra.dto.AiProviderSettingsRequest;
import com.krushimitra.dto.DiseaseCatalogDto;
import com.krushimitra.dto.DiseaseCatalogRequest;
import com.krushimitra.dto.DiseaseDiagnosisCandidate;
import com.krushimitra.dto.DiseaseIdentificationResultDto;
import com.krushimitra.dto.DiseaseUploadRequest;
import com.krushimitra.dto.ExternalDiseaseAnalysisDto;
import com.krushimitra.entity.AiProviderConfig;
import com.krushimitra.entity.Crop;
import com.krushimitra.entity.DiseaseCatalogItem;
import com.krushimitra.entity.DiseaseRecord;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmField;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.exception.UnauthorizedAccessException;
import com.krushimitra.integration.DiseaseAiProviderAdapter;
import com.krushimitra.integration.HuggingFacePlantDiseaseAdapter;
import com.krushimitra.integration.PlantIdDiseaseAdapter;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.AiProviderConfigRepository;
import com.krushimitra.repository.CropRepository;
import com.krushimitra.repository.DiseaseCatalogRepository;
import com.krushimitra.repository.DiseaseRecordRepository;
import com.krushimitra.repository.FarmFieldRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.service.DiseaseIdentificationService;
import com.krushimitra.service.TenantSubscriptionService;
import com.krushimitra.utils.SecureImageStorageService;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class DiseaseIdentificationServiceImpl implements DiseaseIdentificationService {

	private static final Logger log = LoggerFactory.getLogger(DiseaseIdentificationServiceImpl.class);
	private static final String STANDARD_DISCLAIMER =
			"AI-assisted possibility only — NOT a confirmed diagnosis. "
					+ "Consult a qualified Agricultural Advisor or local KVK before applying any treatment.";

	private final List<DiseaseAiProviderAdapter> aiAdapters;
	private final DiseaseRecordRepository diseaseRecordRepository;
	private final DiseaseCatalogRepository diseaseCatalogRepository;
	private final AiProviderConfigRepository aiProviderConfigRepository;
	private final UserRepository userRepository;
	private final CropRepository cropRepository;
	private final FarmRepository farmRepository;
	private final FarmFieldRepository farmFieldRepository;
	private final SecureImageStorageService imageStorageService;
	private final TenantIsolationGuard tenantIsolationGuard;
	private final AuditLogService auditLogService;
	private final AppProperties appProperties;
	private final TenantSubscriptionService tenantSubscriptionService;
	private final ObjectMapper objectMapper = new ObjectMapper();

	public DiseaseIdentificationServiceImpl(
			List<DiseaseAiProviderAdapter> aiAdapters,
			DiseaseRecordRepository diseaseRecordRepository,
			DiseaseCatalogRepository diseaseCatalogRepository,
			AiProviderConfigRepository aiProviderConfigRepository,
			UserRepository userRepository,
			CropRepository cropRepository,
			FarmRepository farmRepository,
			FarmFieldRepository farmFieldRepository,
			SecureImageStorageService imageStorageService,
			TenantIsolationGuard tenantIsolationGuard,
			AuditLogService auditLogService,
			AppProperties appProperties) {
		this(aiAdapters, diseaseRecordRepository, diseaseCatalogRepository, aiProviderConfigRepository,
				userRepository, cropRepository, farmRepository, farmFieldRepository,
				imageStorageService, tenantIsolationGuard, auditLogService, appProperties, null);
	}

	@Autowired
	public DiseaseIdentificationServiceImpl(
			List<DiseaseAiProviderAdapter> aiAdapters,
			DiseaseRecordRepository diseaseRecordRepository,
			DiseaseCatalogRepository diseaseCatalogRepository,
			AiProviderConfigRepository aiProviderConfigRepository,
			UserRepository userRepository,
			CropRepository cropRepository,
			FarmRepository farmRepository,
			FarmFieldRepository farmFieldRepository,
			SecureImageStorageService imageStorageService,
			TenantIsolationGuard tenantIsolationGuard,
			AuditLogService auditLogService,
			AppProperties appProperties,
			TenantSubscriptionService tenantSubscriptionService) {
		this.aiAdapters = aiAdapters;
		this.diseaseRecordRepository = diseaseRecordRepository;
		this.diseaseCatalogRepository = diseaseCatalogRepository;
		this.aiProviderConfigRepository = aiProviderConfigRepository;
		this.userRepository = userRepository;
		this.cropRepository = cropRepository;
		this.farmRepository = farmRepository;
		this.farmFieldRepository = farmFieldRepository;
		this.imageStorageService = imageStorageService;
		this.tenantIsolationGuard = tenantIsolationGuard;
		this.auditLogService = auditLogService;
		this.appProperties = appProperties;
		this.tenantSubscriptionService = tenantSubscriptionService;
	}

	@Override
	@Transactional
	public DiseaseIdentificationResultDto submitForIdentification(
			Long farmerId,
			MultipartFile imageFile,
			DiseaseUploadRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		if (tenantSubscriptionService != null) {
			tenantSubscriptionService.assertCanRunAiDiseaseScan(tenantId);
		}
		User farmer = userRepository.findByIdAndTenantId(farmerId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Farmer account not found."));

		int maxPerHour = appProperties.getIntegrations().getMaxDiseaseUploadsPerHour();
		long recentCount = diseaseRecordRepository.countByTenantIdAndFarmerIdAndCreatedAtAfter(
				tenantId, farmerId, Instant.now().minus(1, ChronoUnit.HOURS));
		if (recentCount >= maxPerHour) {
			throw new BusinessValidationException(
					"Hourly image upload limit reached (" + maxPerHour + "/hour). Please try again shortly.");
		}

		Crop crop = null;
		if (request.getCropId() != null) {
			crop = cropRepository.findById(request.getCropId())
					.filter(c -> c.getTenantId() == null || c.getTenantId().equals(tenantId))
					.orElseThrow(() -> new ResourceNotFoundException("Selected crop not found."));
		}

		Farm farm = null;
		if (request.getFarmId() != null) {
			farm = farmRepository.findByIdAndTenantIdAndFarmerId(request.getFarmId(), tenantId, farmerId)
					.orElseThrow(() -> new ResourceNotFoundException("Selected farm not found in your account."));
		}

		FarmField field = null;
		if (request.getFieldId() != null) {
			field = farmFieldRepository.findByIdAndTenantIdAndFarmFarmerId(
					request.getFieldId(), tenantId, farmerId)
					.orElseThrow(() -> new ResourceNotFoundException("Selected field not found in your farms."));
			if (farm == null) {
				farm = field.getFarm();
			}
		}

		var stored = imageStorageService.validateAndStore(imageFile, tenantId, farmerId);
		AiProviderConfig activeConfig = resolveEffectiveConfig(tenantId);
		DiseaseAiProviderAdapter adapter = selectAdapter(activeConfig);
		boolean effectiveEnabled = activeConfig.isIdentificationEnabled()
				|| ("NONE".equalsIgnoreCase(activeConfig.getProviderCode()) && adapter != null);

		ExternalDiseaseAnalysisDto analysis = null;
		if (adapter != null && effectiveEnabled) {
			try {
				analysis = adapter.analyze(
						stored.bytes(),
						stored.mimeType(),
						crop != null ? crop.getNameEn() : null,
						request.getSymptomsNotes(),
						activeConfig.getConfidenceThreshold()
				);
			} catch (com.krushimitra.exception.ExternalApiException ex) {
				log.warn("AI disease provider '{}' returned {} ({}): {}",
						adapter.getProviderCode(), ex.getStatusCode(), ex.getCategory(), ex.getUserMessage());
			} catch (Exception ex) {
				log.warn("AI disease provider '{}' failed during analysis: {}",
						adapter.getProviderCode(),
						com.krushimitra.integration.ExternalCredentialSanitizer.redactSecrets(ex.getMessage()));
			}
		}

		DiseaseRecord record = new DiseaseRecord();
		record.setTenantId(tenantId);
		record.setFarmer(farmer);
		record.setCrop(crop);
		record.setFarm(farm);
		record.setField(field);
		record.setImagePath(stored.relativeKey());
		record.setSymptomsNotes(request.getSymptomsNotes());
		record.setDisclaimerText(STANDARD_DISCLAIMER);
		record.setExpertConsultationRecommended(true);

		if (analysis == null) {
			record.setPredictedCondition("Inconclusive — AI Identification Unavailable");
			record.setPredictedConditionKn("ಅನಿರ್ದಿಷ್ಟ — ಕೃಷಿ ಸಲಹೆಗಾರರ ಪರಿಶೀಲನೆ ಶಿಫಾರಸು ಮಾಡಲಾಗಿದೆ");
			record.setPossibleCauses("Automated AI provider is not enabled or temporarily unreachable. No automated diagnosis was generated.");
			record.setPreventiveMeasures("Inspect affected leaves closely, isolate severely infected foliage if appropriate, and submit for Agricultural Advisor review.");
			record.setImageQualityStatus("OK");
			record.setAiProvider(adapter != null ? adapter.getProviderCode() : "NONE");
			record.setAiModelVersion(adapter != null ? adapter.getModelVersion() : "N/A");
			record.setAdvisorReviewRequested(true);
			record.setStatus("PENDING_ADVISOR_REVIEW");
		} else {
			record.setDetectedCropName(analysis.detectedCropName());
			record.setHealthyProbability(analysis.healthyProbabilityPercent());
			record.setImageQualityStatus(analysis.imageQualityOk() ? "OK" : "POOR_QUALITY");
			record.setAiProvider(analysis.providerCode());
			record.setAiModelVersion(analysis.modelVersion());
			record.setDiagnosesJson(serializeCandidates(analysis.candidates()));

			if (analysis.inconclusive() || analysis.candidates().isEmpty()) {
				record.setPredictedCondition("Inconclusive Result — Advisor Review Recommended");
				record.setPredictedConditionKn("ಸ್ಪಷ್ಟ ಫಲಿತಾಂಶ ಲಭ್ಯವಿಲ್ಲ — ಸಲಹೆಗಾರರ ಪರಿಶೀಲನೆ ಅಗತ್ಯ");
				record.setConfidenceScore(analysis.candidates().isEmpty()
						? BigDecimal.ZERO
						: analysis.candidates().get(0).confidencePercent());
				record.setPossibleCauses(analysis.statusMessage());
				record.setPreventiveMeasures("Please capture a clear daylight close-up of the leaf and request Agricultural Advisor review.");
				record.setAdvisorReviewRequested(true);
				record.setStatus("PENDING_ADVISOR_REVIEW");
			} else {
				DiseaseDiagnosisCandidate top = analysis.candidates().get(0);
				record.setPredictedCondition(top.name());
				record.setConfidenceScore(top.confidencePercent());
				DiseaseCatalogItem matched = matchCatalog(top.name());
				if (matched != null) {
					record.setPredictedConditionKn(matched.getNameKn());
					record.setPossibleCauses(matched.getSymptoms());
					record.setPreventiveMeasures(matched.getPreventiveMeasures());
				} else {
					record.setPossibleCauses(StringUtils.hasText(top.description())
							? top.description()
							: analysis.statusMessage());
					record.setPreventiveMeasures("Follow general field hygiene and confirm management steps with an Agricultural Advisor.");
				}
				record.setAdvisorReviewRequested(request.isRequestAdvisorReview());
				record.setStatus(request.isRequestAdvisorReview() ? "PENDING_ADVISOR_REVIEW" : "ANALYZED");
			}
		}

		record = diseaseRecordRepository.save(record);
		auditLogService.log(tenantId, farmerId, RoleName.ROLE_FARMER.name(),
				"DISEASE_IMAGE_SUBMITTED", "DiseaseRecord", String.valueOf(record.getId()), null,
				"Submitted crop disease photo (" + record.getStatus() + ")");
		return toResultDto(record, false);
	}

	@Override
	@Transactional(readOnly = true)
	public List<DiseaseIdentificationResultDto> getFarmerDiseaseHistory(Long farmerId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return diseaseRecordRepository.findAllByTenantIdAndFarmerIdOrderByCreatedAtDesc(tenantId, farmerId)
				.stream()
				.map(r -> toResultDto(r, false))
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public DiseaseIdentificationResultDto getFarmerDiseaseRecord(Long farmerId, Long recordId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		DiseaseRecord record = diseaseRecordRepository.findByIdAndTenantIdAndFarmerId(recordId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Disease record not found in your account."));
		return toResultDto(record, false);
	}

	@Override
	@Transactional
	public DiseaseIdentificationResultDto requestAdvisorReview(Long farmerId, Long recordId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		DiseaseRecord record = diseaseRecordRepository.findByIdAndTenantIdAndFarmerId(recordId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Disease record not found in your account."));
		record.setAdvisorReviewRequested(true);
		if (!"REVIEWED".equals(record.getStatus())) {
			record.setStatus("PENDING_ADVISOR_REVIEW");
		}
		record = diseaseRecordRepository.save(record);
		return toResultDto(record, false);
	}

	@Override
	@Transactional(readOnly = true)
	public AuthorizedImage loadAuthorizedImageForFarmer(Long farmerId, Long recordId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		DiseaseRecord record = diseaseRecordRepository.findByIdAndTenantIdAndFarmerId(recordId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Disease image not found in your account."));
		return new AuthorizedImage(
				imageStorageService.loadImageBytes(record.getImagePath()),
				imageStorageService.detectContentType(record.getImagePath()));
	}

	@Override
	@Transactional(readOnly = true)
	public AuthorizedImage loadAuthorizedImageForAdvisor(Long advisorId, Long recordId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		DiseaseRecord record = diseaseRecordRepository.findByIdAndTenantId(recordId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Disease record not found in your organization."));
		if (record.getAssignedAdvisor() != null && !record.getAssignedAdvisor().getId().equals(advisorId)) {
			throw new UnauthorizedAccessException("This disease record is assigned to another advisor.");
		}
		return new AuthorizedImage(
				imageStorageService.loadImageBytes(record.getImagePath()),
				imageStorageService.detectContentType(record.getImagePath()));
	}

	@Override
	@Transactional(readOnly = true)
	public List<DiseaseCatalogDto> getActiveDiseaseCatalogue() {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return diseaseCatalogRepository.findActiveForTenant(tenantId).stream()
				.map(this::toCatalogDto)
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public Page<DiseaseCatalogDto> getManageableDiseaseCatalogue(int page, int size) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return diseaseCatalogRepository.findManageableForTenant(
				tenantId, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)))
				.map(this::toCatalogDto);
	}

	@Override
	@Transactional
	public DiseaseCatalogDto createDiseaseCatalogEntry(DiseaseCatalogRequest request, Long adminUserId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		if (diseaseCatalogRepository.findByDiseaseCodeIgnoreCase(request.getDiseaseCode().trim()).isPresent()) {
			throw new BusinessValidationException("Disease code already exists.");
		}
		Crop crop = null;
		if (request.getCropId() != null) {
			crop = cropRepository.findById(request.getCropId()).orElse(null);
		}
		DiseaseCatalogItem item = new DiseaseCatalogItem();
		item.setTenantId(AppConstants.DEFAULT_TENANT_ID.equals(tenantId) ? null : tenantId);
		item.setDiseaseCode(request.getDiseaseCode().trim().toUpperCase());
		item.setCrop(crop);
		item.setNameEn(request.getNameEn().trim());
		item.setNameKn(request.getNameKn());
		item.setSymptoms(request.getSymptoms().trim());
		item.setPreventiveMeasures(request.getPreventiveMeasures().trim());
		item.setCropManagementGuidance(request.getCropManagementGuidance().trim());
		item.setTreatmentGuidance(request.getTreatmentGuidance().trim());
		item.setSafetyPrecautions(request.getSafetyPrecautions().trim());
		item.setReferenceSource(request.getReferenceSource().trim());
		item.setActive(true);
		item = diseaseCatalogRepository.save(item);

		auditLogService.log(tenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
				"DISEASE_CATALOG_CREATED", "DiseaseCatalogItem", String.valueOf(item.getId()), null,
				"Added disease guidance: " + item.getNameEn());
		return toCatalogDto(item);
	}

	@Override
	@Transactional(readOnly = true)
	public AiProviderSettingsDto getAiProviderSettings() {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		AiProviderConfig cfg = resolveEffectiveConfig(tenantId);
		boolean plantIdKey = appProperties.getIntegrations().isDiseasePlantidEnabled()
				&& appProperties.getIntegrations().resolvePlantIdApiKey() != null;
		boolean hfKey = appProperties.getIntegrations().isDiseaseHfEnabled()
				&& appProperties.getIntegrations().resolveHuggingFaceApiKey() != null;
		DiseaseAiProviderAdapter fallbackAdapter = selectAdapter(cfg);
		boolean effectiveEnabled = cfg.isIdentificationEnabled()
				|| ("NONE".equalsIgnoreCase(cfg.getProviderCode()) && fallbackAdapter != null);
		String effectiveProvider = ("NONE".equalsIgnoreCase(cfg.getProviderCode()) && fallbackAdapter != null)
				? fallbackAdapter.getProviderCode()
				: cfg.getProviderCode();
		return new AiProviderSettingsDto(
				effectiveProvider,
				effectiveEnabled,
				cfg.getConfidenceThreshold(),
				plantIdKey,
				hfKey
		);
	}

	@Override
	@Transactional
	public AiProviderSettingsDto updateAiProviderSettings(AiProviderSettingsRequest request, Long adminUserId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		AiProviderConfig cfg = aiProviderConfigRepository.findFirstByTenantIdOrderByIdDesc(tenantId)
				.orElseGet(() -> {
					AiProviderConfig c = new AiProviderConfig();
					c.setTenantId(tenantId);
					return c;
				});
		cfg.setProviderCode(request.getProviderCode().trim().toUpperCase());
		cfg.setIdentificationEnabled(request.isIdentificationEnabled());
		cfg.setConfidenceThreshold(request.getConfidenceThreshold());
		cfg.setUpdatedByUserId(adminUserId);
		aiProviderConfigRepository.save(cfg);

		auditLogService.log(tenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
				"AI_PROVIDER_CONFIG_UPDATED", "AiProviderConfig", String.valueOf(cfg.getId()), null,
				"Updated AI provider=" + cfg.getProviderCode() + ", enabled=" + cfg.isIdentificationEnabled());
		return getAiProviderSettings();
	}

	private AiProviderConfig resolveEffectiveConfig(Long tenantId) {
		return aiProviderConfigRepository.findFirstByTenantIdOrderByIdDesc(tenantId)
				.or(() -> aiProviderConfigRepository.findFirstByTenantIdIsNullOrderByIdDesc())
				.orElseGet(() -> {
					AiProviderConfig def = new AiProviderConfig();
					def.setProviderCode("NONE");
					def.setIdentificationEnabled(false);
					def.setConfidenceThreshold(BigDecimal.valueOf(appProperties.getIntegrations().getDiseaseMinConfidence()));
					return def;
				});
	}

	private DiseaseAiProviderAdapter selectAdapter(AiProviderConfig cfg) {
		if (!cfg.isIdentificationEnabled() || "NONE".equalsIgnoreCase(cfg.getProviderCode())) {
			return aiAdapters.stream().filter(DiseaseAiProviderAdapter::isEnabled).findFirst().orElse(null);
		}
		return aiAdapters.stream()
				.filter(a -> a.getProviderCode().equalsIgnoreCase(cfg.getProviderCode()) && a.isEnabled())
				.findFirst()
				.orElse(null);
	}

	private DiseaseCatalogItem matchCatalog(String conditionName) {
		if (!StringUtils.hasText(conditionName)) {
			return null;
		}
		return diseaseCatalogRepository.findFirstByNameEnContainingIgnoreCaseAndActiveTrue(conditionName.trim())
				.orElse(null);
	}

	private String serializeCandidates(List<DiseaseDiagnosisCandidate> candidates) {
		try {
			return objectMapper.writeValueAsString(candidates);
		} catch (Exception ex) {
			return "[]";
		}
	}

	private List<DiseaseDiagnosisCandidate> deserializeCandidates(String json) {
		if (!StringUtils.hasText(json)) {
			return List.of();
		}
		try {
			return objectMapper.readValue(json, new TypeReference<List<DiseaseDiagnosisCandidate>>() {
			});
		} catch (Exception ex) {
			return List.of();
		}
	}

	private DiseaseIdentificationResultDto toResultDto(DiseaseRecord r, boolean advisorView) {
		DiseaseCatalogItem catalog = matchCatalog(r.getPredictedCondition());
		String imageUrl = advisorView
				? "/advisor/disease-images/" + r.getId()
				: "/farmer/disease-images/" + r.getId();

		return new DiseaseIdentificationResultDto(
				r.getId(),
				r.getCrop() != null ? r.getCrop().getNameEn() : "General Crop",
				r.getFarm() != null ? r.getFarm().getName() : null,
				r.getField() != null ? r.getField().getName() : null,
				r.getDetectedCropName(),
				r.getPredictedCondition(),
				r.getPredictedConditionKn(),
				r.getConfidenceScore(),
				r.getHealthyProbability(),
				r.getImageQualityStatus(),
				deserializeCandidates(r.getDiagnosesJson()),
				r.getSymptomsNotes(),
				r.getPossibleCauses(),
				r.getPreventiveMeasures(),
				catalog != null ? catalog.getCropManagementGuidance() : "Monitor field weekly and maintain field hygiene.",
				catalog != null ? catalog.getTreatmentGuidance() : "Consult an Agricultural Advisor or local KVK for verified treatment.",
				catalog != null ? catalog.getSafetyPrecautions() : "Wear protective gear during any field application.",
				catalog != null ? catalog.getReferenceSource() : "General Agricultural Reference",
				r.getDisclaimerText(),
				r.isExpertConsultationRecommended(),
				r.getAiProvider(),
				r.getAiModelVersion(),
				r.getStatus(),
				r.getAdvisorNotes(),
				r.getFinalGuidance(),
				r.isAdvisorReviewRequested(),
				r.isAdditionalPhotoRequested(),
				r.getCreatedAt(),
				r.getReviewedAt(),
				imageUrl
		);
	}

	private DiseaseCatalogDto toCatalogDto(DiseaseCatalogItem d) {
		return new DiseaseCatalogDto(
				d.getId(), d.getDiseaseCode(), d.getCrop() != null ? d.getCrop().getNameEn() : "All Crops",
				d.getNameEn(), d.getNameKn(), d.getSymptoms(), d.getPreventiveMeasures(),
				d.getTreatmentGuidance(), d.getSafetyPrecautions(), d.getReferenceSource(), d.isActive());
	}
}
