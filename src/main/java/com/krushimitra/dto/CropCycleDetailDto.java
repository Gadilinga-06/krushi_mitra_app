package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CropCycleDetailDto(
		Long id,
		Long farmId,
		String farmName,
		Long fieldId,
		String fieldName,
		Long cropId,
		String cropNameEn,
		String cropNameKn,
		String season,
		LocalDate sowingDate,
		LocalDate expectedHarvestDate,
		LocalDate actualHarvestDate,
		String seedVariety,
		BigDecimal seedQuantity,
		String seedUnit,
		BigDecimal expectedYieldQuintals,
		BigDecimal actualYieldQuintals,
		String yieldUnit,
		String status,
		String notes,
		List<CropActivityDto> activities,
		BigDecimal cycleExpenses,
		BigDecimal cycleIncome
) {
}
