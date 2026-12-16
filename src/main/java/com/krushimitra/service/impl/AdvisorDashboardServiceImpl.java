package com.krushimitra.service.impl;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krushimitra.constants.RoleName;
import com.krushimitra.dto.AdvisorArticleDto;
import com.krushimitra.dto.AdvisorArticleRequest;
import com.krushimitra.dto.AdvisorAvailabilityRequest;
import com.krushimitra.dto.AdvisorDashboardStatsDto;
import com.krushimitra.dto.AdvisorQueryDto;
import com.krushimitra.dto.AdvisorQueryReplyRequest;
import com.krushimitra.dto.AssignedFarmerDto;
import com.krushimitra.dto.DiseaseGuidanceRequest;
import com.krushimitra.dto.DiseaseReviewDto;
import com.krushimitra.entity.AdvisorArticle;
import com.krushimitra.entity.AdvisorProfile;
import com.krushimitra.entity.AdvisorQuery;
import com.krushimitra.entity.DiseaseRecord;
import com.krushimitra.entity.Notification;
import com.krushimitra.entity.User;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.exception.UnauthorizedAccessException;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.AdvisorArticleRepository;
import com.krushimitra.repository.AdvisorProfileRepository;
import com.krushimitra.repository.AdvisorQueryRepository;
import com.krushimitra.repository.DiseaseRecordRepository;
import com.krushimitra.repository.NotificationRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AdvisorDashboardService;
import com.krushimitra.service.AuditLogService;

@Service
public class AdvisorDashboardServiceImpl implements AdvisorDashboardService {

	private final AdvisorProfileRepository advisorProfileRepository;
	private final AdvisorQueryRepository advisorQueryRepository;
	private final DiseaseRecordRepository diseaseRecordRepository;
	private final AdvisorArticleRepository advisorArticleRepository;
	private final UserRepository userRepository;
	private final NotificationRepository notificationRepository;
	private final TenantIsolationGuard tenantIsolationGuard;
	private final AuditLogService auditLogService;

	public AdvisorDashboardServiceImpl(
			AdvisorProfileRepository advisorProfileRepository,
			AdvisorQueryRepository advisorQueryRepository,
			DiseaseRecordRepository diseaseRecordRepository,
			AdvisorArticleRepository advisorArticleRepository,
			UserRepository userRepository,
			NotificationRepository notificationRepository,
			TenantIsolationGuard tenantIsolationGuard,
			AuditLogService auditLogService) {
		this.advisorProfileRepository = advisorProfileRepository;
		this.advisorQueryRepository = advisorQueryRepository;
		this.diseaseRecordRepository = diseaseRecordRepository;
		this.advisorArticleRepository = advisorArticleRepository;
		this.userRepository = userRepository;
		this.notificationRepository = notificationRepository;
		this.tenantIsolationGuard = tenantIsolationGuard;
		this.auditLogService = auditLogService;
	}

	@Override
	@Transactional(readOnly = true)
	public AdvisorDashboardStatsDto getStats(Long advisorId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		AdvisorProfile profile = advisorProfileRepository.findByUserIdAndTenantId(advisorId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Advisor profile not found."));

		long totalQueries = advisorQueryRepository.countByTenantId(tenantId);
		long pendingQueries = advisorQueryRepository.countByTenantIdAndStatus(tenantId, "OPEN");
		long resolvedQueries = advisorQueryRepository.countByTenantIdAndStatus(tenantId, "RESOLVED");
		long assignedFarmers = advisorQueryRepository.countDistinctAssignedFarmers(tenantId, advisorId);

		return new AdvisorDashboardStatsDto(
				totalQueries,
				pendingQueries,
				resolvedQueries,
				assignedFarmers,
				profile.isAvailableForConsultation(),
				profile.getAvailabilityNote()
		);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<AdvisorQueryDto> searchQueries(
			Long advisorId, String status, String search, int page, int size) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50),
				Sort.by(Sort.Direction.DESC, "createdAt"));

		return advisorQueryRepository.searchAdvisorQueries(
				tenantId, advisorId, status == null ? "" : status.trim(), search == null ? "" : search.trim(), pageable)
				.map(this::toQueryDto);
	}

	@Override
	@Transactional
	public AdvisorQueryDto replyToQuery(Long advisorId, Long queryId, AdvisorQueryReplyRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User advisor = userRepository.findByIdAndTenantId(advisorId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Advisor account not found."));

		AdvisorQuery query = advisorQueryRepository.findByIdAndTenantId(queryId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Farmer query not found in your organization."));
		tenantIsolationGuard.assertSameTenant(query);

		if (query.getAdvisor() != null && !query.getAdvisor().getId().equals(advisorId)) {
			throw new UnauthorizedAccessException("This query is assigned to another advisor.");
		}

		query.setAdvisor(advisor);
		query.setResponse(request.getResponse().trim());
		query.setStatus("RESOLVED");
		query.setRespondedAt(Instant.now());
		query = advisorQueryRepository.save(query);

		Notification notification = new Notification();
		notification.setTenantId(tenantId);
		notification.setUser(query.getFarmer());
		notification.setNotificationType("ADVISOR_RESPONSE");
		notification.setCategory("ADVISOR_RESPONSE");
		notification.setPriority("HIGH");
		notification.setTitle("Advisor replied to: " + query.getSubject());
		notification.setMessage(request.getResponse().trim());
		notification.setActionUrl("/farmer/dashboard#advisor-section");
		notificationRepository.save(notification);

		auditLogService.log(tenantId, advisorId, RoleName.ROLE_ADVISOR.name(),
				"ADVISOR_QUERY_REPLIED", "AdvisorQuery", String.valueOf(query.getId()), null,
				"Resolved farmer query #" + query.getId());
		return toQueryDto(query);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<DiseaseReviewDto> getDiseaseRecordsForReview(int page, int size) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return diseaseRecordRepository.findAllByTenantIdOrderByCreatedAtDesc(
				tenantId, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)))
				.map(this::toDiseaseReviewDto);
	}

	@Override
	@Transactional
	public DiseaseReviewDto addDiseaseGuidance(Long advisorId, Long recordId, DiseaseGuidanceRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User advisor = userRepository.findByIdAndTenantId(advisorId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Advisor account not found."));

		DiseaseRecord record = diseaseRecordRepository.findByIdAndTenantId(recordId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Disease record not found."));
		tenantIsolationGuard.assertSameTenant(record);
		if (record.getAssignedAdvisor() != null && !record.getAssignedAdvisor().getId().equals(advisorId)) {
			throw new UnauthorizedAccessException("This disease case is assigned to another advisor.");
		}

		record.setAssignedAdvisor(advisor);
		record.setReviewedByAdvisor(advisor);
		record.setAdvisorNotes(request.getAdvisorNotes().trim());
		if (request.getFinalGuidance() != null && !request.getFinalGuidance().isBlank()) {
			record.setFinalGuidance(request.getFinalGuidance().trim());
		}
		record.setAdditionalPhotoRequested(request.isRequestAdditionalPhoto());
		record.setReviewedAt(Instant.now());
		record.setStatus(request.isRequestAdditionalPhoto() ? "ADDITIONAL_PHOTO_REQUESTED" : "REVIEWED");
		record = diseaseRecordRepository.save(record);

		Notification notification = new Notification();
		notification.setTenantId(tenantId);
		notification.setUser(record.getFarmer());
		notification.setNotificationType("DISEASE_GUIDANCE");
		notification.setCategory("DISEASE_UPDATE");
		notification.setPriority(request.isRequestAdditionalPhoto() ? "HIGH" : "NORMAL");
		notification.setTitle(request.isRequestAdditionalPhoto()
				? "Advisor requested an additional crop photo"
				: "Advisor reviewed your crop disease report");
		notification.setMessage(request.getAdvisorNotes().trim());
		notification.setActionUrl("/farmer/diseases/" + record.getId());
		notificationRepository.save(notification);

		return toDiseaseReviewDto(record);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<AdvisorArticleDto> getMyArticles(Long advisorId, int page, int size) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return advisorArticleRepository.findAllByTenantIdAndAdvisorIdOrderByCreatedAtDesc(
				tenantId, advisorId, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)))
				.map(a -> new AdvisorArticleDto(a.getId(), a.getTitle(), a.getCategory(),
						a.getLanguageCode(), a.getSummary(), a.getContent(), a.isPublished(), a.getPublishedAt()));
	}

	@Override
	@Transactional
	public AdvisorArticleDto publishArticle(Long advisorId, AdvisorArticleRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User advisor = userRepository.findByIdAndTenantId(advisorId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Advisor account not found."));

		AdvisorArticle article = new AdvisorArticle();
		article.setTenantId(tenantId);
		article.setAdvisor(advisor);
		article.setTitle(request.getTitle().trim());
		article.setCategory(request.getCategory().trim());
		article.setLanguageCode(request.getLanguageCode().trim());
		article.setSummary(request.getSummary());
		article.setContent(request.getContent().trim());
		article.setPublished(true);
		article.setPublishedAt(Instant.now());
		article = advisorArticleRepository.save(article);

		auditLogService.log(tenantId, advisorId, RoleName.ROLE_ADVISOR.name(),
				"ADVISOR_ARTICLE_PUBLISHED", "AdvisorArticle", String.valueOf(article.getId()), null,
				"Published article: " + article.getTitle());

		return new AdvisorArticleDto(article.getId(), article.getTitle(), article.getCategory(),
				article.getLanguageCode(), article.getSummary(), article.getContent(),
				article.isPublished(), article.getPublishedAt());
	}

	@Override
	@Transactional
	public void updateAvailability(Long advisorId, AdvisorAvailabilityRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		AdvisorProfile profile = advisorProfileRepository.findByUserIdAndTenantId(advisorId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Advisor profile not found."));
		profile.setAvailableForConsultation(request.isAvailableForConsultation());
		profile.setAvailabilityNote(request.getAvailabilityNote());
		advisorProfileRepository.save(profile);
	}

	@Override
	@Transactional(readOnly = true)
	public List<AssignedFarmerDto> getAssignedFarmers(Long advisorId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return advisorQueryRepository.findAssignedFarmers(tenantId, advisorId).stream()
				.map(u -> new AssignedFarmerDto(u.getId(), u.getFullName(), u.getMobileNumber(), u.getPreferredLanguage()))
				.toList();
	}

	private AdvisorQueryDto toQueryDto(AdvisorQuery q) {
		return new AdvisorQueryDto(
				q.getId(),
				q.getFarmer().getId(),
				q.getFarmer().getFullName(),
				q.getCrop() != null ? q.getCrop().getNameEn() : "General",
				q.getSubject(),
				q.getQuestion(),
				q.getResponse(),
				q.getStatus(),
				q.getCreatedAt(),
				q.getRespondedAt()
		);
	}

	private DiseaseReviewDto toDiseaseReviewDto(DiseaseRecord d) {
		return new DiseaseReviewDto(
				d.getId(),
				d.getFarmer().getFullName(),
				d.getCrop() != null ? d.getCrop().getNameEn() : "General",
				d.getPredictedCondition(),
				d.getConfidenceScore(),
				d.getAiProvider(),
				d.getSymptomsNotes(),
				d.getAdvisorNotes(),
				d.getFinalGuidance(),
				d.getStatus(),
				d.isAdvisorReviewRequested(),
				d.isAdditionalPhotoRequested(),
				d.getImagePath() != null && !d.getImagePath().isBlank(),
				d.getCreatedAt()
		);
	}
}
