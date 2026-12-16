package com.krushimitra.service;

import java.util.List;

import com.krushimitra.dto.FarmCreateRequest;
import com.krushimitra.dto.FarmDetailDto;
import com.krushimitra.dto.FarmSummaryDto;
import com.krushimitra.dto.FieldDetailDto;
import com.krushimitra.dto.FieldRequest;

public interface FarmManagementService {

	List<FarmSummaryDto> getFarmerFarms(Long farmerId, boolean includeArchived);

	FarmDetailDto getFarmDetails(Long farmerId, Long farmId);

	FarmSummaryDto createFarm(Long farmerId, FarmCreateRequest request);

	FarmSummaryDto updateFarm(Long farmerId, Long farmId, FarmCreateRequest request);

	void archiveFarm(Long farmerId, Long farmId);

	FieldDetailDto createField(Long farmerId, Long farmId, FieldRequest request);

	FieldDetailDto updateField(Long farmerId, Long fieldId, FieldRequest request);

	void archiveField(Long farmerId, Long fieldId);
}
