package com.krushimitra.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.krushimitra.constants.ExpenseCategory;
import com.krushimitra.constants.IncomeCategory;
import com.krushimitra.constants.RoleName;
import com.krushimitra.dto.FinanceDashboardDto;
import com.krushimitra.dto.FinanceDashboardDto.CategoryBreakdownRow;
import com.krushimitra.dto.FinanceDashboardDto.CropProfitRow;
import com.krushimitra.dto.FinanceDashboardDto.FarmProfitRow;
import com.krushimitra.dto.FinanceDashboardDto.MonthlySummaryRow;
import com.krushimitra.dto.FinanceDashboardDto.YearlySummaryRow;
import com.krushimitra.dto.FinanceTransactionDto;
import com.krushimitra.dto.FinanceTransactionRequest;
import com.krushimitra.entity.CropCycle;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmField;
import com.krushimitra.entity.FarmerExpense;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.CropCycleRepository;
import com.krushimitra.repository.FarmFieldRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerExpenseRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.service.FinancialManagementService;
import com.krushimitra.utils.DateTimeUtils;
import com.krushimitra.utils.SecureDocumentStorageService;
import com.krushimitra.utils.SimplePdfReportBuilder;

@Service
public class FinancialManagementServiceImpl implements FinancialManagementService {

	private static final BigDecimal HUNDRED = new BigDecimal("100");

	private final FarmerExpenseRepository expenseRepository;
	private final UserRepository userRepository;
	private final FarmRepository farmRepository;
	private final FarmFieldRepository farmFieldRepository;
	private final CropCycleRepository cropCycleRepository;
	private final SecureDocumentStorageService documentStorageService;
	private final TenantIsolationGuard tenantIsolationGuard;
	private final AuditLogService auditLogService;

	public FinancialManagementServiceImpl(
			FarmerExpenseRepository expenseRepository,
			UserRepository userRepository,
			FarmRepository farmRepository,
			FarmFieldRepository farmFieldRepository,
			CropCycleRepository cropCycleRepository,
			SecureDocumentStorageService documentStorageService,
			TenantIsolationGuard tenantIsolationGuard,
			AuditLogService auditLogService) {
		this.expenseRepository = expenseRepository;
		this.userRepository = userRepository;
		this.farmRepository = farmRepository;
		this.farmFieldRepository = farmFieldRepository;
		this.cropCycleRepository = cropCycleRepository;
		this.documentStorageService = documentStorageService;
		this.tenantIsolationGuard = tenantIsolationGuard;
		this.auditLogService = auditLogService;
	}

	@Override
	@Transactional(readOnly = true)
	public FinanceDashboardDto getFinancialDashboard(
			Long farmerId,
			String rangePreset,
			LocalDate customFrom,
			LocalDate customTo,
			String entryType,
			String category,
			Long farmId,
			Long cropCycleId,
			String search) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		DateWindow window = resolveDateWindow(rangePreset, customFrom, customTo);

		List<FarmerExpense> rows = expenseRepository.findFilteredTransactions(
				tenantId, farmerId,
				trimOrNull(entryType), trimOrNull(category),
				farmId, cropCycleId,
				window.from(), window.to(),
				trimOrNull(search)
		);

		List<FarmerExpense> expenses = rows.stream().filter(r -> "EXPENSE".equalsIgnoreCase(r.getEntryType())).toList();
		List<FarmerExpense> incomes = rows.stream().filter(r -> "INCOME".equalsIgnoreCase(r.getEntryType())).toList();

		BigDecimal totalExpenses = sumAmounts(expenses);
		BigDecimal totalIncome = sumAmounts(incomes);
		BigDecimal netProfitLoss = totalIncome.subtract(totalExpenses);
		BigDecimal profitMarginPercent = computeMargin(netProfitLoss, totalIncome);

		List<CategoryBreakdownRow> expenseCats = buildCategoryBreakdown(expenses, totalExpenses);
		List<CategoryBreakdownRow> incomeCats = buildCategoryBreakdown(incomes, totalIncome);

		String highestExpCat = expenseCats.isEmpty() ? null : expenseCats.get(0).category();
		BigDecimal highestExpAmt = expenseCats.isEmpty() ? BigDecimal.ZERO : expenseCats.get(0).amount();
		String highestIncCat = incomeCats.isEmpty() ? null : incomeCats.get(0).category();
		BigDecimal highestIncAmt = incomeCats.isEmpty() ? BigDecimal.ZERO : incomeCats.get(0).amount();

		List<MonthlySummaryRow> monthlyTrends = buildMonthlyTrends(rows);
		List<YearlySummaryRow> yearlySummaries = buildYearlySummaries(rows);
		List<CropProfitRow> cropProfitability = buildCropProfitability(rows);
		List<FarmProfitRow> farmProfitability = buildFarmProfitability(rows);

		CropProfitRow topCrop = cropProfitability.stream()
				.max(Comparator.comparing(CropProfitRow::netProfitLoss))
				.orElse(null);

		List<FinanceTransactionDto> txDtos = rows.stream().map(this::toDto).toList();

		return new FinanceDashboardDto(
				window.preset(),
				window.from(),
				window.to(),
				totalIncome,
				totalExpenses,
				netProfitLoss,
				profitMarginPercent,
				highestExpCat,
				highestExpAmt,
				highestIncCat,
				highestIncAmt,
				topCrop != null ? topCrop.cropName() : null,
				topCrop != null ? topCrop.netProfitLoss() : BigDecimal.ZERO,
				monthlyTrends,
				yearlySummaries,
				expenseCats,
				incomeCats,
				cropProfitability,
				farmProfitability,
				txDtos
		);
	}

	@Override
	@Transactional(readOnly = true)
	public FinanceTransactionDto getTransaction(Long farmerId, Long transactionId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		FarmerExpense entry = expenseRepository.findByIdAndTenantIdAndFarmerId(transactionId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Financial entry not found in your account."));
		return toDto(entry);
	}

	@Override
	@Transactional
	public FinanceTransactionDto createTransaction(
			Long farmerId,
			FinanceTransactionRequest request,
			MultipartFile receiptFile) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User farmer = userRepository.findByIdAndTenantId(farmerId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Farmer account not found."));

		FarmerExpense entry = new FarmerExpense();
		entry.setTenantId(tenantId);
		entry.setFarmer(farmer);
		populateAndValidateEntry(tenantId, farmerId, entry, request);

		if (receiptFile != null && !receiptFile.isEmpty()) {
			var stored = documentStorageService.validateEncryptAndStoreReceipt(receiptFile, tenantId, farmerId);
			entry.setReceiptStorageKey(stored.storageKey());
			entry.setReceiptFilename(stored.originalFilename());
			entry.setReceiptContentType(stored.contentType());
		}

		entry = expenseRepository.save(entry);
		auditLogService.log(tenantId, farmerId, RoleName.ROLE_FARMER.name(),
				"FINANCE_ENTRY_CREATED", "FarmerExpense", String.valueOf(entry.getId()), null,
				entry.getEntryType() + " ₹" + entry.getAmount() + " (" + entry.getCategory() + ")");
		return toDto(entry);
	}

	@Override
	@Transactional
	public FinanceTransactionDto updateTransaction(
			Long farmerId,
			Long transactionId,
			FinanceTransactionRequest request,
			MultipartFile receiptFile) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		FarmerExpense entry = expenseRepository.findByIdAndTenantIdAndFarmerId(transactionId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Financial entry not found in your account."));

		populateAndValidateEntry(tenantId, farmerId, entry, request);

		if (receiptFile != null && !receiptFile.isEmpty()) {
			String oldKey = entry.getReceiptStorageKey();
			var stored = documentStorageService.validateEncryptAndStoreReceipt(receiptFile, tenantId, farmerId);
			entry.setReceiptStorageKey(stored.storageKey());
			entry.setReceiptFilename(stored.originalFilename());
			entry.setReceiptContentType(stored.contentType());
			documentStorageService.deleteIfExists(oldKey);
		}

		entry = expenseRepository.save(entry);
		auditLogService.log(tenantId, farmerId, RoleName.ROLE_FARMER.name(),
				"FINANCE_ENTRY_UPDATED", "FarmerExpense", String.valueOf(entry.getId()), null,
				"Updated " + entry.getEntryType() + " ₹" + entry.getAmount());
		return toDto(entry);
	}

	@Override
	@Transactional
	public void deleteTransaction(Long farmerId, Long transactionId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		FarmerExpense entry = expenseRepository.findByIdAndTenantIdAndFarmerId(transactionId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Financial entry not found in your account."));
		String oldKey = entry.getReceiptStorageKey();
		expenseRepository.delete(entry);
		documentStorageService.deleteIfExists(oldKey);

		auditLogService.log(tenantId, farmerId, RoleName.ROLE_FARMER.name(),
				"FINANCE_ENTRY_DELETED", "FarmerExpense", String.valueOf(transactionId), null,
				"Deleted financial entry #" + transactionId);
	}

	@Override
	@Transactional(readOnly = true)
	public AuthorizedReceipt loadAuthorizedReceipt(Long farmerId, Long transactionId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		FarmerExpense entry = expenseRepository.findByIdAndTenantIdAndFarmerId(transactionId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Receipt not found in your account."));
		if (!StringUtils.hasText(entry.getReceiptStorageKey())) {
			throw new ResourceNotFoundException("No receipt attached to this transaction.");
		}
		byte[] bytes = documentStorageService.loadAndDecryptReceipt(entry.getReceiptStorageKey());
		return new AuthorizedReceipt(
				bytes,
				StringUtils.hasText(entry.getReceiptContentType()) ? entry.getReceiptContentType() : "application/octet-stream",
				StringUtils.hasText(entry.getReceiptFilename()) ? entry.getReceiptFilename() : "receipt"
		);
	}

	@Override
	@Transactional(readOnly = true)
	public String exportTransactionsCsv(
			Long farmerId,
			String rangePreset,
			LocalDate customFrom,
			LocalDate customTo,
			String entryType,
			String category,
			Long farmId,
			Long cropCycleId,
			String search) {
		FinanceDashboardDto data = getFinancialDashboard(
				farmerId, rangePreset, customFrom, customTo, entryType, category, farmId, cropCycleId, search);

		StringBuilder sb = new StringBuilder();
		sb.append("Date,Type,Category,Amount(INR),Farm,Field,Crop,Quantity,Unit,UnitPrice(INR),Market/Buyer,PaymentMode,Description\n");
		for (FinanceTransactionDto tx : data.transactions()) {
			sb.append(csvCell(tx.transactionDate() != null ? tx.transactionDate().toString() : "")).append(',')
					.append(csvCell(tx.entryType())).append(',')
					.append(csvCell(tx.category())).append(',')
					.append(tx.amount() != null ? tx.amount().toPlainString() : "0.00").append(',')
					.append(csvCell(tx.farmName())).append(',')
					.append(csvCell(tx.fieldName())).append(',')
					.append(csvCell(tx.cropName())).append(',')
					.append(tx.quantity() != null ? tx.quantity().toPlainString() : "").append(',')
					.append(csvCell(tx.unit())).append(',')
					.append(tx.unitPrice() != null ? tx.unitPrice().toPlainString() : "").append(',')
					.append(csvCell(tx.counterpartyName())).append(',')
					.append(csvCell(tx.paymentMode())).append(',')
					.append(csvCell(tx.description())).append('\n');
		}
		return sb.toString();
	}

	private void populateAndValidateEntry(
			Long tenantId,
			Long farmerId,
			FarmerExpense entry,
			FinanceTransactionRequest request) {
		String type = request.getEntryType().trim().toUpperCase(Locale.ROOT);
		if (!"EXPENSE".equals(type) && !"INCOME".equals(type)) {
			throw new BusinessValidationException("Entry type must be EXPENSE or INCOME.");
		}
		if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
			throw new BusinessValidationException("Financial amount must be greater than zero.");
		}

		String normalizedCat = validateCategory(type, request.getCategory());

		Farm farm = null;
		if (request.getFarmId() != null) {
			farm = farmRepository.findByIdAndTenantIdAndFarmerId(request.getFarmId(), tenantId, farmerId)
					.orElseThrow(() -> new ResourceNotFoundException("Selected farm not found in your account."));
		}

		FarmField field = null;
		if (request.getFieldId() != null) {
			field = farmFieldRepository.findByIdAndTenantIdAndFarmFarmerId(request.getFieldId(), tenantId, farmerId)
					.orElseThrow(() -> new ResourceNotFoundException("Selected field not found in your farms."));
			if (farm == null) {
				farm = field.getFarm();
			}
		}

		CropCycle cycle = null;
		if (request.getCropCycleId() != null) {
			cycle = cropCycleRepository.findByIdAndTenantIdAndFarmerId(request.getCropCycleId(), tenantId, farmerId)
					.orElseThrow(() -> new ResourceNotFoundException("Selected crop cycle not found in your account."));
			if (field == null) {
				field = cycle.getField();
			}
			if (farm == null && field != null) {
				farm = field.getFarm();
			}
		}

		entry.setEntryType(type);
		entry.setCategory(normalizedCat);
		entry.setAmount(request.getAmount().setScale(2, RoundingMode.HALF_UP));
		entry.setTransactionDate(request.getTransactionDate());
		entry.setFarm(farm);
		entry.setField(field);
		entry.setCropCycle(cycle);
		entry.setDescription(trimOrNull(request.getDescription()));
		entry.setPaymentMode(StringUtils.hasText(request.getPaymentMode())
				? request.getPaymentMode().trim().toUpperCase(Locale.ROOT) : "CASH");
		entry.setQuantity(request.getQuantity() != null ? request.getQuantity().setScale(2, RoundingMode.HALF_UP) : null);
		entry.setUnit(trimOrNull(request.getUnit()));
		entry.setUnitPrice(request.getUnitPrice() != null ? request.getUnitPrice().setScale(2, RoundingMode.HALF_UP) : null);
		entry.setCounterpartyName(trimOrNull(request.getCounterpartyName()));
	}

	private String validateCategory(String type, String rawCategory) {
		if (!StringUtils.hasText(rawCategory)) {
			throw new BusinessValidationException("Category is required.");
		}
		String normalized = rawCategory.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
		if ("EXPENSE".equals(type)) {
			if ("FERTILIZATION".equals(normalized) || "FERTILIZER".equals(normalized)) normalized = "FERTILIZERS";
			if ("SPRAYING".equals(normalized) || "PESTICIDE".equals(normalized)) normalized = "PESTICIDES";
			if ("SEED".equals(normalized)) normalized = "SEEDS";
			if ("OTHER".equals(normalized)) normalized = "OTHER_EXPENSES";
			for (ExpenseCategory ec : ExpenseCategory.values()) {
				if (ec.name().equals(normalized) || ec.getLabelEn().equalsIgnoreCase(rawCategory.trim())) {
					return ec.name();
				}
			}
			throw new BusinessValidationException("Unsupported expense category: " + rawCategory);
		}
		if ("OTHER".equals(normalized)) normalized = "OTHER_AGRICULTURAL_INCOME";
		for (IncomeCategory ic : IncomeCategory.values()) {
			if (ic.name().equals(normalized) || ic.getLabelEn().equalsIgnoreCase(rawCategory.trim())) {
				return ic.name();
			}
		}
		throw new BusinessValidationException("Unsupported income category: " + rawCategory);
	}

	private DateWindow resolveDateWindow(String rangePreset, LocalDate customFrom, LocalDate customTo) {
		LocalDate today = DateTimeUtils.todayIst();
		String preset = StringUtils.hasText(rangePreset) ? rangePreset.trim().toUpperCase(Locale.ROOT) : "THIS_YEAR";
		return switch (preset) {
			case "TODAY" -> new DateWindow("TODAY", today, today);
			case "THIS_WEEK" -> new DateWindow("THIS_WEEK", today.with(DayOfWeek.MONDAY), today);
			case "THIS_MONTH" -> new DateWindow("THIS_MONTH", today.withDayOfMonth(1), today);
			case "LAST_3_MONTHS" -> new DateWindow("LAST_3_MONTHS", today.minusMonths(3), today);
			case "ALL" -> new DateWindow("ALL", null, null);
			case "CUSTOM" -> {
				if (customFrom != null && customTo != null && customFrom.isAfter(customTo)) {
					throw new BusinessValidationException("Custom start date cannot be after end date.");
				}
				yield new DateWindow("CUSTOM", customFrom, customTo);
			}
			default -> new DateWindow("THIS_YEAR", today.withDayOfYear(1), today);
		};
	}

	private BigDecimal sumAmounts(List<FarmerExpense> list) {
		return list.stream()
				.map(FarmerExpense::getAmount)
				.filter(a -> a != null)
				.reduce(BigDecimal.ZERO, BigDecimal::add)
				.setScale(2, RoundingMode.HALF_UP);
	}

	private BigDecimal computeMargin(BigDecimal net, BigDecimal totalIncome) {
		if (totalIncome == null || totalIncome.compareTo(BigDecimal.ZERO) <= 0) {
			return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
		}
		return net.multiply(HUNDRED).divide(totalIncome, 2, RoundingMode.HALF_UP);
	}

	private List<CategoryBreakdownRow> buildCategoryBreakdown(List<FarmerExpense> list, BigDecimal total) {
		Map<String, BigDecimal> grouped = new LinkedHashMap<>();
		for (FarmerExpense item : list) {
			grouped.merge(item.getCategory(), item.getAmount(), BigDecimal::add);
		}
		return grouped.entrySet().stream()
				.sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
				.map(e -> new CategoryBreakdownRow(
						e.getKey(),
						e.getValue().setScale(2, RoundingMode.HALF_UP),
						total.compareTo(BigDecimal.ZERO) > 0
								? e.getValue().multiply(HUNDRED).divide(total, 2, RoundingMode.HALF_UP)
								: BigDecimal.ZERO))
				.toList();
	}

	private List<MonthlySummaryRow> buildMonthlyTrends(List<FarmerExpense> rows) {
		Map<YearMonth, List<FarmerExpense>> byMonth = rows.stream()
				.filter(r -> r.getTransactionDate() != null)
				.collect(Collectors.groupingBy(r -> YearMonth.from(r.getTransactionDate()), TreeMap::new, Collectors.toList()));

		return byMonth.entrySet().stream()
				.map(e -> {
					BigDecimal inc = sumAmounts(e.getValue().stream().filter(x -> "INCOME".equalsIgnoreCase(x.getEntryType())).toList());
					BigDecimal exp = sumAmounts(e.getValue().stream().filter(x -> "EXPENSE".equalsIgnoreCase(x.getEntryType())).toList());
					String label = e.getKey().getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + e.getKey().getYear();
					return new MonthlySummaryRow(e.getKey().toString(), label, inc, exp, inc.subtract(exp));
				})
				.toList();
	}

	private List<YearlySummaryRow> buildYearlySummaries(List<FarmerExpense> rows) {
		Map<Integer, List<FarmerExpense>> byYear = rows.stream()
				.filter(r -> r.getTransactionDate() != null)
				.collect(Collectors.groupingBy(r -> r.getTransactionDate().getYear(), TreeMap::new, Collectors.toList()));

		return byYear.entrySet().stream()
				.map(e -> {
					BigDecimal inc = sumAmounts(e.getValue().stream().filter(x -> "INCOME".equalsIgnoreCase(x.getEntryType())).toList());
					BigDecimal exp = sumAmounts(e.getValue().stream().filter(x -> "EXPENSE".equalsIgnoreCase(x.getEntryType())).toList());
					return new YearlySummaryRow(e.getKey(), inc, exp, inc.subtract(exp));
				})
				.toList();
	}

	private List<CropProfitRow> buildCropProfitability(List<FarmerExpense> rows) {
		Map<Long, List<FarmerExpense>> byCycle = rows.stream()
				.filter(r -> r.getCropCycle() != null)
				.collect(Collectors.groupingBy(r -> r.getCropCycle().getId(), LinkedHashMap::new, Collectors.toList()));

		return byCycle.values().stream()
				.map(list -> {
					CropCycle cc = list.get(0).getCropCycle();
					BigDecimal inc = sumAmounts(list.stream().filter(x -> "INCOME".equalsIgnoreCase(x.getEntryType())).toList());
					BigDecimal exp = sumAmounts(list.stream().filter(x -> "EXPENSE".equalsIgnoreCase(x.getEntryType())).toList());
					BigDecimal net = inc.subtract(exp);
					String cropName = cc.getCrop() != null ? cc.getCrop().getNameEn() : "Crop #" + cc.getId();
					String farmName = cc.getField() != null && cc.getField().getFarm() != null
							? cc.getField().getFarm().getName() : "";
					return new CropProfitRow(cc.getId(), cropName, farmName, inc, exp, net, computeMargin(net, inc));
				})
				.sorted(Comparator.comparing(CropProfitRow::netProfitLoss).reversed())
				.toList();
	}

	private List<FarmProfitRow> buildFarmProfitability(List<FarmerExpense> rows) {
		Map<Long, List<FarmerExpense>> byFarm = rows.stream()
				.filter(r -> r.getFarm() != null)
				.collect(Collectors.groupingBy(r -> r.getFarm().getId(), LinkedHashMap::new, Collectors.toList()));

		return byFarm.values().stream()
				.map(list -> {
					Farm f = list.get(0).getFarm();
					BigDecimal inc = sumAmounts(list.stream().filter(x -> "INCOME".equalsIgnoreCase(x.getEntryType())).toList());
					BigDecimal exp = sumAmounts(list.stream().filter(x -> "EXPENSE".equalsIgnoreCase(x.getEntryType())).toList());
					return new FarmProfitRow(f.getId(), f.getName(), inc, exp, inc.subtract(exp));
				})
				.sorted(Comparator.comparing(FarmProfitRow::netProfitLoss).reversed())
				.toList();
	}

	private FinanceTransactionDto toDto(FarmerExpense e) {
		return new FinanceTransactionDto(
				e.getId(),
				e.getEntryType(),
				e.getCategory(),
				e.getAmount(),
				e.getTransactionDate(),
				e.getFarm() != null ? e.getFarm().getId() : null,
				e.getFarm() != null ? e.getFarm().getName() : null,
				e.getField() != null ? e.getField().getId() : null,
				e.getField() != null ? e.getField().getName() : null,
				e.getCropCycle() != null ? e.getCropCycle().getId() : null,
				e.getCropCycle() != null && e.getCropCycle().getCrop() != null
						? e.getCropCycle().getCrop().getNameEn() : null,
				e.getDescription(),
				e.getPaymentMode(),
				e.getQuantity(),
				e.getUnit(),
				e.getUnitPrice(),
				e.getCounterpartyName(),
				StringUtils.hasText(e.getReceiptStorageKey()),
				e.getReceiptFilename()
		);
	}

	private String csvCell(String val) {
		if (val == null) {
			return "";
		}
		String safe = val;
		if (!safe.isEmpty() && "=+-@\t\r".indexOf(safe.charAt(0)) >= 0) {
			safe = "'" + safe;
		}
		return "\"" + safe.replace("\"", "\"\"") + "\"";
	}

	@Override
	@Transactional(readOnly = true)
	public byte[] exportTransactionsPdf(
			Long farmerId,
			String rangePreset,
			LocalDate customFrom,
			LocalDate customTo,
			String entryType,
			String category,
			Long farmId,
			Long cropCycleId,
			String search) {
		FinanceDashboardDto dashboard = getFinancialDashboard(
				farmerId, rangePreset, customFrom, customTo, entryType, category, farmId, cropCycleId, search);
		List<String> lines = new java.util.ArrayList<>();
		lines.add("Window: " + dashboard.rangePreset()
				+ " (" + (dashboard.fromDate() != null ? dashboard.fromDate() : "START")
				+ " to " + (dashboard.toDate() != null ? dashboard.toDate() : "TODAY") + ")");
		lines.add("Total Income: INR " + dashboard.totalIncome()
				+ " | Total Expenses: INR " + dashboard.totalExpenses()
				+ " | Net P&L: INR " + dashboard.netProfitLoss());
		lines.add("--------------------------------------------------------------------");
		lines.add("Date       | Type    | Category           | Amount (INR) | Farm / Remarks");
		lines.add("--------------------------------------------------------------------");
		for (FinanceTransactionDto tx : dashboard.transactions()) {
			String remarks = (tx.farmName() != null ? tx.farmName() + " - " : "")
					+ (tx.description() != null ? tx.description() : "");
			lines.add(String.format("%-10s | %-7s | %-18s | %12s | %s",
					tx.transactionDate(),
					tx.entryType(),
					truncateLabel(tx.category(), 18),
					tx.amount(),
					truncateLabel(remarks, 32)));
		}
		if (dashboard.transactions().isEmpty()) {
			lines.add("No financial transactions matched the selected filter window.");
		}
		return SimplePdfReportBuilder.buildTextReport("Krushi Mitra — Farm Financial Ledger", lines);
	}

	private String truncateLabel(String value, int maxLen) {
		if (value == null) {
			return "";
		}
		return value.length() <= maxLen ? value : value.substring(0, maxLen - 1) + ".";
	}

	private String trimOrNull(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}

	private record DateWindow(String preset, LocalDate from, LocalDate to) {
	}
}
