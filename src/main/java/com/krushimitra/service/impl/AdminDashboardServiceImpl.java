package com.krushimitra.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.krushimitra.constants.AppConstants;
import com.krushimitra.constants.ApprovalStatus;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.SubscriptionStatus;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.dto.AdminAnnouncementDto;
import com.krushimitra.dto.AdminCropDto;
import com.krushimitra.dto.AdminDashboardStatsDto;
import com.krushimitra.dto.AdminSchemeDto;
import com.krushimitra.dto.AnnouncementRequest;
import com.krushimitra.dto.AuditLogDto;
import com.krushimitra.dto.CommodityDto;
import com.krushimitra.dto.CommodityRequest;
import com.krushimitra.dto.CropRequest;
import com.krushimitra.dto.GovernmentSchemeRequest;
import com.krushimitra.dto.SubscriptionPlanDto;
import com.krushimitra.dto.SubscriptionSummaryDto;
import com.krushimitra.dto.TenantSummaryDto;
import com.krushimitra.dto.UserSummaryDto;
import com.krushimitra.entity.AgriculturalAnnouncement;
import com.krushimitra.entity.Commodity;
import com.krushimitra.entity.Crop;
import com.krushimitra.entity.GovernmentScheme;
import com.krushimitra.entity.Subscription;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.exception.TenantIsolationException;
import com.krushimitra.mapper.UserMapper;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.AdvisorProfileRepository;
import com.krushimitra.repository.AgriculturalAnnouncementRepository;
import com.krushimitra.repository.AuditLogRepository;
import com.krushimitra.repository.CommodityRepository;
import com.krushimitra.repository.CropRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.GovernmentSchemeRepository;
import com.krushimitra.repository.SubscriptionPlanRepository;
import com.krushimitra.repository.SubscriptionRepository;
import com.krushimitra.repository.TenantRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AdminDashboardService;
import com.krushimitra.service.AuditLogService;

@Service
public class AdminDashboardServiceImpl implements AdminDashboardService {

	private static final Set<String> ALLOWED_USER_SORTS = Set.of("createdAt", "fullName", "email", "status");

	private final UserRepository userRepository;
	private final AdvisorProfileRepository advisorProfileRepository;
	private final TenantRepository tenantRepository;
	private final SubscriptionPlanRepository subscriptionPlanRepository;
	private final SubscriptionRepository subscriptionRepository;
	private final FarmRepository farmRepository;
	private final CropRepository cropRepository;
	private final CommodityRepository commodityRepository;
	private final GovernmentSchemeRepository governmentSchemeRepository;
	private final AgriculturalAnnouncementRepository announcementRepository;
	private final AuditLogRepository auditLogRepository;
	private final TenantIsolationGuard tenantIsolationGuard;
	private final UserMapper userMapper;
	private final AuditLogService auditLogService;

	public AdminDashboardServiceImpl(
			UserRepository userRepository,
			AdvisorProfileRepository advisorProfileRepository,
			TenantRepository tenantRepository,
			SubscriptionPlanRepository subscriptionPlanRepository,
			SubscriptionRepository subscriptionRepository,
			FarmRepository farmRepository,
			CropRepository cropRepository,
			CommodityRepository commodityRepository,
			GovernmentSchemeRepository governmentSchemeRepository,
			AgriculturalAnnouncementRepository announcementRepository,
			AuditLogRepository auditLogRepository,
			TenantIsolationGuard tenantIsolationGuard,
			UserMapper userMapper,
			AuditLogService auditLogService) {
		this.userRepository = userRepository;
		this.advisorProfileRepository = advisorProfileRepository;
		this.tenantRepository = tenantRepository;
		this.subscriptionPlanRepository = subscriptionPlanRepository;
		this.subscriptionRepository = subscriptionRepository;
		this.farmRepository = farmRepository;
		this.cropRepository = cropRepository;
		this.commodityRepository = commodityRepository;
		this.governmentSchemeRepository = governmentSchemeRepository;
		this.announcementRepository = announcementRepository;
		this.auditLogRepository = auditLogRepository;
		this.tenantIsolationGuard = tenantIsolationGuard;
		this.userMapper = userMapper;
		this.auditLogService = auditLogService;
	}

	@Override
	@Transactional(readOnly = true)
	public AdminDashboardStatsDto getStats() {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		boolean isPlatformAdmin = AppConstants.DEFAULT_TENANT_ID.equals(tenantId);

		long totalFarmers = userRepository.countByTenantIdAndRoleName(tenantId, RoleName.ROLE_FARMER);
		long totalAdvisors = userRepository.countByTenantIdAndRoleName(tenantId, RoleName.ROLE_ADVISOR);
		long totalTenants = isPlatformAdmin ? tenantRepository.count() : 1L;
		long activeSubscriptions = isPlatformAdmin
				? subscriptionRepository.countByStatus(SubscriptionStatus.ACTIVE)
				: subscriptionRepository.countByTenantIdAndStatus(tenantId, SubscriptionStatus.ACTIVE);
		long pendingAdvisors = advisorProfileRepository.countByTenantIdAndApprovalStatus(
				tenantId, ApprovalStatus.PENDING);
		long suspendedAccounts = userRepository.countByTenantIdAndStatus(tenantId, UserStatus.SUSPENDED);

		return new AdminDashboardStatsDto(
				totalFarmers, totalAdvisors, totalTenants, activeSubscriptions, pendingAdvisors, suspendedAccounts);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<UserSummaryDto> searchUsers(
			String search, String role, int page, int size, String sortBy, String sortDir) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		RoleName roleName = null;
		if (StringUtils.hasText(role)) {
			try {
				roleName = RoleName.valueOf(role.trim().toUpperCase());
			} catch (IllegalArgumentException ignored) {
				roleName = null;
			}
		}
		String safeSort = ALLOWED_USER_SORTS.contains(sortBy) ? sortBy : "createdAt";
		Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
		Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50),
				Sort.by(direction, safeSort));

		return userRepository.searchTenantUsers(tenantId, roleName, search == null ? "" : search.trim(), pageable)
				.map(userMapper::toSummaryDto);
	}

	@Override
	@Transactional
	public UserSummaryDto updateUserStatus(Long targetUserId, UserStatus status, Long adminUserId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		if (targetUserId.equals(adminUserId) && status != UserStatus.ACTIVE) {
			throw new BusinessValidationException("You cannot suspend or deactivate your own administrator account.");
		}
		User user = userRepository.findByIdAndTenantId(targetUserId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found in your tenant."));
		user.setStatus(status);
		user = userRepository.save(user);

		auditLogService.log(tenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
				"USER_STATUS_CHANGED", "User", String.valueOf(user.getId()), null,
				"Changed user status to " + status);
		return userMapper.toSummaryDto(user);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<TenantSummaryDto> getTenants(int page, int size) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));

		if (AppConstants.DEFAULT_TENANT_ID.equals(tenantId)) {
			return tenantRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toTenantSummary);
		}
		Tenant ownTenant = tenantRepository.findById(tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Tenant not found."));
		return new PageImpl<>(List.of(toTenantSummary(ownTenant)), pageable, 1);
	}

	@Override
	@Transactional
	public TenantSummaryDto updateTenantStatus(Long targetTenantId, TenantStatus status, Long adminUserId) {
		Long currentTenantId = tenantIsolationGuard.requireCurrentTenantId();
		if (!AppConstants.DEFAULT_TENANT_ID.equals(currentTenantId) && !currentTenantId.equals(targetTenantId)) {
			throw new TenantIsolationException("Cross-tenant administration denied.");
		}
		Tenant tenant = tenantRepository.findById(targetTenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Tenant not found."));
		if (AppConstants.DEFAULT_TENANT_CODE.equals(tenant.getCode()) && status != TenantStatus.ACTIVE) {
			throw new BusinessValidationException("The default platform tenant cannot be suspended or deactivated.");
		}
		tenant.setStatus(status);
		tenant = tenantRepository.save(tenant);

		auditLogService.log(currentTenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
				"TENANT_STATUS_CHANGED", "Tenant", String.valueOf(tenant.getId()), null,
				"Changed tenant " + tenant.getCode() + " status to " + status);
		return toTenantSummary(tenant);
	}

	@Override
	@Transactional(readOnly = true)
	public List<SubscriptionPlanDto> getSubscriptionPlans() {
		return subscriptionPlanRepository.findAllByOrderByMonthlyPriceAsc().stream()
				.map(p -> new SubscriptionPlanDto(
						p.getId(), p.getCode(), p.getName(), p.getMonthlyPrice(), p.getAnnualPrice(),
						p.getMaxFarmers(), p.getMaxAdvisors(), p.isActive()))
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public Page<SubscriptionSummaryDto> getSubscriptions(int page, int size) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));

		Page<Subscription> subs = AppConstants.DEFAULT_TENANT_ID.equals(tenantId)
				? subscriptionRepository.findAllByOrderByEndDateAsc(pageable)
				: subscriptionRepository.findAllByTenantIdOrderByEndDateAsc(tenantId, pageable);

		return subs.map(this::toSubscriptionSummary);
	}

	@Override
	@Transactional
	public SubscriptionSummaryDto updateSubscriptionStatus(
			Long subscriptionId, SubscriptionStatus status, Long adminUserId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		Subscription sub = subscriptionRepository.findById(subscriptionId)
				.orElseThrow(() -> new ResourceNotFoundException("Subscription not found."));
		if (!AppConstants.DEFAULT_TENANT_ID.equals(tenantId) && !tenantId.equals(sub.getTenant().getId())) {
			throw new TenantIsolationException("Cross-tenant subscription modification denied.");
		}
		sub.setStatus(status);
		sub = subscriptionRepository.save(sub);

		auditLogService.log(tenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
				"SUBSCRIPTION_STATUS_CHANGED", "Subscription", String.valueOf(sub.getId()), null,
				"Updated subscription status to " + status);
		return toSubscriptionSummary(sub);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<AdminCropDto> getCrops(int page, int size) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return cropRepository.findManageableCropsForTenant(tenantId, PageRequest.of(Math.max(page, 0), size))
				.map(c -> new AdminCropDto(c.getId(), c.getNameEn(), c.getNameKn(),
						c.getCategory(), c.getSeason(), c.getDurationDays(), c.isActive()));
	}

	@Override
	@Transactional
	public AdminCropDto createCrop(CropRequest request, Long adminUserId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		Crop crop = new Crop();
		crop.setTenantId(AppConstants.DEFAULT_TENANT_ID.equals(tenantId) ? null : tenantId);
		crop.setNameEn(request.getNameEn().trim());
		crop.setNameKn(request.getNameKn());
		crop.setCategory(request.getCategory().trim());
		crop.setSeason(request.getSeason().trim());
		crop.setDurationDays(request.getDurationDays());
		crop.setSuitableSoilTypes(request.getSuitableSoilTypes());
		crop.setWaterRequirement(request.getWaterRequirement());
		crop.setMinTempCelsius(request.getMinTempCelsius());
		crop.setMaxTempCelsius(request.getMaxTempCelsius());
		crop.setDescription(request.getDescription());
		crop.setFertilizerGuidance(request.getFertilizerGuidance());
		crop.setIrrigationGuidance(request.getIrrigationGuidance());
		if (StringUtils.hasText(request.getGuidanceSource())) {
			crop.setGuidanceSource(request.getGuidanceSource().trim());
		}
		crop.setActive(true);
		crop = cropRepository.save(crop);

		auditLogService.log(tenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
				"CROP_CREATED", "Crop", String.valueOf(crop.getId()), null, "Added crop " + crop.getNameEn());
		return new AdminCropDto(crop.getId(), crop.getNameEn(), crop.getNameKn(),
				crop.getCategory(), crop.getSeason(), crop.getDurationDays(), crop.isActive());
	}

	@Override
	@Transactional(readOnly = true)
	public List<CommodityDto> getCommodities() {
		return commodityRepository.findAllByOrderByNameEnAsc().stream()
				.map(c -> new CommodityDto(c.getId(), c.getNameEn(), c.getNameKn(),
						c.getCategory(), c.getUnit(), c.isActive()))
				.toList();
	}

	@Override
	@Transactional
	public CommodityDto createCommodity(CommodityRequest request, Long adminUserId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		if (commodityRepository.existsByNameEnIgnoreCase(request.getNameEn().trim())) {
			throw new BusinessValidationException("Commodity already exists.");
		}
		Commodity commodity = new Commodity();
		commodity.setNameEn(request.getNameEn().trim());
		commodity.setNameKn(request.getNameKn());
		commodity.setCategory(request.getCategory().trim());
		commodity.setUnit(request.getUnit().trim());
		commodity.setActive(true);
		commodity = commodityRepository.save(commodity);

		auditLogService.log(tenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
				"COMMODITY_CREATED", "Commodity", String.valueOf(commodity.getId()), null,
				"Added commodity " + commodity.getNameEn());
		return new CommodityDto(commodity.getId(), commodity.getNameEn(), commodity.getNameKn(),
				commodity.getCategory(), commodity.getUnit(), commodity.isActive());
	}

	@Override
	@Transactional(readOnly = true)
	public Page<AdminSchemeDto> getSchemes(int page, int size) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return governmentSchemeRepository.findManageableSchemesForTenant(
				tenantId, PageRequest.of(Math.max(page, 0), size))
				.map(s -> new AdminSchemeDto(s.getId(), s.getTitleEn(), s.getTitleKn(), s.getLevel(),
						s.getStateName(), s.getCategory(), s.getOfficialUrl(), s.isActive()));
	}

	@Override
	@Transactional
	public AdminSchemeDto createScheme(GovernmentSchemeRequest request, Long adminUserId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		GovernmentScheme scheme = new GovernmentScheme();
		scheme.setTenantId(AppConstants.DEFAULT_TENANT_ID.equals(tenantId) ? null : tenantId);
		if (StringUtils.hasText(request.getSchemeCode())) {
			scheme.setSchemeCode(request.getSchemeCode().trim().toUpperCase());
		}
		scheme.setTitleEn(request.getTitleEn().trim());
		scheme.setTitleKn(request.getTitleKn());
		scheme.setLevel(request.getLevel().trim());
		scheme.setStateName(request.getStateName());
		scheme.setApplicableDistricts(request.getApplicableDistricts());
		scheme.setEligibleCrops(request.getEligibleCrops());
		scheme.setMinLandAcres(request.getMinLandAcres());
		scheme.setMaxLandAcres(request.getMaxLandAcres());
		scheme.setRequiresLandOwnership(request.getRequiresLandOwnership());
		scheme.setRequiresIrrigation(request.getRequiresIrrigation());
		scheme.setRequiredFarmingActivities(request.getRequiredFarmingActivities());
		scheme.setRequiresFruitsId(request.isRequiresFruitsId());
		scheme.setRequiresBankAccount(request.isRequiresBankAccount());
		scheme.setCategory(request.getCategory().trim());
		if (StringUtils.hasText(request.getDepartment())) {
			scheme.setDepartment(request.getDepartment().trim());
		}
		scheme.setSummary(request.getSummary().trim());
		scheme.setSummaryKn(request.getSummaryKn());
		scheme.setEligibility(request.getEligibility().trim());
		scheme.setEligibilityKn(request.getEligibilityKn());
		scheme.setRequiredDocuments(request.getRequiredDocuments().trim());
		scheme.setRequiredDocumentsKn(request.getRequiredDocumentsKn());
		scheme.setApplicationProcess(request.getApplicationProcess().trim());
		scheme.setApplicationProcessKn(request.getApplicationProcessKn());
		scheme.setBenefitsEn(request.getBenefitsEn());
		scheme.setBenefitsKn(request.getBenefitsKn());
		scheme.setOfficialUrl(request.getOfficialUrl().trim());
		if (StringUtils.hasText(request.getOfficialSourceName())) {
			scheme.setOfficialSourceName(request.getOfficialSourceName().trim());
		}
		scheme.setAnnouncementDate(request.getAnnouncementDate());
		scheme.setDeadlineDate(request.getDeadlineDate());
		scheme.setLastVerifiedDate(request.getLastVerifiedDate());
		if (StringUtils.hasText(request.getSchemeStatus())) {
			scheme.setSchemeStatus(request.getSchemeStatus().trim().toUpperCase());
		}
		scheme.setEligibilityVerified(request.isEligibilityVerified());
		scheme.setActive(!"ARCHIVED".equalsIgnoreCase(scheme.getSchemeStatus()));
		scheme = governmentSchemeRepository.save(scheme);

		auditLogService.log(tenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
				"SCHEME_CREATED", "GovernmentScheme", String.valueOf(scheme.getId()), null,
				"Published scheme " + scheme.getTitleEn());
		return new AdminSchemeDto(scheme.getId(), scheme.getTitleEn(), scheme.getTitleKn(), scheme.getLevel(),
				scheme.getStateName(), scheme.getCategory(), scheme.getOfficialUrl(), scheme.isActive());
	}

	@Override
	@Transactional(readOnly = true)
	public Page<AdminAnnouncementDto> getAnnouncements(int page, int size) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return announcementRepository.findManageableForTenant(tenantId, PageRequest.of(Math.max(page, 0), size))
				.map(a -> new AdminAnnouncementDto(a.getId(), a.getTitleEn(), a.getTitleKn(),
						a.getPriority(), a.isActive(), a.getPublishedAt()));
	}

	@Override
	@Transactional
	public AdminAnnouncementDto createAnnouncement(AnnouncementRequest request, Long adminUserId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		AgriculturalAnnouncement announcement = new AgriculturalAnnouncement();
		announcement.setTenantId(AppConstants.DEFAULT_TENANT_ID.equals(tenantId) ? null : tenantId);
		announcement.setCreatedByUserId(adminUserId);
		announcement.setTitleEn(request.getTitleEn().trim());
		announcement.setTitleKn(request.getTitleKn());
		announcement.setBodyEn(request.getBodyEn().trim());
		announcement.setBodyKn(request.getBodyKn());
		announcement.setPriority(request.getPriority().trim());
		announcement.setActive(true);
		announcement.setPublishedAt(Instant.now());
		announcement = announcementRepository.save(announcement);

		auditLogService.log(tenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
				"ANNOUNCEMENT_CREATED", "AgriculturalAnnouncement", String.valueOf(announcement.getId()), null,
				"Published announcement " + announcement.getTitleEn());
		return new AdminAnnouncementDto(announcement.getId(), announcement.getTitleEn(), announcement.getTitleKn(),
				announcement.getPriority(), announcement.isActive(), announcement.getPublishedAt());
	}

	@Override
	@Transactional(readOnly = true)
	public Page<AuditLogDto> getAuditLogs(String actionFilter, int page, int size) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
		var logs = StringUtils.hasText(actionFilter)
				? auditLogRepository.findAllByTenantIdAndActionContainingIgnoreCaseOrderByCreatedAtDesc(
						tenantId, actionFilter.trim(), pageable)
				: auditLogRepository.findAllByTenantIdOrderByCreatedAtDesc(tenantId, pageable);
		return logs.map(a -> new AuditLogDto(a.getId(), a.getActorUserId(), a.getActorRole(),
				a.getAction(), a.getEntityType(), a.getEntityId(), a.getDetails(), a.getCreatedAt()));
	}

	private TenantSummaryDto toTenantSummary(Tenant tenant) {
		long users = userRepository.countByTenantId(tenant.getId());
		long farms = farmRepository.countByTenantId(tenant.getId());
		return new TenantSummaryDto(tenant.getId(), tenant.getCode(), tenant.getName(),
				tenant.getOrganizationType(), tenant.getState(), tenant.getDistrict(),
				tenant.getStatus().name(), users, farms);
	}

	private SubscriptionSummaryDto toSubscriptionSummary(Subscription sub) {
		return new SubscriptionSummaryDto(
				sub.getId(),
				sub.getTenant().getId(),
				sub.getTenant().getName(),
				sub.getPlan().getName(),
				sub.getStatus().name(),
				sub.getBillingCycle(),
				sub.getStartDate(),
				sub.getEndDate(),
				sub.isAutoRenew()
		);
	}
}
