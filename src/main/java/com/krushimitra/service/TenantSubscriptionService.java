package com.krushimitra.service;

import java.util.List;

import com.krushimitra.dto.AdminTenantCreateRequest;
import com.krushimitra.dto.SubscriptionAssignRequest;
import com.krushimitra.dto.SubscriptionPlanDetailDto;
import com.krushimitra.dto.SubscriptionPlanRequest;
import com.krushimitra.dto.SubscriptionSummaryDto;
import com.krushimitra.dto.TenantOnboardingRequest;
import com.krushimitra.dto.TenantSettingsRequest;
import com.krushimitra.dto.TenantUsageDto;

/**
 * Multi-tenant SaaS subscription lifecycle, onboarding, quota enforcement, and tenant settings service.
 */
public interface TenantSubscriptionService {

	TenantUsageDto onboardTenantOrganization(TenantOnboardingRequest request);

	TenantUsageDto createTenantByAdmin(AdminTenantCreateRequest request, Long adminUserId);

	TenantUsageDto getTenantUsage(Long targetTenantId);

	List<TenantUsageDto> getManageableTenantUsages();

	TenantUsageDto updateTenantSettings(Long targetTenantId, TenantSettingsRequest request, Long adminUserId);

	List<SubscriptionPlanDetailDto> getPlans(boolean activeOnly);

	SubscriptionPlanDetailDto savePlan(SubscriptionPlanRequest request, Long adminUserId);

	SubscriptionSummaryDto assignOrRenewSubscription(SubscriptionAssignRequest request, Long adminUserId);

	void assertCanRegisterFarmer(Long tenantId);

	void assertCanRegisterAdvisor(Long tenantId);

	void assertCanCreateFarm(Long tenantId, Long farmerId);

	void assertCanRunAiDiseaseScan(Long tenantId);

	void assertVoiceAssistantEnabled(Long tenantId);

	int processSubscriptionLifecycle();
}
