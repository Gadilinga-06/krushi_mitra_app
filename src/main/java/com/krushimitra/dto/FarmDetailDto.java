package com.krushimitra.dto;

import java.math.BigDecimal;
import java.util.List;

public record FarmDetailDto(
		FarmSummaryDto farm,
		List<FieldDetailDto> fields,
		BigDecimal totalExpenses,
		BigDecimal totalIncome
) {
}
