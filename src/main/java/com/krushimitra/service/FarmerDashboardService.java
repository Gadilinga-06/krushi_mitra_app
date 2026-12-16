package com.krushimitra.service;

import com.krushimitra.dto.AdvisorQueryCreateRequest;
import com.krushimitra.dto.CropCycleCreateRequest;
import com.krushimitra.dto.FarmCreateRequest;
import com.krushimitra.dto.FarmerDashboardDto;
import com.krushimitra.dto.FinancialEntryRequest;

public interface FarmerDashboardService {

	FarmerDashboardDto getDashboard(Long farmerId);

	void addFarm(Long farmerId, FarmCreateRequest request);

	void addCropCycle(Long farmerId, CropCycleCreateRequest request);

	void addFinancialEntry(Long farmerId, FinancialEntryRequest request);

	void submitAdvisorQuery(Long farmerId, AdvisorQueryCreateRequest request);

	void markNotificationRead(Long farmerId, Long notificationId);

	void updatePreferredLanguage(Long farmerId, String languageCode);
}
