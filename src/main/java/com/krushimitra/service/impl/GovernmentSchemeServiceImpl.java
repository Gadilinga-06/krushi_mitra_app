package com.krushimitra.service.impl;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.krushimitra.constants.AppConstants;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.SchemeApplicationStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.dto.FarmerEligibilityProfileDto;
import com.krushimitra.dto.FarmerEligibilityProfileRequest;
import com.krushimitra.dto.GovernmentSchemeRequest;
import com.krushimitra.dto.SchemeApplicationDto;
import com.krushimitra.dto.SchemeApplicationRequest;
import com.krushimitra.dto.SchemeCatalogSummaryDto;
import com.krushimitra.dto.SchemeCompletenessStatsDto;
import com.krushimitra.dto.SchemeDetailDto;
import com.krushimitra.dto.SchemeDocumentDto;
import com.krushimitra.dto.SchemeEligibilityEvaluationDto;
import com.krushimitra.entity.CropCycle;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmerProfile;
import com.krushimitra.entity.FarmerSchemeApplication;
import com.krushimitra.entity.FarmerSchemeDocument;
import com.krushimitra.entity.GovernmentScheme;
import com.krushimitra.entity.Notification;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.integration.MySchemeIntegrationAdapter;
import com.krushimitra.integration.MySchemeIntegrationAdapter.ExternalSchemeSummary;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.CropCycleRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerProfileRepository;
import com.krushimitra.repository.FarmerSchemeApplicationRepository;
import com.krushimitra.repository.FarmerSchemeDocumentRepository;
import com.krushimitra.repository.GovernmentSchemeRepository;
import com.krushimitra.repository.NotificationRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.service.GovernmentSchemeService;
import com.krushimitra.service.SchemeEligibilityService;
import com.krushimitra.utils.DateTimeUtils;
import com.krushimitra.utils.SecureDocumentStorageService;

@Service
public class GovernmentSchemeServiceImpl implements GovernmentSchemeService {

	private static final String MANUAL_SUBMISSION_NOTICE =
			"Krushi Mitra records your application checklist and reference number locally. "
					+ "Official applications must be submitted directly on the linked government portal or authorized CSC/RSK.";

	private final GovernmentSchemeRepository schemeRepository;
	private final FarmerProfileRepository farmerProfileRepository;
	private final FarmRepository farmRepository;
	private final CropCycleRepository cropCycleRepository;
	private final FarmerSchemeApplicationRepository applicationRepository;
	private final FarmerSchemeDocumentRepository documentRepository;
	private final UserRepository userRepository;
	private final NotificationRepository notificationRepository;
	private final SchemeEligibilityService eligibilityService;
	private final SecureDocumentStorageService documentStorageService;
	private final TenantIsolationGuard tenantIsolationGuard;
	private final AuditLogService auditLogService;
	private final MySchemeIntegrationAdapter mySchemeIntegrationAdapter;

	public GovernmentSchemeServiceImpl(
			GovernmentSchemeRepository schemeRepository,
			FarmerProfileRepository farmerProfileRepository,
			FarmRepository farmRepository,
			CropCycleRepository cropCycleRepository,
			FarmerSchemeApplicationRepository applicationRepository,
			FarmerSchemeDocumentRepository documentRepository,
			UserRepository userRepository,
			NotificationRepository notificationRepository,
			SchemeEligibilityService eligibilityService,
			SecureDocumentStorageService documentStorageService,
			TenantIsolationGuard tenantIsolationGuard,
			AuditLogService auditLogService) {
		this(schemeRepository, farmerProfileRepository, farmRepository, cropCycleRepository,
				applicationRepository, documentRepository, userRepository, notificationRepository,
				eligibilityService, documentStorageService, tenantIsolationGuard, auditLogService, null);
	}

	@Autowired
	public GovernmentSchemeServiceImpl(
			GovernmentSchemeRepository schemeRepository,
			FarmerProfileRepository farmerProfileRepository,
			FarmRepository farmRepository,
			CropCycleRepository cropCycleRepository,
			FarmerSchemeApplicationRepository applicationRepository,
			FarmerSchemeDocumentRepository documentRepository,
			UserRepository userRepository,
			NotificationRepository notificationRepository,
			SchemeEligibilityService eligibilityService,
			SecureDocumentStorageService documentStorageService,
			TenantIsolationGuard tenantIsolationGuard,
			AuditLogService auditLogService,
			MySchemeIntegrationAdapter mySchemeIntegrationAdapter) {
		this.schemeRepository = schemeRepository;
		this.farmerProfileRepository = farmerProfileRepository;
		this.farmRepository = farmRepository;
		this.cropCycleRepository = cropCycleRepository;
		this.applicationRepository = applicationRepository;
		this.documentRepository = documentRepository;
		this.userRepository = userRepository;
		this.notificationRepository = notificationRepository;
		this.eligibilityService = eligibilityService;
		this.documentStorageService = documentStorageService;
		this.tenantIsolationGuard = tenantIsolationGuard;
		this.auditLogService = auditLogService;
		this.mySchemeIntegrationAdapter = mySchemeIntegrationAdapter;
	}

	@Override
	@Transactional(readOnly = true)
	public FarmerEligibilityProfileDto getFarmerEligibilityProfile(Long farmerId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		FarmerContext ctx = buildFarmerContext(tenantId, farmerId);
		return toProfileDto(ctx);
	}

	@Override
	@Transactional
	public FarmerEligibilityProfileDto updateFarmerEligibilityProfile(Long farmerId, FarmerEligibilityProfileRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User farmer = userRepository.findByIdAndTenantId(farmerId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Farmer account not found."));

		FarmerProfile profile = farmerProfileRepository.findByUserIdAndTenantId(farmerId, tenantId)
				.orElseGet(() -> {
					FarmerProfile p = new FarmerProfile();
					p.setTenantId(tenantId);
					p.setUser(farmer);
					return p;
				});

		profile.setState(request.getState().trim());
		profile.setDistrict(trimOrNull(request.getDistrict()));
		profile.setVillage(trimOrNull(request.getVillage()));
		profile.setLandholdingCategory(trimUpperOrNull(request.getLandholdingCategory()));
		if (request.getTotalLandAcres() != null) {
			profile.setTotalLandAcres(request.getTotalLandAcres());
		}
		profile.setOwnershipStatus(trimUpperOrNull(request.getOwnershipStatus()));
		profile.setPrimaryFarmingActivity(trimUpperOrNull(request.getPrimaryFarmingActivity()));
		profile.setPrimaryCrops(trimOrNull(request.getPrimaryCrops()));
		profile.setSocialCategory(trimUpperOrNull(request.getSocialCategory()));
		profile.setAnnualIncomeRange(trimUpperOrNull(request.getAnnualIncomeRange()));
		profile.setIrrigationAvailableExplicit(request.getIrrigationAvailable());
		if (request.getIrrigationAvailable() != null) {
			profile.setIrrigationAccess(request.getIrrigationAvailable());
		}
		profile.setHasBankAccount(request.getHasBankAccount());
		profile.setHasAadhaar(request.getHasAadhaar());
		profile.setHasFruitsId(request.getHasFruitsId());
		farmerProfileRepository.save(profile);

		auditLogService.log(tenantId, farmerId, RoleName.ROLE_FARMER.name(),
				"ELIGIBILITY_PROFILE_UPDATED", "FarmerProfile", String.valueOf(profile.getId()), null,
				"Updated scheme eligibility profile (" + profile.getState() + ")");

		return toProfileDto(buildFarmerContext(tenantId, farmerId));
	}

	@Override
	@Transactional(readOnly = true)
	public List<SchemeCatalogSummaryDto> searchAndRecommendSchemes(
			Long farmerId,
			String query,
			String state,
			String category,
			String department,
			String crop) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		FarmerContext ctx = buildFarmerContext(tenantId, farmerId);
		Map<Long, String> appStatusByScheme = applicationRepository
				.findAllByTenantIdAndFarmerIdOrderByUpdatedAtDesc(tenantId, farmerId).stream()
				.collect(Collectors.toMap(
						a -> a.getScheme().getId(),
						FarmerSchemeApplication::getStatus,
						(a, b) -> a,
						LinkedHashMap::new
				));

		List<GovernmentScheme> schemes = schemeRepository.findAllAvailableForTenant(tenantId);
		String qLower = StringUtils.hasText(query) ? query.trim().toLowerCase(Locale.ROOT) : null;
		String stateFilter = trimOrNull(state);
		String catFilter = trimOrNull(category);
		String deptFilter = trimOrNull(department);
		String cropFilter = trimOrNull(crop);

		return schemes.stream()
				.filter(s -> qLower == null || matchesSearch(s, qLower))
				.filter(s -> stateFilter == null || matchesStateFilter(s, stateFilter))
				.filter(s -> catFilter == null || s.getCategory().equalsIgnoreCase(catFilter))
				.filter(s -> deptFilter == null || s.getDepartment().toLowerCase(Locale.ROOT)
						.contains(deptFilter.toLowerCase(Locale.ROOT)))
				.filter(s -> cropFilter == null || !StringUtils.hasText(s.getEligibleCrops())
						|| s.getEligibleCrops().toLowerCase(Locale.ROOT).contains(cropFilter.toLowerCase(Locale.ROOT)))
				.map(s -> {
					SchemeEligibilityEvaluationDto eval = evaluateScheme(s, ctx);
					return toCatalogSummary(s, eval, appStatusByScheme.get(s.getId()));
				})
				.sorted(Comparator
						.comparingInt((SchemeCatalogSummaryDto d) -> d.evaluation() != null
								? -d.evaluation().suitabilityScore() : 0)
						.thenComparing(SchemeCatalogSummaryDto::titleEn, String.CASE_INSENSITIVE_ORDER))
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public SchemeDetailDto getSchemeDetailsForFarmer(Long farmerId, Long schemeId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		GovernmentScheme scheme = schemeRepository.findAccessibleScheme(schemeId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Government scheme not found."));
		FarmerContext ctx = buildFarmerContext(tenantId, farmerId);
		SchemeEligibilityEvaluationDto eval = evaluateScheme(scheme, ctx);

		FarmerSchemeApplication app = applicationRepository
				.findByTenantIdAndFarmerIdAndSchemeId(tenantId, farmerId, schemeId)
				.orElse(null);
		List<SchemeDocumentDto> docs = documentRepository
				.findAllByTenantIdAndFarmerIdAndSchemeIdOrderByCreatedAtDesc(tenantId, farmerId, schemeId)
				.stream()
				.map(this::toDocumentDto)
				.toList();

		SchemeApplicationDto appDto = app != null ? toApplicationDto(app, docs.size()) : null;
		return new SchemeDetailDto(
				scheme.getId(),
				scheme.getSchemeCode(),
				scheme.getTitleEn(),
				scheme.getTitleKn(),
				scheme.getLevel(),
				scheme.getStateName(),
				scheme.getApplicableDistricts(),
				scheme.getEligibleCrops(),
				scheme.getMinLandAcres(),
				scheme.getMaxLandAcres(),
				scheme.getRequiresLandOwnership(),
				scheme.getRequiresIrrigation(),
				scheme.getRequiredFarmingActivities(),
				scheme.isRequiresFruitsId(),
				scheme.isRequiresBankAccount(),
				scheme.getCategory(),
				scheme.getDepartment(),
				scheme.getSummary(),
				scheme.getSummaryKn(),
				scheme.getEligibility(),
				scheme.getEligibilityKn(),
				scheme.getBenefitsEn(),
				scheme.getBenefitsKn(),
				scheme.getRequiredDocuments(),
				scheme.getRequiredDocumentsKn(),
				scheme.getApplicationProcess(),
				scheme.getApplicationProcessKn(),
				scheme.getOfficialUrl(),
				scheme.getOfficialSourceName(),
				scheme.getAnnouncementDate(),
				scheme.getDeadlineDate(),
				scheme.getLastVerifiedDate(),
				scheme.getSchemeStatus(),
				scheme.isEligibilityVerified(),
				scheme.isActive(),
				eval,
				appDto,
				docs,
				false,
				MANUAL_SUBMISSION_NOTICE
		);
	}

	@Override
	@Transactional(readOnly = true)
	public List<SchemeApplicationDto> getFarmerApplications(Long farmerId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return applicationRepository.findAllByTenantIdAndFarmerIdOrderByUpdatedAtDesc(tenantId, farmerId)
				.stream()
				.map(a -> {
					long docCount = documentRepository.countByTenantIdAndFarmerIdAndSchemeId(
							tenantId, farmerId, a.getScheme().getId());
					return toApplicationDto(a, docCount);
				})
				.toList();
	}

	@Override
	@Transactional
	public SchemeApplicationDto saveOrUpdateApplication(
			Long farmerId,
			Long schemeId,
			SchemeApplicationRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User farmer = userRepository.findByIdAndTenantId(farmerId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Farmer account not found."));
		GovernmentScheme scheme = schemeRepository.findAccessibleScheme(schemeId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Government scheme not found."));

		SchemeApplicationStatus targetStatus;
		try {
			targetStatus = SchemeApplicationStatus.valueOf(request.getStatus().trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException ex) {
			throw new BusinessValidationException("Unsupported scheme application tracking status.");
		}

		FarmerSchemeApplication app = applicationRepository
				.findByTenantIdAndFarmerIdAndSchemeId(tenantId, farmerId, schemeId)
				.orElseGet(() -> {
					FarmerSchemeApplication created = new FarmerSchemeApplication();
					created.setTenantId(tenantId);
					created.setFarmer(farmer);
					created.setScheme(scheme);
					return created;
				});

		String previousStatus = app.getId() != null ? app.getStatus() : null;
		app.setStatus(targetStatus.name());
		app.setReferenceNumber(trimOrNull(request.getReferenceNumber()));
		app.setSubmissionDate(request.getSubmissionDate());
		app.setFollowUpDate(request.getFollowUpDate());
		app.setNotes(trimOrNull(request.getNotes()));
		app = applicationRepository.save(app);

		if (previousStatus == null || !previousStatus.equals(app.getStatus())) {
			notifyIfNotRecent(
					tenantId,
					farmer,
					"SCHEME_STATUS_UPDATED",
					"Scheme Status: " + scheme.getTitleEn() + " -> " + targetStatus.getDisplayLabel(),
					"Application tracking updated to " + targetStatus.getDisplayLabel()
							+ (app.getFollowUpDate() != null ? " (Follow-up: " + app.getFollowUpDate() + ")" : ""),
					"/farmer/schemes/" + schemeId
			);
		}

		long docCount = documentRepository.countByTenantIdAndFarmerIdAndSchemeId(tenantId, farmerId, schemeId);
		return toApplicationDto(app, docCount);
	}

	@Override
	@Transactional(readOnly = true)
	public List<SchemeDocumentDto> getFarmerDocuments(Long farmerId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return documentRepository.findAllByTenantIdAndFarmerIdOrderByCreatedAtDesc(tenantId, farmerId)
				.stream()
				.map(this::toDocumentDto)
				.toList();
	}

	@Override
	@Transactional
	public SchemeDocumentDto uploadSupportingDocument(
			Long farmerId,
			Long schemeId,
			String documentType,
			String documentLabel,
			MultipartFile file) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User farmer = userRepository.findByIdAndTenantId(farmerId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Farmer account not found."));

		GovernmentScheme scheme = null;
		FarmerSchemeApplication application = null;
		if (schemeId != null) {
			scheme = schemeRepository.findAccessibleScheme(schemeId, tenantId)
					.orElseThrow(() -> new ResourceNotFoundException("Government scheme not found."));
			application = applicationRepository
					.findByTenantIdAndFarmerIdAndSchemeId(tenantId, farmerId, schemeId)
					.orElse(null);
		}

		String normalizedType = StringUtils.hasText(documentType)
				? documentType.trim().toUpperCase(Locale.ROOT)
				: "OTHER";
		String safeLabel = StringUtils.hasText(documentLabel)
				? documentLabel.trim()
				: normalizedType.replace('_', ' ');

		var stored = documentStorageService.validateEncryptAndStore(file, tenantId, farmerId);
		FarmerSchemeDocument doc = new FarmerSchemeDocument();
		doc.setTenantId(tenantId);
		doc.setFarmer(farmer);
		doc.setScheme(scheme);
		doc.setApplication(application);
		doc.setDocumentType(normalizedType);
		doc.setDocumentLabel(safeLabel);
		doc.setOriginalFilename(stored.originalFilename());
		doc.setContentType(stored.contentType());
		doc.setFileSizeBytes(stored.fileSizeBytes());
		doc.setStorageKey(stored.storageKey());
		doc.setEncrypted(true);
		doc.setEncryptionIv(stored.encryptionIvBase64());
		doc = documentRepository.save(doc);

		auditLogService.log(tenantId, farmerId, RoleName.ROLE_FARMER.name(),
				"SCHEME_DOCUMENT_UPLOADED", "FarmerSchemeDocument", String.valueOf(doc.getId()), null,
				"Uploaded private scheme document type=" + doc.getDocumentType());
		return toDocumentDto(doc);
	}

	@Override
	@Transactional(readOnly = true)
	public AuthorizedDocument loadAuthorizedDocument(Long farmerId, Long documentId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		FarmerSchemeDocument doc = documentRepository.findByIdAndTenantIdAndFarmerId(documentId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Document not found in your vault."));
		byte[] bytes = documentStorageService.loadAndDecrypt(
				doc.getStorageKey(), doc.isEncrypted(), doc.getEncryptionIv());
		return new AuthorizedDocument(bytes, doc.getContentType(), doc.getOriginalFilename());
	}

	@Override
	@Transactional
	public void deleteFarmerDocument(Long farmerId, Long documentId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		FarmerSchemeDocument doc = documentRepository.findByIdAndTenantIdAndFarmerId(documentId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Document not found in your vault."));
		String storageKey = doc.getStorageKey();
		documentRepository.delete(doc);
		documentStorageService.deleteIfExists(storageKey);

		auditLogService.log(tenantId, farmerId, RoleName.ROLE_FARMER.name(),
				"SCHEME_DOCUMENT_DELETED", "FarmerSchemeDocument", String.valueOf(documentId), null,
				"Deleted private scheme document securely");
	}

	@Override
	@Transactional(readOnly = true)
	public List<SchemeCatalogSummaryDto> getAllSchemesForAdmin() {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return schemeRepository.findManageableSchemesForTenant(
						tenantId, org.springframework.data.domain.PageRequest.of(0, 100))
				.getContent()
				.stream()
				.map(s -> toCatalogSummary(s, null, null))
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public GovernmentSchemeRequest getSchemeFormForAdminEdit(Long schemeId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		GovernmentScheme s = schemeRepository.findAccessibleScheme(schemeId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Scheme not found."));
		GovernmentSchemeRequest req = new GovernmentSchemeRequest();
		req.setSchemeCode(s.getSchemeCode());
		req.setTitleEn(s.getTitleEn());
		req.setTitleKn(s.getTitleKn());
		req.setLevel(s.getLevel());
		req.setStateName(s.getStateName());
		req.setApplicableDistricts(s.getApplicableDistricts());
		req.setEligibleCrops(s.getEligibleCrops());
		req.setMinLandAcres(s.getMinLandAcres());
		req.setMaxLandAcres(s.getMaxLandAcres());
		req.setRequiresLandOwnership(s.getRequiresLandOwnership());
		req.setRequiresIrrigation(s.getRequiresIrrigation());
		req.setRequiredFarmingActivities(s.getRequiredFarmingActivities());
		req.setRequiresFruitsId(s.isRequiresFruitsId());
		req.setRequiresBankAccount(s.isRequiresBankAccount());
		req.setCategory(s.getCategory());
		req.setDepartment(s.getDepartment());
		req.setSummary(s.getSummary());
		req.setSummaryKn(s.getSummaryKn());
		req.setEligibility(s.getEligibility());
		req.setEligibilityKn(s.getEligibilityKn());
		req.setRequiredDocuments(s.getRequiredDocuments());
		req.setRequiredDocumentsKn(s.getRequiredDocumentsKn());
		req.setApplicationProcess(s.getApplicationProcess());
		req.setApplicationProcessKn(s.getApplicationProcessKn());
		req.setBenefitsEn(s.getBenefitsEn());
		req.setBenefitsKn(s.getBenefitsKn());
		req.setOfficialUrl(s.getOfficialUrl());
		req.setOfficialSourceName(s.getOfficialSourceName());
		req.setAnnouncementDate(s.getAnnouncementDate());
		req.setDeadlineDate(s.getDeadlineDate());
		req.setLastVerifiedDate(s.getLastVerifiedDate());
		req.setSchemeStatus(s.getSchemeStatus());
		req.setEligibilityVerified(s.isEligibilityVerified());
		return req;
	}

	@Override
	@Transactional(readOnly = true)
	public SchemeCompletenessStatsDto getSchemeCompletenessStats() {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		List<GovernmentScheme> all = schemeRepository.findManageableSchemesForTenant(
				tenantId, org.springframework.data.domain.PageRequest.of(0, 500)).getContent();
		LocalDate staleCutoff = DateTimeUtils.todayIst().minusDays(180);

		long total = all.size();
		long active = all.stream().filter(s -> s.isActive() && "ACTIVE".equalsIgnoreCase(s.getSchemeStatus())).count();
		long verified = all.stream().filter(GovernmentScheme::isEligibilityVerified).count();
		long kannada = all.stream().filter(s -> StringUtils.hasText(s.getTitleKn())).count();
		long needsReverification = all.stream()
				.filter(s -> s.getLastVerifiedDate() == null || s.getLastVerifiedDate().isBefore(staleCutoff))
				.count();
		return new SchemeCompletenessStatsDto(total, active, verified, kannada, needsReverification);
	}

	@Override
	@Transactional
	public SchemeCatalogSummaryDto createOrUpdateSchemeByAdmin(
			Long schemeId,
			GovernmentSchemeRequest request,
			Long adminUserId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		boolean isNew = schemeId == null;
		GovernmentScheme scheme = isNew
				? new GovernmentScheme()
				: schemeRepository.findAccessibleScheme(schemeId, tenantId)
						.orElseThrow(() -> new ResourceNotFoundException("Government scheme not found."));

		if (isNew) {
			scheme.setTenantId(AppConstants.DEFAULT_TENANT_ID.equals(tenantId) ? null : tenantId);
			if (StringUtils.hasText(request.getSchemeCode())
					&& schemeRepository.existsBySchemeCodeIgnoreCase(request.getSchemeCode().trim())) {
				throw new BusinessValidationException("Scheme code already exists.");
			}
		}

		scheme.setSchemeCode(trimUpperOrNull(request.getSchemeCode()));
		scheme.setTitleEn(request.getTitleEn().trim());
		scheme.setTitleKn(trimOrNull(request.getTitleKn()));
		scheme.setLevel(request.getLevel().trim().toUpperCase(Locale.ROOT));
		scheme.setStateName(trimOrNull(request.getStateName()));
		scheme.setApplicableDistricts(trimOrNull(request.getApplicableDistricts()));
		scheme.setEligibleCrops(trimOrNull(request.getEligibleCrops()));
		scheme.setMinLandAcres(request.getMinLandAcres());
		scheme.setMaxLandAcres(request.getMaxLandAcres());
		scheme.setRequiresLandOwnership(request.getRequiresLandOwnership());
		scheme.setRequiresIrrigation(request.getRequiresIrrigation());
		scheme.setRequiredFarmingActivities(trimUpperOrNull(request.getRequiredFarmingActivities()));
		scheme.setRequiresFruitsId(request.isRequiresFruitsId());
		scheme.setRequiresBankAccount(request.isRequiresBankAccount());
		scheme.setCategory(request.getCategory().trim());
		scheme.setDepartment(StringUtils.hasText(request.getDepartment())
				? request.getDepartment().trim() : "Department of Agriculture");
		scheme.setSummary(request.getSummary().trim());
		scheme.setSummaryKn(trimOrNull(request.getSummaryKn()));
		scheme.setEligibility(request.getEligibility().trim());
		scheme.setEligibilityKn(trimOrNull(request.getEligibilityKn()));
		scheme.setRequiredDocuments(request.getRequiredDocuments().trim());
		scheme.setRequiredDocumentsKn(trimOrNull(request.getRequiredDocumentsKn()));
		scheme.setApplicationProcess(request.getApplicationProcess().trim());
		scheme.setApplicationProcessKn(trimOrNull(request.getApplicationProcessKn()));
		scheme.setBenefitsEn(trimOrNull(request.getBenefitsEn()));
		scheme.setBenefitsKn(trimOrNull(request.getBenefitsKn()));
		scheme.setOfficialUrl(request.getOfficialUrl().trim());
		scheme.setOfficialSourceName(StringUtils.hasText(request.getOfficialSourceName())
				? request.getOfficialSourceName().trim() : "Official Government Portal");
		scheme.setAnnouncementDate(request.getAnnouncementDate());
		scheme.setDeadlineDate(request.getDeadlineDate());
		scheme.setLastVerifiedDate(request.getLastVerifiedDate() != null
				? request.getLastVerifiedDate() : DateTimeUtils.todayIst());
		String status = StringUtils.hasText(request.getSchemeStatus())
				? request.getSchemeStatus().trim().toUpperCase(Locale.ROOT) : "ACTIVE";
		scheme.setSchemeStatus(status);
		scheme.setEligibilityVerified(request.isEligibilityVerified());
		scheme.setActive(!"ARCHIVED".equals(status));

		scheme = schemeRepository.save(scheme);
		String action = isNew ? "SCHEME_CREATED" : "SCHEME_UPDATED";
		auditLogService.log(tenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
				action, "GovernmentScheme", String.valueOf(scheme.getId()), null,
				(isNew ? "Created " : "Updated ") + "scheme " + scheme.getTitleEn()
						+ " (status=" + scheme.getSchemeStatus() + ")");

		if (isNew && scheme.isActive() && "ACTIVE".equalsIgnoreCase(scheme.getSchemeStatus())) {
			notifyRelevantFarmersOfNewScheme(tenantId, scheme);
		}
		return toCatalogSummary(scheme, null, null);
	}

	@Override
	@Transactional
	public void updateSchemeStatusByAdmin(Long schemeId, String schemeStatus, boolean active, Long adminUserId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		GovernmentScheme scheme = schemeRepository.findAccessibleScheme(schemeId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Government scheme not found."));
		String normalized = StringUtils.hasText(schemeStatus)
				? schemeStatus.trim().toUpperCase(Locale.ROOT)
				: (active ? "ACTIVE" : "ARCHIVED");
		scheme.setSchemeStatus(normalized);
		scheme.setActive(active && !"ARCHIVED".equals(normalized));
		schemeRepository.save(scheme);

		auditLogService.log(tenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
				"SCHEME_STATUS_CHANGED", "GovernmentScheme", String.valueOf(scheme.getId()), null,
				"Changed scheme status to " + normalized + " (active=" + scheme.isActive() + ")");
	}

	@Override
	public boolean isExternalSchemeSyncEnabled() {
		return mySchemeIntegrationAdapter != null && mySchemeIntegrationAdapter.isEnabled();
	}

	@Override
	@Transactional
	public int syncFromMyScheme(String stateFilter, Long adminUserId) {
		if (!isExternalSchemeSyncEnabled()) {
			return 0;
		}
		List<ExternalSchemeSummary> fetched = mySchemeIntegrationAdapter.fetchAuthorizedAgricultureSchemes(stateFilter);
		if (fetched.isEmpty()) {
			return 0;
		}
		LocalDate today = DateTimeUtils.todayIst();
		int synced = 0;
		for (ExternalSchemeSummary item : fetched) {
			String code = deriveSchemeCode(item);
			GovernmentScheme existing = schemeRepository.findBySchemeCodeIgnoreCase(code).orElse(null);
			if (existing != null) {
				// Non-destructive merge: preserve curated local rules & translations, refresh verification metadata
				existing.setLastVerifiedDate(today);
				if (!StringUtils.hasText(existing.getOfficialUrl()) && StringUtils.hasText(item.officialUrl())) {
					existing.setOfficialUrl(item.officialUrl());
				}
				if (!StringUtils.hasText(existing.getDepartment()) && StringUtils.hasText(item.department())) {
					existing.setDepartment(item.department());
				}
				if (!StringUtils.hasText(existing.getStateName()) && StringUtils.hasText(item.stateName())) {
					existing.setStateName(item.stateName());
				}
				schemeRepository.save(existing);
				synced++;
				continue;
			}

			GovernmentScheme created = new GovernmentScheme();
			created.setTenantId(null);
			created.setSchemeCode(code);
			created.setTitleEn(item.title());
			boolean hasState = StringUtils.hasText(item.stateName())
					&& !"All India".equalsIgnoreCase(item.stateName().trim());
			created.setLevel(hasState ? "STATE" : "CENTRAL");
			created.setStateName(hasState ? item.stateName().trim() : null);
			created.setCategory("Agriculture");
			created.setDepartment(StringUtils.hasText(item.department())
					? item.department() : "Ministry of Agriculture & Farmers Welfare");
			created.setSummary("Synced from official myScheme / API Setu directory. Review full guidelines on the official portal.");
			created.setEligibility("Verify state and farmer category eligibility on the linked official portal.");
			created.setRequiredDocuments("Aadhaar, Bank Passbook, Land Record (RTC/Pahani)");
			created.setApplicationProcess("Apply directly through the official myScheme / department portal.");
			created.setOfficialUrl(StringUtils.hasText(item.officialUrl())
					? item.officialUrl() : "https://www.myscheme.gov.in/");
			created.setOfficialSourceName("myScheme / API Setu");
			created.setLastVerifiedDate(today);
			created.setSchemeStatus("ACTIVE");
			created.setEligibilityVerified(false);
			created.setActive(true);
			schemeRepository.save(created);
			synced++;
		}
		if (adminUserId != null) {
			Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
			auditLogService.log(tenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
					"MYSCHEME_SYNC", "GovernmentScheme", "SYNC", null,
					"Synced " + synced + " scheme(s) from myScheme API Setu");
		}
		return synced;
	}

	private String deriveSchemeCode(ExternalSchemeSummary item) {
		String raw = StringUtils.hasText(item.schemeCode()) ? item.schemeCode() : item.title();
		String normalized = raw.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_")
				.replaceAll("^_+|_+$", "");
		if (normalized.isEmpty()) {
			normalized = "MYSCHEME_ENTRY";
		}
		return normalized.length() > 80 ? normalized.substring(0, 80) : normalized;
	}

	private void notifyRelevantFarmersOfNewScheme(Long tenantId, GovernmentScheme scheme) {
		Long targetTenant = AppConstants.DEFAULT_TENANT_ID.equals(tenantId) ? null : tenantId;
		List<User> farmers = userRepository.findUsersByTenantAndRoleAndStatus(
				targetTenant, RoleName.ROLE_FARMER, UserStatus.ACTIVE);
		String actionUrl = "/farmer/schemes/" + scheme.getId();

		for (User farmer : farmers) {
			if ("STATE".equalsIgnoreCase(scheme.getLevel()) && StringUtils.hasText(scheme.getStateName())) {
				FarmerProfile prof = farmerProfileRepository
						.findByUserIdAndTenantId(farmer.getId(), farmer.getTenantId())
						.orElse(null);
				if (prof != null && StringUtils.hasText(prof.getState())
						&& !prof.getState().equalsIgnoreCase(scheme.getStateName())) {
					continue;
				}
			}
			boolean alreadyNotified = notificationRepository
					.existsByTenantIdAndUserIdAndNotificationTypeAndActionUrl(
							farmer.getTenantId(), farmer.getId(), "NEW_SCHEME_AVAILABLE", actionUrl);
			if (!alreadyNotified) {
				Notification n = new Notification();
				n.setTenantId(farmer.getTenantId());
				n.setUser(farmer);
				n.setNotificationType("NEW_SCHEME_AVAILABLE");
				n.setTitle("New Govt Scheme: " + scheme.getTitleEn());
				n.setMessage("Check eligibility & required documents for " + scheme.getTitleEn()
						+ " (" + scheme.getCategory() + ").");
				n.setActionUrl(actionUrl);
				notificationRepository.save(n);
			}
		}
	}

	private void notifyIfNotRecent(
			Long tenantId,
			User farmer,
			String type,
			String title,
			String message,
			String actionUrl) {
		boolean existsRecent = notificationRepository
				.existsByTenantIdAndUserIdAndNotificationTypeAndTitleAndCreatedAtAfter(
						tenantId, farmer.getId(), type, title, Instant.now().minus(12, ChronoUnit.HOURS));
		if (existsRecent) {
			return;
		}
		Notification notification = new Notification();
		notification.setTenantId(tenantId);
		notification.setUser(farmer);
		notification.setNotificationType(type);
		notification.setTitle(title);
		notification.setMessage(message);
		notification.setActionUrl(actionUrl);
		notificationRepository.save(notification);
	}

	private FarmerContext buildFarmerContext(Long tenantId, Long farmerId) {
		FarmerProfile profile = farmerProfileRepository.findByUserIdAndTenantId(farmerId, tenantId).orElse(null);
		List<Farm> farms = farmRepository.findAllByTenantIdAndFarmerIdAndArchivedFalseOrderByCreatedAtDesc(
				tenantId, farmerId);
		List<CropCycle> cycles = cropCycleRepository.findAllByTenantIdAndFarmerIdOrderBySowingDateDesc(
				tenantId, farmerId);

		String effectiveState = profile != null && StringUtils.hasText(profile.getState())
				? profile.getState().trim()
				: (!farms.isEmpty() && StringUtils.hasText(farms.get(0).getState())
						? farms.get(0).getState().trim() : null);

		String effectiveDistrict = profile != null && StringUtils.hasText(profile.getDistrict())
				? profile.getDistrict().trim()
				: (!farms.isEmpty() && StringUtils.hasText(farms.get(0).getDistrict())
						? farms.get(0).getDistrict().trim() : null);

		BigDecimal derivedFarmAcres = farms.stream()
				.map(Farm::getTotalAreaAcres)
				.filter(a -> a != null && a.compareTo(BigDecimal.ZERO) > 0)
				.reduce(BigDecimal.ZERO, BigDecimal::add);

		BigDecimal effectiveLand = null;
		if (profile != null && profile.getTotalLandAcres() != null
				&& profile.getTotalLandAcres().compareTo(BigDecimal.ZERO) > 0) {
			effectiveLand = profile.getTotalLandAcres();
		} else if (derivedFarmAcres.compareTo(BigDecimal.ZERO) > 0) {
			effectiveLand = derivedFarmAcres;
		}

		String derivedOwnership = farms.stream()
				.map(Farm::getOwnershipType)
				.filter(StringUtils::hasText)
				.findFirst()
				.orElse(null);

		Set<String> cropSet = new LinkedHashSet<>();
		if (profile != null && StringUtils.hasText(profile.getPrimaryCrops())) {
			Arrays.stream(profile.getPrimaryCrops().split(","))
					.map(String::trim)
					.filter(s -> !s.isEmpty())
					.forEach(cropSet::add);
		}
		List<String> activeFarmCrops = cycles.stream()
				.map(cc -> cc.getCrop().getNameEn())
				.filter(StringUtils::hasText)
				.distinct()
				.toList();
		cropSet.addAll(activeFarmCrops);

		return new FarmerContext(
				profile, effectiveState, effectiveDistrict, derivedFarmAcres,
				effectiveLand, derivedOwnership, activeFarmCrops, List.copyOf(cropSet));
	}

	private SchemeEligibilityEvaluationDto evaluateScheme(GovernmentScheme s, FarmerContext ctx) {
		return eligibilityService.evaluate(
				s,
				ctx.profile(),
				ctx.effectiveState(),
				ctx.effectiveDistrict(),
				ctx.effectiveLandAcres(),
				ctx.derivedOwnership(),
				ctx.allKnownCrops()
		);
	}

	private FarmerEligibilityProfileDto toProfileDto(FarmerContext ctx) {
		FarmerProfile p = ctx.profile();
		List<String> missing = new ArrayList<>();
		if (!StringUtils.hasText(ctx.effectiveState())) missing.add("State");
		if (!StringUtils.hasText(ctx.effectiveDistrict())) missing.add("District");
		if (ctx.effectiveLandAcres() == null || ctx.effectiveLandAcres().compareTo(BigDecimal.ZERO) <= 0) {
			missing.add("Farm land area (acres)");
		}
		if (p == null || !StringUtils.hasText(p.getOwnershipStatus())) missing.add("Land ownership status");
		if (p == null || !StringUtils.hasText(p.getPrimaryFarmingActivity())) missing.add("Primary farming activity");
		if (p == null || p.getIrrigationAvailableExplicit() == null) missing.add("Irrigation status (Irrigated / Rainfed)");
		if (p == null || p.getHasBankAccount() == null) missing.add("Bank account status");
		if (p == null || p.getHasAadhaar() == null) missing.add("Aadhaar availability");
		if ("Karnataka".equalsIgnoreCase(ctx.effectiveState()) && (p == null || p.getHasFruitsId() == null)) {
			missing.add("Karnataka FRUITS ID status");
		}

		return new FarmerEligibilityProfileDto(
				ctx.effectiveState(),
				ctx.effectiveDistrict(),
				p != null ? p.getVillage() : null,
				p != null ? p.getLandholdingCategory() : null,
				p != null ? p.getTotalLandAcres() : BigDecimal.ZERO,
				ctx.derivedFarmAcres(),
				p != null ? p.getOwnershipStatus() : null,
				p != null ? p.getPrimaryFarmingActivity() : null,
				p != null ? p.getPrimaryCrops() : null,
				ctx.activeFarmCrops(),
				p != null ? p.getSocialCategory() : null,
				p != null ? p.getAnnualIncomeRange() : null,
				p != null ? p.getIrrigationAvailableExplicit() : null,
				p != null ? p.getHasBankAccount() : null,
				p != null ? p.getHasAadhaar() : null,
				p != null ? p.getHasFruitsId() : null,
				missing
		);
	}

	private boolean matchesSearch(GovernmentScheme s, String q) {
		return contains(s.getTitleEn(), q)
				|| contains(s.getTitleKn(), q)
				|| contains(s.getSummary(), q)
				|| contains(s.getDepartment(), q)
				|| contains(s.getCategory(), q)
				|| contains(s.getBenefitsEn(), q);
	}

	private boolean matchesStateFilter(GovernmentScheme s, String stateFilter) {
		if ("CENTRAL".equalsIgnoreCase(stateFilter)) {
			return "CENTRAL".equalsIgnoreCase(s.getLevel());
		}
		if ("CENTRAL".equalsIgnoreCase(s.getLevel())) {
			return true;
		}
		return StringUtils.hasText(s.getStateName())
				&& s.getStateName().trim().equalsIgnoreCase(stateFilter.trim());
	}

	private boolean contains(String text, String needleLower) {
		return StringUtils.hasText(text) && text.toLowerCase(Locale.ROOT).contains(needleLower);
	}

	private SchemeCatalogSummaryDto toCatalogSummary(
			GovernmentScheme s,
			SchemeEligibilityEvaluationDto eval,
			String trackedStatus) {
		return new SchemeCatalogSummaryDto(
				s.getId(),
				s.getSchemeCode(),
				s.getTitleEn(),
				s.getTitleKn(),
				s.getLevel(),
				s.getStateName(),
				s.getApplicableDistricts(),
				s.getCategory(),
				s.getDepartment(),
				s.getSummary(),
				s.getSummaryKn(),
				s.getBenefitsEn(),
				s.getOfficialUrl(),
				s.getOfficialSourceName(),
				s.getAnnouncementDate(),
				s.getDeadlineDate(),
				s.getLastVerifiedDate(),
				s.getSchemeStatus(),
				s.isEligibilityVerified(),
				s.isActive(),
				eval,
				trackedStatus
		);
	}

	private SchemeApplicationDto toApplicationDto(FarmerSchemeApplication a, long docCount) {
		return new SchemeApplicationDto(
				a.getId(),
				a.getScheme().getId(),
				a.getScheme().getTitleEn(),
				a.getScheme().getTitleKn(),
				a.getScheme().getOfficialUrl(),
				a.getStatus(),
				a.getReferenceNumber(),
				a.getSubmissionDate(),
				a.getFollowUpDate(),
				a.getNotes(),
				docCount,
				a.getUpdatedAt()
		);
	}

	private SchemeDocumentDto toDocumentDto(FarmerSchemeDocument d) {
		return new SchemeDocumentDto(
				d.getId(),
				d.getApplication() != null ? d.getApplication().getId() : null,
				d.getScheme() != null ? d.getScheme().getId() : null,
				d.getScheme() != null ? d.getScheme().getTitleEn() : "General Farmer Document",
				d.getDocumentType(),
				d.getDocumentLabel(),
				d.getOriginalFilename(),
				d.getContentType(),
				d.getFileSizeBytes(),
				d.isEncrypted(),
				d.getCreatedAt()
		);
	}

	private String trimOrNull(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}

	private String trimUpperOrNull(String value) {
		return StringUtils.hasText(value) ? value.trim().toUpperCase(Locale.ROOT) : null;
	}

	private record FarmerContext(
			FarmerProfile profile,
			String effectiveState,
			String effectiveDistrict,
			BigDecimal derivedFarmAcres,
			BigDecimal effectiveLandAcres,
			String derivedOwnership,
			List<String> activeFarmCrops,
			List<String> allKnownCrops
	) {
	}
}
