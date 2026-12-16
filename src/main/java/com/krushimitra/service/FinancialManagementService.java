package com.krushimitra.service;

import java.time.LocalDate;

import org.springframework.web.multipart.MultipartFile;

import com.krushimitra.dto.FinanceDashboardDto;
import com.krushimitra.dto.FinanceTransactionDto;
import com.krushimitra.dto.FinanceTransactionRequest;

public interface FinancialManagementService {

	FinanceDashboardDto getFinancialDashboard(
			Long farmerId,
			String rangePreset,
			LocalDate customFrom,
			LocalDate customTo,
			String entryType,
			String category,
			Long farmId,
			Long cropCycleId,
			String search
	);

	FinanceTransactionDto getTransaction(Long farmerId, Long transactionId);

	FinanceTransactionDto createTransaction(Long farmerId, FinanceTransactionRequest request, MultipartFile receiptFile);

	FinanceTransactionDto updateTransaction(
			Long farmerId,
			Long transactionId,
			FinanceTransactionRequest request,
			MultipartFile receiptFile
	);

	void deleteTransaction(Long farmerId, Long transactionId);

	AuthorizedReceipt loadAuthorizedReceipt(Long farmerId, Long transactionId);

	String exportTransactionsCsv(
			Long farmerId,
			String rangePreset,
			LocalDate customFrom,
			LocalDate customTo,
			String entryType,
			String category,
			Long farmId,
			Long cropCycleId,
			String search
	);

	byte[] exportTransactionsPdf(
			Long farmerId,
			String rangePreset,
			LocalDate customFrom,
			LocalDate customTo,
			String entryType,
			String category,
			Long farmId,
			Long cropCycleId,
			String search
	);

	record AuthorizedReceipt(byte[] bytes, String contentType, String filename) {
	}
}
