package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record FinanceDashboardDto(
		String rangePreset,
		LocalDate fromDate,
		LocalDate toDate,
		BigDecimal totalIncome,
		BigDecimal totalExpenses,
		BigDecimal netProfitLoss,
		BigDecimal profitMarginPercent,
		String highestExpenseCategory,
		BigDecimal highestExpenseAmount,
		String highestIncomeCategory,
		BigDecimal highestIncomeAmount,
		String mostProfitableCrop,
		BigDecimal mostProfitableCropNet,
		List<MonthlySummaryRow> monthlyTrends,
		List<YearlySummaryRow> yearlySummaries,
		List<CategoryBreakdownRow> expenseCategories,
		List<CategoryBreakdownRow> incomeCategories,
		List<CropProfitRow> cropProfitability,
		List<FarmProfitRow> farmProfitability,
		List<FinanceTransactionDto> transactions
) {

	public record MonthlySummaryRow(String monthKey, String monthLabel, BigDecimal income, BigDecimal expenses, BigDecimal net) {
	}

	public record YearlySummaryRow(int year, BigDecimal income, BigDecimal expenses, BigDecimal net) {
	}

	public record CategoryBreakdownRow(String category, BigDecimal amount, BigDecimal sharePercent) {
	}

	public record CropProfitRow(
			Long cropCycleId,
			String cropName,
			String farmName,
			BigDecimal income,
			BigDecimal expenses,
			BigDecimal netProfitLoss,
			BigDecimal marginPercent
	) {
	}

	public record FarmProfitRow(
			Long farmId,
			String farmName,
			BigDecimal income,
			BigDecimal expenses,
			BigDecimal netProfitLoss
	) {
	}
}
