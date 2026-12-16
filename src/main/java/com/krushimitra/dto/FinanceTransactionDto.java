package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FinanceTransactionDto(
		Long id,
		String entryType,
		String category,
		BigDecimal amount,
		LocalDate transactionDate,
		Long farmId,
		String farmName,
		Long fieldId,
		String fieldName,
		Long cropCycleId,
		String cropName,
		String description,
		String paymentMode,
		BigDecimal quantity,
		String unit,
		BigDecimal unitPrice,
		String counterpartyName,
		boolean receiptAvailable,
		String receiptFilename
) {
}
