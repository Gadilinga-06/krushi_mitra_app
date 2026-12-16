package com.krushimitra.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.krushimitra.constants.AppConstants;
import com.krushimitra.constants.NotificationCategory;
import com.krushimitra.constants.NotificationPriority;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.SubscriptionStatus;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.dto.AdminTenantCreateRequest;
import com.krushimitra.dto.SubscriptionAssignRequest;
import com.krushimitra.dto.SubscriptionPlanDetailDto;
import com.krushimitra.dto.SubscriptionPlanRequest;
import com.krushimitra.dto.SubscriptionSummaryDto;
import com.krushimitra.dto.TenantOnboardingRequest;
import com.krushimitra.dto.TenantSettingsRequest;
import com.krushimitra.dto.TenantUsageDto;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Subscription;
import com.krushimitra.entity.SubscriptionPlan;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.exception.TenantIsolationException;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.DiseaseRecordRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.RoleRepository;
import com.krushimitra.repository.SubscriptionPlanRepository;
import com.krushimitra.repository.SubscriptionRepository;
import com.krushimitra.repository.TenantRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.service.NotificationDispatchService;
import com.krushimitra.service.TenantSubscriptionService;
import com.krushimitra.utils.DateTimeUtils;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class TenantSubscriptionServiceImpl implements TenantSubscriptionService {

	private static final Logger log = LoggerFactory.getLogger(TenantSubscriptionServiceImpl.class);
	private static final Set<SubscriptionStatus> USABLE_STATUSES = Set.of(
			SubscriptionStatus.ACTIVE, SubscriptionStatus.TRIAL);
	private static final int TRIAL_DAYS = 14;
	private static final int EXPIRY_REMINDER_DAYS = 7;

	private final TenantRepository tenantRepository;
	private final SubscriptionPlanRepository planRepository;
	private final SubscriptionRepository subscriptionRepository;
	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final FarmRepository farmRepository;
	private final DiseaseRecordRepository diseaseRecordRepository;
	private final PasswordEncoder passwordEncoder;
	private final TenantIsolationGuard tenantIsolationGuard;
	private final AuditLogService auditLogService;
	private final NotificationDispatchService notificationDispatchService;
	private final ObjectMapper objectMapper = new ObjectMapper();

	public TenantSubscriptionServiceImpl(
			TenantRepository tenantRepository,
			SubscriptionPlanRepository planRepository,
			SubscriptionRepository subscriptionRepository,
			UserRepository userRepository,
			RoleRepository roleRepository,
			FarmRepository farmRepository,
			DiseaseRecordRepository diseaseRecordRepository,
			PasswordEncoder passwordEncoder,
			TenantIsolationGuard tenantIsolationGuard,
			AuditLogService auditLogService,
			NotificationDispatchService notificationDispatchService) {
		this.tenantRepository = tenantRepository;
		this.planRepository = planRepository;
		this.subscriptionRepository = subscriptionRepository;
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.farmRepository = farmRepository;
		this.diseaseRecordRepository = diseaseRecordRepository;
		this.passwordEncoder = passwordEncoder;
		this.tenantIsolationGuard = tenantIsolationGuard;
		this.auditLogService = auditLogService;
		this.notificationDispatchService = notificationDispatchService;
	}

	@Override
	@Transactional
	public TenantUsageDto onboardTenantOrganization(TenantOnboardingRequest request) {
		if (!request.getAdminPassword().equals(request.getConfirmPassword())) {
			throw new BusinessValidationException("Administrator password and confirm password do not match.");
		}

		AdminTenantCreateRequest createReq = new AdminTenantCreateRequest();
		createReq.setCode(request.getCode());
		createReq.setName(request.getName());
		createReq.setOrganizationType(request.getOrganizationType());
		createReq.setContactEmail(request.getContactEmail());
		createReq.setContactPhone(request.getContactPhone());
		createReq.setState(request.getState());
		createReq.setDistrict(request.getDistrict());
		createReq.setPlanCode(request.getPlanCode());
		createReq.setBillingCycle(request.getBillingCycle());
		createReq.setStartAsTrial(true);
		createReq.setAdminFullName(request.getAdminFullName());
		createReq.setAdminEmail(request.getAdminEmail());
		createReq.setAdminPassword(request.getAdminPassword());

		return provisionTenantInternal(createReq, null, "TENANT_SELF_ONBOARDED");
	}

	@Override
	@Transactional
	public TenantUsageDto createTenantByAdmin(AdminTenantCreateRequest request, Long adminUserId) {
		requirePlatformAdmin();
		return provisionTenantInternal(request, adminUserId, "TENANT_CREATED");
	}

	private TenantUsageDto provisionTenantInternal(
			AdminTenantCreateRequest request, Long actorUserId, String auditAction) {
		String normalizedCode = request.getCode().trim().toUpperCase(Locale.ROOT);
		if (tenantRepository.existsByCodeIgnoreCase(normalizedCode)) {
			throw new BusinessValidationException("Organization code '" + normalizedCode + "' is already registered.");
		}

		boolean createAdmin = StringUtils.hasText(request.getAdminEmail());
		String normalizedAdminEmail = null;
		if (createAdmin) {
			normalizedAdminEmail = request.getAdminEmail().trim().toLowerCase(Locale.ROOT);
			if (userRepository.existsByEmailIgnoreCase(normalizedAdminEmail)) {
				throw new BusinessValidationException("An account with email " + normalizedAdminEmail + " already exists.");
			}
			if (!StringUtils.hasText(request.getAdminPassword()) || request.getAdminPassword().length() < 8) {
				throw new BusinessValidationException("Tenant administrator password must be at least 8 characters.");
			}
			if (!StringUtils.hasText(request.getAdminFullName())) {
				throw new BusinessValidationException("Tenant administrator full name is required.");
			}
		}

		SubscriptionPlan plan = resolvePlanByCodeOrDefault(request.getPlanCode());

		Tenant tenant = new Tenant();
		tenant.setCode(normalizedCode);
		tenant.setName(request.getName().trim());
		tenant.setOrganizationType(normalizeOrgType(request.getOrganizationType()));
		tenant.setContactEmail(trimOrNull(request.getContactEmail()));
		tenant.setContactPhone(trimOrNull(request.getContactPhone()));
		tenant.setState(trimOrNull(request.getState()));
		tenant.setDistrict(trimOrNull(request.getDistrict()));
		tenant.setStatus(TenantStatus.ACTIVE);
		tenant.setSettingsJson(serializeSettings("kn", true, true, trimOrNull(request.getContactPhone())));
		tenant = tenantRepository.save(tenant);

		SubscriptionStatus initialStatus = request.isStartAsTrial()
				? SubscriptionStatus.TRIAL
				: SubscriptionStatus.ACTIVE;
		String billingCycle = normalizeBillingCycle(request.getBillingCycle());
		LocalDate startDate = DateTimeUtils.todayIst();
		LocalDate endDate = computeEndDate(startDate, billingCycle, initialStatus);

		Subscription subscription = new Subscription();
		subscription.setTenant(tenant);
		subscription.setPlan(plan);
		subscription.setStatus(initialStatus);
		subscription.setBillingCycle(billingCycle);
		subscription.setStartDate(startDate);
		subscription.setEndDate(endDate);
		subscription.setAutoRenew(false);
		subscriptionRepository.save(subscription);

		Long auditActorId = actorUserId;
		Long previousTenant = TenantContext.getTenantId();
		try {
			TenantContext.setTenantId(tenant.getId());
			if (createAdmin) {
				Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN)
						.orElseThrow(() -> new IllegalStateException("ROLE_ADMIN is missing in database."));
				User tenantAdmin = new User();
				tenantAdmin.setTenantId(tenant.getId());
				tenantAdmin.setFullName(request.getAdminFullName().trim());
				tenantAdmin.setEmail(normalizedAdminEmail);
				tenantAdmin.setPasswordHash(passwordEncoder.encode(request.getAdminPassword()));
				tenantAdmin.setPreferredLanguage("en");
				tenantAdmin.setStatus(UserStatus.ACTIVE);
				tenantAdmin.setEmailVerified(true);
				tenantAdmin.getRoles().add(adminRole);
				tenantAdmin = userRepository.save(tenantAdmin);
				if (auditActorId == null) {
					auditActorId = tenantAdmin.getId();
				}
			}

			auditLogService.log(tenant.getId(), auditActorId, RoleName.ROLE_ADMIN.name(),
					auditAction, "Tenant", String.valueOf(tenant.getId()), null,
					"Provisioned tenant " + normalizedCode + " on plan " + plan.getCode());

			return buildUsageDto(tenant, subscription);
		} finally {
			if (previousTenant != null) {
				TenantContext.setTenantId(previousTenant);
			} else {
				TenantContext.clear();
			}
		}
	}

	@Override
	@Transactional(readOnly = true)
	public TenantUsageDto getTenantUsage(Long targetTenantId) {
		assertTenantAccessAllowed(targetTenantId);
		Tenant tenant = tenantRepository.findById(targetTenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Tenant not found."));
		Subscription sub = subscriptionRepository.findTopByTenantIdOrderByEndDateDescIdDesc(targetTenantId)
				.orElse(null);
		return buildUsageDto(tenant, sub);
	}

	@Override
	@Transactional(readOnly = true)
	public List<TenantUsageDto> getManageableTenantUsages() {
		Long currentTenantId = tenantIsolationGuard.requireCurrentTenantId();
		if (AppConstants.DEFAULT_TENANT_ID.equals(currentTenantId)) {
			return tenantRepository.findAll().stream()
					.map(t -> buildUsageDto(t,
							subscriptionRepository.findTopByTenantIdOrderByEndDateDescIdDesc(t.getId()).orElse(null)))
					.toList();
		}
		return List.of(getTenantUsage(currentTenantId));
	}

	@Override
	@Transactional
	public TenantUsageDto updateTenantSettings(Long targetTenantId, TenantSettingsRequest request, Long adminUserId) {
		assertTenantAccessAllowed(targetTenantId);
		Tenant tenant = tenantRepository.findById(targetTenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Tenant not found."));

		tenant.setName(request.getName().trim());
		tenant.setOrganizationType(normalizeOrgType(request.getOrganizationType()));
		tenant.setContactEmail(trimOrNull(request.getContactEmail()));
		tenant.setContactPhone(trimOrNull(request.getContactPhone()));
		tenant.setState(trimOrNull(request.getState()));
		tenant.setDistrict(trimOrNull(request.getDistrict()));
		tenant.setSettingsJson(serializeSettings(
				StringUtils.hasText(request.getDefaultLanguage()) ? request.getDefaultLanguage().trim() : "kn",
				request.isWeatherAlertsEnabled(),
				request.isMarketAlertsEnabled(),
				trimOrNull(request.getSupportHelpline())));
		tenant = tenantRepository.save(tenant);

		auditLogService.log(targetTenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
				"TENANT_SETTINGS_UPDATED", "Tenant", String.valueOf(tenant.getId()), null,
				"Updated settings for tenant " + tenant.getCode());

		Subscription sub = subscriptionRepository.findTopByTenantIdOrderByEndDateDescIdDesc(targetTenantId).orElse(null);
		return buildUsageDto(tenant, sub);
	}

	@Override
	@Transactional(readOnly = true)
	public List<SubscriptionPlanDetailDto> getPlans(boolean activeOnly) {
		List<SubscriptionPlan> plans = activeOnly
				? planRepository.findAllByActiveTrueOrderByMonthlyPriceAsc()
				: planRepository.findAllByOrderByMonthlyPriceAsc();
		return plans.stream().map(this::toPlanDetailDto).toList();
	}

	@Override
	@Transactional
	public SubscriptionPlanDetailDto savePlan(SubscriptionPlanRequest request, Long adminUserId) {
		requirePlatformAdmin();
		String normalizedCode = request.getCode().trim().toUpperCase(Locale.ROOT);
		SubscriptionPlan plan = planRepository.findByCodeIgnoreCase(normalizedCode)
				.orElseGet(SubscriptionPlan::new);

		boolean isNew = plan.getId() == null;
		plan.setCode(normalizedCode);
		plan.setName(request.getName().trim());
		plan.setDescription(trimOrNull(request.getDescription()));
		plan.setMonthlyPrice(request.getMonthlyPrice());
		plan.setAnnualPrice(request.getAnnualPrice());
		plan.setMaxFarmers(request.getMaxFarmers());
		plan.setMaxAdvisors(request.getMaxAdvisors());
		plan.setMaxFarmsPerFarmer(request.getMaxFarmsPerFarmer());
		plan.setMaxAiScansPerMonth(request.getMaxAiScansPerMonth());
		plan.setVoiceAssistantEnabled(request.isVoiceAssistantEnabled());
		plan.setActive(request.isActive());
		plan = planRepository.save(plan);

		auditLogService.log(AppConstants.DEFAULT_TENANT_ID, adminUserId, RoleName.ROLE_ADMIN.name(),
				isNew ? "SUBSCRIPTION_PLAN_CREATED" : "SUBSCRIPTION_PLAN_UPDATED",
				"SubscriptionPlan", String.valueOf(plan.getId()), null,
				"Saved subscription plan " + normalizedCode);
		return toPlanDetailDto(plan);
	}

	@Override
	@Transactional
	public SubscriptionSummaryDto assignOrRenewSubscription(SubscriptionAssignRequest request, Long adminUserId) {
		assertTenantAccessAllowed(request.getTenantId());
		Tenant tenant = tenantRepository.findById(request.getTenantId())
				.orElseThrow(() -> new ResourceNotFoundException("Tenant not found."));
		SubscriptionPlan plan = planRepository.findById(request.getPlanId())
				.orElseThrow(() -> new ResourceNotFoundException("Subscription plan not found."));
		if (!plan.isActive()) {
			throw new BusinessValidationException("Cannot assign an inactive subscription plan.");
		}

		// Close previous usable subscriptions before activating the newly assigned subscription.
		subscriptionRepository.findTopByTenantIdAndStatusInOrderByEndDateDescIdDesc(tenant.getId(), USABLE_STATUSES)
				.ifPresent(previous -> {
					previous.setStatus(SubscriptionStatus.CANCELLED);
					subscriptionRepository.save(previous);
				});

		String billingCycle = normalizeBillingCycle(request.getBillingCycle());
		SubscriptionStatus targetStatus = request.getStatus() != null ? request.getStatus() : SubscriptionStatus.ACTIVE;
		LocalDate startDate = DateTimeUtils.todayIst();
		LocalDate endDate = computeEndDate(startDate, billingCycle, targetStatus);

		Subscription sub = new Subscription();
		sub.setTenant(tenant);
		sub.setPlan(plan);
		sub.setStatus(targetStatus);
		sub.setBillingCycle(billingCycle);
		sub.setStartDate(startDate);
		sub.setEndDate(endDate);
		sub.setAutoRenew(request.isAutoRenew());
		sub.setExpiryReminderSentAt(null);
		sub = subscriptionRepository.save(sub);

		auditLogService.log(tenant.getId(), adminUserId, RoleName.ROLE_ADMIN.name(),
				"SUBSCRIPTION_ASSIGNED", "Subscription", String.valueOf(sub.getId()), null,
				"Assigned plan " + plan.getCode() + " (" + billingCycle + ") to tenant " + tenant.getCode());

		return new SubscriptionSummaryDto(
				sub.getId(),
				tenant.getId(),
				tenant.getName(),
				plan.getName(),
				sub.getStatus().name(),
				sub.getBillingCycle(),
				sub.getStartDate(),
				sub.getEndDate(),
				sub.isAutoRenew());
	}

	@Override
	@Transactional(readOnly = true)
	public void assertCanRegisterFarmer(Long tenantId) {
		Optional<Subscription> activeSubOpt = resolveUsableSubscription(tenantId, false);
		if (activeSubOpt.isEmpty()) {
			return;
		}
		Subscription sub = activeSubOpt.get();
		long currentFarmers = userRepository.countByTenantIdAndRoleName(tenantId, RoleName.ROLE_FARMER);
		int limit = sub.getPlan().getMaxFarmers();
		if (currentFarmers >= limit) {
			throw new BusinessValidationException(
					"Farmer quota reached (" + currentFarmers + "/" + limit + ") for the "
							+ sub.getPlan().getName() + " plan. Please upgrade the organization subscription.");
		}
	}

	@Override
	@Transactional(readOnly = true)
	public void assertCanRegisterAdvisor(Long tenantId) {
		Optional<Subscription> activeSubOpt = resolveUsableSubscription(tenantId, false);
		if (activeSubOpt.isEmpty()) {
			return;
		}
		Subscription sub = activeSubOpt.get();
		long currentAdvisors = userRepository.countByTenantIdAndRoleName(tenantId, RoleName.ROLE_ADVISOR);
		int limit = sub.getPlan().getMaxAdvisors();
		if (currentAdvisors >= limit) {
			throw new BusinessValidationException(
					"Advisor quota reached (" + currentAdvisors + "/" + limit + ") for the "
							+ sub.getPlan().getName() + " plan. Please upgrade the organization subscription.");
		}
	}

	@Override
	@Transactional(readOnly = true)
	public void assertCanCreateFarm(Long tenantId, Long farmerId) {
		Optional<Subscription> activeSubOpt = resolveUsableSubscription(tenantId, true);
		if (activeSubOpt.isEmpty()) {
			return;
		}
		Subscription sub = activeSubOpt.get();
		long activeFarms = farmRepository.countByTenantIdAndFarmerIdAndArchivedFalse(tenantId, farmerId);
		int limit = sub.getPlan().getMaxFarmsPerFarmer();
		if (activeFarms >= limit) {
			throw new BusinessValidationException(
					"Farm limit reached (" + activeFarms + "/" + limit + " farms per farmer) under the "
							+ sub.getPlan().getName() + " plan.");
		}
	}

	@Override
	@Transactional(readOnly = true)
	public void assertCanRunAiDiseaseScan(Long tenantId) {
		Optional<Subscription> activeSubOpt = resolveUsableSubscription(tenantId, true);
		if (activeSubOpt.isEmpty()) {
			return;
		}
		Subscription sub = activeSubOpt.get();
		int limit = sub.getPlan().getMaxAiScansPerMonth();
		long scansThisMonth = diseaseRecordRepository.countByTenantIdAndCreatedAtAfter(tenantId, startOfMonthIst());
		if (scansThisMonth >= limit) {
			throw new BusinessValidationException(
					"Monthly AI disease scan quota reached (" + scansThisMonth + "/" + limit + ") for the "
							+ sub.getPlan().getName() + " plan.");
		}
	}

	@Override
	@Transactional(readOnly = true)
	public void assertVoiceAssistantEnabled(Long tenantId) {
		Optional<Subscription> activeSubOpt = resolveUsableSubscription(tenantId, true);
		if (activeSubOpt.isEmpty()) {
			return;
		}
		Subscription sub = activeSubOpt.get();
		if (!sub.getPlan().isVoiceAssistantEnabled()) {
			throw new BusinessValidationException(
					"Voice assistant is not enabled on the " + sub.getPlan().getName() + " plan.");
		}
	}

	@Override
	@Transactional
	public int processSubscriptionLifecycle() {
		LocalDate today = DateTimeUtils.todayIst();
		int processed = 0;

		List<Subscription> overdue = subscriptionRepository.findAllByStatusInAndEndDateBefore(USABLE_STATUSES, today);
		for (Subscription sub : overdue) {
			Tenant tenant = sub.getTenant();
			if (sub.isAutoRenew() && sub.getStatus() == SubscriptionStatus.ACTIVE) {
				LocalDate nextStart = sub.getEndDate().plusDays(1);
				sub.setStartDate(nextStart);
				sub.setEndDate(computeEndDate(nextStart, sub.getBillingCycle(), SubscriptionStatus.ACTIVE));
				sub.setExpiryReminderSentAt(null);
				subscriptionRepository.save(sub);

				auditLogService.log(tenant.getId(), null, "SYSTEM",
						"SUBSCRIPTION_AUTO_RENEWED", "Subscription", String.valueOf(sub.getId()), null,
						"Auto-renewed subscription for " + tenant.getCode() + " until " + sub.getEndDate());
				notifyTenantAdmins(tenant,
						"Subscription Auto-Renewed",
						"Your " + sub.getPlan().getName() + " subscription was auto-renewed until " + sub.getEndDate() + ".",
						NotificationPriority.NORMAL);
			} else {
				sub.setStatus(SubscriptionStatus.EXPIRED);
				subscriptionRepository.save(sub);

				auditLogService.log(tenant.getId(), null, "SYSTEM",
						"SUBSCRIPTION_EXPIRED", "Subscription", String.valueOf(sub.getId()), null,
						"Marked subscription expired for " + tenant.getCode());
				notifyTenantAdmins(tenant,
						"Subscription Expired",
						"Your " + sub.getPlan().getName() + " subscription expired on " + sub.getEndDate()
								+ ". Please renew under Tenant & SaaS Plans.",
						NotificationPriority.URGENT);
			}
			processed++;
		}

		LocalDate reminderCutoff = today.plusDays(EXPIRY_REMINDER_DAYS);
		List<Subscription> expiringSoon = subscriptionRepository
				.findAllByStatusInAndEndDateBetweenAndExpiryReminderSentAtIsNull(
						USABLE_STATUSES, today, reminderCutoff);
		for (Subscription sub : expiringSoon) {
			sub.setExpiryReminderSentAt(Instant.now());
			subscriptionRepository.save(sub);
			notifyTenantAdmins(sub.getTenant(),
					"Subscription Expiring Soon",
					"Your " + sub.getPlan().getName() + " subscription ends on " + sub.getEndDate()
							+ ". Renew early to avoid interruption.",
					NotificationPriority.HIGH);
			processed++;
		}

		if (processed > 0) {
			log.info("Processed {} SaaS subscription lifecycle events.", processed);
		}
		return processed;
	}

	private Optional<Subscription> resolveUsableSubscription(Long tenantId, boolean requireActiveIfPresent) {
		Optional<Subscription> latestOpt = subscriptionRepository.findTopByTenantIdOrderByEndDateDescIdDesc(tenantId);
		if (latestOpt.isEmpty()) {
			return Optional.empty();
		}
		Subscription latest = latestOpt.get();
		LocalDate today = DateTimeUtils.todayIst();
		boolean usableStatus = USABLE_STATUSES.contains(latest.getStatus());
		boolean notExpired = latest.getEndDate() != null && !latest.getEndDate().isBefore(today);

		if (!usableStatus || !notExpired) {
			if (requireActiveIfPresent || latest.getStatus() == SubscriptionStatus.EXPIRED
					|| latest.getStatus() == SubscriptionStatus.CANCELLED
					|| latest.getStatus() == SubscriptionStatus.PAST_DUE) {
				throw new BusinessValidationException(
						"Your organization's subscription is " + (!notExpired ? "EXPIRED" : latest.getStatus())
								+ ". Please renew your plan to continue.");
			}
		}
		return Optional.of(latest);
	}

	private void notifyTenantAdmins(Tenant tenant, String title, String message, NotificationPriority priority) {
		Long previousTenant = TenantContext.getTenantId();
		try {
			TenantContext.setTenantId(tenant.getId());
			List<User> admins = userRepository.findUsersByTenantAndRoleAndStatus(
					tenant.getId(), RoleName.ROLE_ADMIN, UserStatus.ACTIVE);
			for (User admin : admins) {
				notificationDispatchService.dispatch(
						admin, NotificationCategory.ACCOUNT_SECURITY, priority,
						title, message, "/admin/tenants", 24);
			}
		} finally {
			if (previousTenant != null) {
				TenantContext.setTenantId(previousTenant);
			} else {
				TenantContext.clear();
			}
		}
	}

	private void requirePlatformAdmin() {
		Long currentTenantId = tenantIsolationGuard.requireCurrentTenantId();
		if (!AppConstants.DEFAULT_TENANT_ID.equals(currentTenantId)) {
			throw new TenantIsolationException("Only the platform administrator can manage global tenants and plans.");
		}
	}

	private void assertTenantAccessAllowed(Long targetTenantId) {
		Long currentTenantId = tenantIsolationGuard.requireCurrentTenantId();
		if (!AppConstants.DEFAULT_TENANT_ID.equals(currentTenantId) && !currentTenantId.equals(targetTenantId)) {
			throw new TenantIsolationException("Cross-tenant subscription access denied.");
		}
	}

	private SubscriptionPlan resolvePlanByCodeOrDefault(String planCode) {
		if (StringUtils.hasText(planCode)) {
			return planRepository.findByCodeIgnoreCase(planCode.trim())
					.filter(SubscriptionPlan::isActive)
					.orElseThrow(() -> new BusinessValidationException("Selected subscription plan is not available."));
		}
		return planRepository.findByCodeIgnoreCase("FPO_STANDARD")
				.or(() -> planRepository.findByCodeIgnoreCase("FREE_FARMER"))
				.orElseThrow(() -> new IllegalStateException("Default subscription plans are missing in database."));
	}

	private TenantUsageDto buildUsageDto(Tenant tenant, Subscription sub) {
		long farmers = userRepository.countByTenantIdAndRoleName(tenant.getId(), RoleName.ROLE_FARMER);
		long advisors = userRepository.countByTenantIdAndRoleName(tenant.getId(), RoleName.ROLE_ADVISOR);
		long farms = farmRepository.countByTenantId(tenant.getId());
		long monthlyScans = diseaseRecordRepository.countByTenantIdAndCreatedAtAfter(tenant.getId(), startOfMonthIst());

		SubscriptionPlan plan = sub != null ? sub.getPlan() : null;
		Map<String, Object> settings = parseSettings(tenant.getSettingsJson());

		return new TenantUsageDto(
				tenant.getId(),
				tenant.getCode(),
				tenant.getName(),
				tenant.getOrganizationType(),
				tenant.getContactEmail(),
				tenant.getContactPhone(),
				tenant.getState(),
				tenant.getDistrict(),
				tenant.getStatus().name(),
				sub != null ? sub.getId() : null,
				plan != null ? plan.getId() : null,
				plan != null ? plan.getCode() : "NONE",
				plan != null ? plan.getName() : "No Active Plan",
				sub != null ? sub.getStatus().name() : "NONE",
				sub != null ? sub.getBillingCycle() : "-",
				sub != null ? sub.getStartDate() : null,
				sub != null ? sub.getEndDate() : null,
				sub != null && sub.isAutoRenew(),
				farmers,
				plan != null ? plan.getMaxFarmers() : 0,
				advisors,
				plan != null ? plan.getMaxAdvisors() : 0,
				farms,
				plan != null ? plan.getMaxFarmsPerFarmer() : 0,
				monthlyScans,
				plan != null ? plan.getMaxAiScansPerMonth() : 0,
				plan != null && plan.isVoiceAssistantEnabled(),
				String.valueOf(settings.getOrDefault("defaultLanguage", "kn")),
				Boolean.parseBoolean(String.valueOf(settings.getOrDefault("weatherAlertsEnabled", true))),
				Boolean.parseBoolean(String.valueOf(settings.getOrDefault("marketAlertsEnabled", true))),
				settings.get("supportHelpline") != null ? String.valueOf(settings.get("supportHelpline")) : ""
		);
	}

	private SubscriptionPlanDetailDto toPlanDetailDto(SubscriptionPlan plan) {
		return new SubscriptionPlanDetailDto(
				plan.getId(),
				plan.getCode(),
				plan.getName(),
				plan.getDescription(),
				plan.getMonthlyPrice(),
				plan.getAnnualPrice(),
				plan.getMaxFarmers(),
				plan.getMaxAdvisors(),
				plan.getMaxFarmsPerFarmer(),
				plan.getMaxAiScansPerMonth(),
				plan.isVoiceAssistantEnabled(),
				plan.isActive());
	}

	private String serializeSettings(
			String defaultLanguage, boolean weatherAlertsEnabled, boolean marketAlertsEnabled, String supportHelpline) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("defaultLanguage", defaultLanguage);
		map.put("weatherAlertsEnabled", weatherAlertsEnabled);
		map.put("marketAlertsEnabled", marketAlertsEnabled);
		map.put("supportHelpline", supportHelpline != null ? supportHelpline : "");
		try {
			return objectMapper.writeValueAsString(map);
		} catch (Exception ex) {
			return "{}";
		}
	}

	private Map<String, Object> parseSettings(String json) {
		if (!StringUtils.hasText(json)) {
			return Map.of();
		}
		try {
			return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
		} catch (Exception ex) {
			return Map.of();
		}
	}

	private Instant startOfMonthIst() {
		return DateTimeUtils.todayIst().withDayOfMonth(1)
				.atStartOfDay(ZoneId.of(AppConstants.DEFAULT_TIMEZONE))
				.toInstant();
	}

	private LocalDate computeEndDate(LocalDate startDate, String billingCycle, SubscriptionStatus status) {
		if (status == SubscriptionStatus.TRIAL) {
			return startDate.plusDays(TRIAL_DAYS);
		}
		return "ANNUAL".equals(billingCycle) ? startDate.plusYears(1) : startDate.plusMonths(1);
	}

	private String normalizeBillingCycle(String billingCycle) {
		if (StringUtils.hasText(billingCycle) && "ANNUAL".equalsIgnoreCase(billingCycle.trim())) {
			return "ANNUAL";
		}
		return "MONTHLY";
	}

	private String normalizeOrgType(String orgType) {
		if (!StringUtils.hasText(orgType)) {
			return "FPO";
		}
		return orgType.trim().toUpperCase(Locale.ROOT);
	}

	private String trimOrNull(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
