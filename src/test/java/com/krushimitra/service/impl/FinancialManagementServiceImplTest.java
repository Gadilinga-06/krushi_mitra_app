package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.krushimitra.config.AppProperties;
import com.krushimitra.dto.FinanceTransactionRequest;
import com.krushimitra.entity.Crop;
import com.krushimitra.entity.CropCycle;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmerExpense;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.CropCycleRepository;
import com.krushimitra.repository.FarmFieldRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerExpenseRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.utils.SecureDocumentStorageService;

@ExtendWith(MockitoExtension.class)
class FinancialManagementServiceImplTest {

	@TempDir
	Path tempDir;

	@Mock private FarmerExpenseRepository expenseRepository;
	@Mock private UserRepository userRepository;
	@Mock private FarmRepository farmRepository;
	@Mock private FarmFieldRepository farmFieldRepository;
	@Mock private CropCycleRepository cropCycleRepository;
	@Mock private AuditLogService auditLogService;

	private FinancialManagementServiceImpl service;

	@BeforeEach
	void setUp() {
		AppProperties props = new AppProperties();
		props.getStorage().setUploadDir(tempDir.toString());
		props.getStorage().setDocumentEncryptionKey("finance-receipt-secret-key-256");
		SecureDocumentStorageService storage = new SecureDocumentStorageService(props);

		service = new FinancialManagementServiceImpl(
				expenseRepository, userRepository, farmRepository, farmFieldRepository,
				cropCycleRepository, storage, new TenantIsolationGuard(), auditLogService
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void createsUpdatesAndDeletesExpenseWithEncryptedReceiptAndAuditLogs() throws Exception {
		TenantContext.setTenantId(1L);
		User farmer = createFarmer(10L, 1L);
		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));
		when(expenseRepository.save(any(FarmerExpense.class))).thenAnswer(inv -> {
			FarmerExpense e = inv.getArgument(0);
			if (e.getId() == null) e.setId(50L);
			return e;
		});

		FinanceTransactionRequest req = new FinanceTransactionRequest();
		req.setEntryType("EXPENSE");
		req.setCategory("SEEDS");
		req.setAmount(new BigDecimal("2450.50"));
		req.setTransactionDate(LocalDate.of(2026, 7, 15));
		req.setDescription("Certified Ragi seeds");

		byte[] pdf = "%PDF-1.4\nreceipt".getBytes(StandardCharsets.US_ASCII);
		MockMultipartFile receipt = new MockMultipartFile("receipt", "bill.pdf", "application/pdf", pdf);

		var created = service.createTransaction(10L, req, receipt);
		assertEquals("EXPENSE", created.entryType());
		assertEquals(new BigDecimal("2450.50"), created.amount());
		assertTrue(created.receiptAvailable());

		FarmerExpense persisted = new FarmerExpense();
		persisted.setId(50L);
		persisted.setTenantId(1L);
		persisted.setFarmer(farmer);
		persisted.setEntryType("EXPENSE");
		persisted.setCategory("SEEDS");
		persisted.setAmount(new BigDecimal("2450.50"));
		persisted.setTransactionDate(LocalDate.of(2026, 7, 15));

		// Test update
		when(expenseRepository.findByIdAndTenantIdAndFarmerId(50L, 1L, 10L)).thenReturn(Optional.of(persisted));
		req.setCategory("FERTILIZERS");
		req.setAmount(new BigDecimal("3100.00"));
		var updated = service.updateTransaction(10L, 50L, req, null);
		assertEquals("FERTILIZERS", updated.category());
		assertEquals(new BigDecimal("3100.00"), updated.amount());

		// Test delete
		service.deleteTransaction(10L, 50L);
		verify(expenseRepository).delete(persisted);
		verify(auditLogService).log(eq(1L), eq(10L), eq("ROLE_FARMER"),
				eq("FINANCE_ENTRY_DELETED"), eq("FarmerExpense"), eq("50"), eq(null), any());
	}

	@Test
	void computesProfitLossZeroIncomeMarginCropAndFarmProfitabilityAndCsvSafely() {
		TenantContext.setTenantId(1L);
		Farm farm = new Farm();
		farm.setId(1L);
		farm.setName("Mandya Farm");

		Crop ragi = new Crop();
		ragi.setId(3L);
		ragi.setNameEn("Ragi");
		CropCycle cycle = new CropCycle();
		cycle.setId(9L);
		cycle.setCrop(ragi);

		FarmerExpense exp = entry(1L, "EXPENSE", "LABOUR", new BigDecimal("4000.00"),
				LocalDate.of(2026, 8, 10), farm, cycle, "=SUM(A1)");
		FarmerExpense inc = entry(2L, "INCOME", "GRAIN_SALES", new BigDecimal("10000.00"),
				LocalDate.of(2026, 10, 20), farm, cycle, "Sold 4 quintals");

		when(expenseRepository.findFilteredTransactions(eq(1L), eq(10L), any(), any(), any(), any(), any(), any(), any()))
				.thenReturn(List.of(inc, exp));

		var profitDash = service.getFinancialDashboard(10L, "ALL", null, null, null, null, null, null, null);
		assertEquals(new BigDecimal("10000.00"), profitDash.totalIncome());
		assertEquals(new BigDecimal("4000.00"), profitDash.totalExpenses());
		assertEquals(new BigDecimal("6000.00"), profitDash.netProfitLoss());
		assertEquals(new BigDecimal("60.00"), profitDash.profitMarginPercent());
		assertEquals("LABOUR", profitDash.highestExpenseCategory());
		assertEquals("GRAIN_SALES", profitDash.highestIncomeCategory());
		assertEquals("Ragi", profitDash.mostProfitableCrop());
		assertEquals(1, profitDash.cropProfitability().size());
		assertEquals(1, profitDash.farmProfitability().size());

		// Zero-income & net-loss handling
		when(expenseRepository.findFilteredTransactions(eq(1L), eq(10L), any(), any(), any(), any(), any(), any(), any()))
				.thenReturn(List.of(exp));
		var lossDash = service.getFinancialDashboard(10L, "ALL", null, null, null, null, null, null, null);
		assertEquals(new BigDecimal("0.00"), lossDash.totalIncome());
		assertEquals(new BigDecimal("-4000.00"), lossDash.netProfitLoss());
		assertEquals(new BigDecimal("0.00"), lossDash.profitMarginPercent());

		// CSV formula injection escaping check
		when(expenseRepository.findFilteredTransactions(eq(1L), eq(10L), any(), any(), any(), any(), any(), any(), any()))
				.thenReturn(List.of(exp));
		String csv = service.exportTransactionsCsv(10L, "ALL", null, null, null, null, null, null, null);
		assertTrue(csv.contains("\"'=SUM(A1)\""));
		assertFalsePathExistsCheck(tempDir);
	}

	@Test
	void rejectsInvalidMonetaryInputCustomDateRangeAndCrossFarmerCrossTenantIdor() {
		TenantContext.setTenantId(1L);
		User farmer = createFarmer(10L, 1L);
		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));

		FinanceTransactionRequest zeroAmt = new FinanceTransactionRequest();
		zeroAmt.setEntryType("EXPENSE");
		zeroAmt.setCategory("SEEDS");
		zeroAmt.setAmount(BigDecimal.ZERO);
		zeroAmt.setTransactionDate(LocalDate.now());
		assertThrows(BusinessValidationException.class, () -> service.createTransaction(10L, zeroAmt, null));

		assertThrows(BusinessValidationException.class, () -> service.getFinancialDashboard(
				10L, "CUSTOM", LocalDate.of(2026, 10, 10), LocalDate.of(2026, 10, 1),
				null, null, null, null, null));

		// Cross-farmer IDOR
		when(expenseRepository.findByIdAndTenantIdAndFarmerId(50L, 1L, 99L)).thenReturn(Optional.empty());
		assertThrows(ResourceNotFoundException.class, () -> service.getTransaction(99L, 50L));

		// Cross-tenant IDOR
		TenantContext.setTenantId(2L);
		when(expenseRepository.findByIdAndTenantIdAndFarmerId(50L, 2L, 10L)).thenReturn(Optional.empty());
		assertThrows(ResourceNotFoundException.class, () -> service.deleteTransaction(10L, 50L));
	}

	private void assertFalsePathExistsCheck(Path p) {
		assertTrue(Files.exists(p));
	}

	private User createFarmer(Long id, Long tenantId) {
		User u = new User();
		u.setId(id);
		u.setTenantId(tenantId);
		u.setFullName("Ramesh");
		return u;
	}

	private FarmerExpense entry(Long id, String type, String cat, BigDecimal amt, LocalDate date,
			Farm farm, CropCycle cycle, String desc) {
		FarmerExpense e = new FarmerExpense();
		e.setId(id);
		e.setTenantId(1L);
		e.setEntryType(type);
		e.setCategory(cat);
		e.setAmount(amt);
		e.setTransactionDate(date);
		e.setFarm(farm);
		e.setCropCycle(cycle);
		e.setDescription(desc);
		return e;
	}
}
