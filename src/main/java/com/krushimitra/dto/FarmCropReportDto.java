package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record FarmCropReportDto(
		BigDecimal totalExpenses,
		BigDecimal totalIncome,
		BigDecimal netProfitLoss,
		List<FarmFinanceRow> farmWiseFinances,
		List<CropCycleReportRow> cropWiseReports,
		List<CropCycleReportRow> harvestHistory
) {

	public record FarmFinanceRow(
			Long farmId,
			String farmName,
			BigDecimal expenses,
			BigDecimal income,
			BigDecimal netProfitLoss
	) {
	}

	public record CropCycleReportRow(
			Long cycleId,
			String farmName,
			String fieldName,
			String cropName,
			String season,
			LocalDate sowingDate,
			LocalDate expectedHarvestDate,
			LocalDate actualHarvestDate,
			BigDecimal expectedYield,
			BigDecimal actualYield,
			String yieldUnit,
			String status,
			BigDecimal expenses,
			BigDecimal income,
			BigDecimal netProfitLoss
	) {
	}
}
