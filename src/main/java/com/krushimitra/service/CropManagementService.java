package com.krushimitra.service;

import java.util.List;

import com.krushimitra.dto.CropActivityDto;
import com.krushimitra.dto.CropActivityRequest;
import com.krushimitra.dto.CropCatalogItemDto;
import com.krushimitra.dto.CropCycleCreateRequest;
import com.krushimitra.dto.CropCycleDetailDto;
import com.krushimitra.dto.CropCycleUpdateRequest;
import com.krushimitra.dto.FarmCropReportDto;

public interface CropManagementService {

	List<CropCatalogItemDto> getActiveCropCatalogue();

	List<CropCycleDetailDto> getCropCyclesForFarmer(Long farmerId);

	CropCycleDetailDto getCropCycleDetails(Long farmerId, Long cycleId);

	CropCycleDetailDto createCropCycle(Long farmerId, CropCycleCreateRequest request);

	CropCycleDetailDto updateCropCycle(Long farmerId, Long cycleId, CropCycleUpdateRequest request);

	CropActivityDto addCropActivity(Long farmerId, Long cycleId, CropActivityRequest request);

	void markActivityCompleted(Long farmerId, Long activityId);

	void deleteActivity(Long farmerId, Long activityId);

	FarmCropReportDto getFarmAndCropReports(Long farmerId);
}
