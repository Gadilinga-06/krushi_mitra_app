package com.krushimitra.dto;

import java.math.BigDecimal;
import java.util.List;

public record FieldDetailDto(
		Long id,
		Long farmId,
		String name,
		String surveyNumber,
		BigDecimal areaAcres,
		String areaUnit,
		String soilType,
		BigDecimal soilPh,
		String irrigationType,
		String waterAvailability,
		String notes,
		boolean archived,
		String currentCropName,
		List<String> previousCrops
) {
}
