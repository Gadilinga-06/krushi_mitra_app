package com.krushimitra.service;

import java.util.List;

import org.springframework.data.domain.Page;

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

public interface AdminDashboardService {

	AdminDashboardStatsDto getStats();

	Page<UserSummaryDto> searchUsers(String search, String role, int page, int size, String sortBy, String sortDir);

	UserSummaryDto updateUserStatus(Long targetUserId, UserStatus status, Long adminUserId);

	Page<TenantSummaryDto> getTenants(int page, int size);

	TenantSummaryDto updateTenantStatus(Long targetTenantId, TenantStatus status, Long adminUserId);

	List<SubscriptionPlanDto> getSubscriptionPlans();

	Page<SubscriptionSummaryDto> getSubscriptions(int page, int size);

	SubscriptionSummaryDto updateSubscriptionStatus(Long subscriptionId, SubscriptionStatus status, Long adminUserId);

	Page<AdminCropDto> getCrops(int page, int size);

	AdminCropDto createCrop(CropRequest request, Long adminUserId);

	List<CommodityDto> getCommodities();

	CommodityDto createCommodity(CommodityRequest request, Long adminUserId);

	Page<AdminSchemeDto> getSchemes(int page, int size);

	AdminSchemeDto createScheme(GovernmentSchemeRequest request, Long adminUserId);

	Page<AdminAnnouncementDto> getAnnouncements(int page, int size);

	AdminAnnouncementDto createAnnouncement(AnnouncementRequest request, Long adminUserId);

	Page<AuditLogDto> getAuditLogs(String actionFilter, int page, int size);
}
