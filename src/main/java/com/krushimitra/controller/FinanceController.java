package com.krushimitra.controller;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.krushimitra.constants.ExpenseCategory;
import com.krushimitra.constants.IncomeCategory;
import com.krushimitra.dto.FarmSummaryDto;
import com.krushimitra.dto.FinanceDashboardDto;
import com.krushimitra.dto.FinanceTransactionDto;
import com.krushimitra.dto.FinanceTransactionRequest;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.CropManagementService;
import com.krushimitra.service.FarmManagementService;
import com.krushimitra.service.FinancialManagementService;
import com.krushimitra.service.FinancialManagementService.AuthorizedReceipt;
import com.krushimitra.utils.DateTimeUtils;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/farmer/finance")
@PreAuthorize("hasRole('FARMER')")
public class FinanceController {

	private final FinancialManagementService financialService;
	private final FarmManagementService farmService;
	private final CropManagementService cropService;

	public FinanceController(
			FinancialManagementService financialService,
			FarmManagementService farmService,
			CropManagementService cropService) {
		this.financialService = financialService;
		this.farmService = farmService;
		this.cropService = cropService;
	}

	@GetMapping
	public String financeDashboard(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@RequestParam(name = "range", defaultValue = "THIS_YEAR") String range,
			@RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
			@RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
			@RequestParam(name = "entryType", defaultValue = "") String entryType,
			@RequestParam(name = "category", defaultValue = "") String category,
			@RequestParam(name = "farmId", required = false) Long farmId,
			@RequestParam(name = "cropCycleId", required = false) Long cropCycleId,
			@RequestParam(name = "search", defaultValue = "") String search,
			Model model) {
		Long farmerId = principal.getUserId();
		FinanceDashboardDto finance = financialService.getFinancialDashboard(
				farmerId, range, fromDate, toDate, entryType, category, farmId, cropCycleId, search);
		List<FarmSummaryDto> farms = farmService.getFarmerFarms(farmerId, false);
		List<FieldOption> fields = farms.stream()
				.flatMap(f -> farmService.getFarmDetails(farmerId, f.id()).fields().stream()
						.filter(fld -> !fld.archived())
						.map(fld -> new FieldOption(fld.id(), f.name() + " — " + fld.name())))
				.toList();

		model.addAttribute("finance", finance);
		model.addAttribute("farms", farms);
		model.addAttribute("fields", fields);
		model.addAttribute("cropCycles", cropService.getCropCyclesForFarmer(farmerId));
		model.addAttribute("expenseCategories", ExpenseCategory.values());
		model.addAttribute("incomeCategories", IncomeCategory.values());
		model.addAttribute("range", finance.rangePreset());
		model.addAttribute("fromDate", fromDate);
		model.addAttribute("toDate", toDate);
		model.addAttribute("entryTypeFilter", entryType);
		model.addAttribute("categoryFilter", category);
		model.addAttribute("farmIdFilter", farmId);
		model.addAttribute("cropCycleIdFilter", cropCycleId);
		model.addAttribute("search", search);

		if (!model.containsAttribute("expenseRequest")) {
			FinanceTransactionRequest expReq = new FinanceTransactionRequest();
			expReq.setEntryType("EXPENSE");
			expReq.setTransactionDate(DateTimeUtils.todayIst());
			model.addAttribute("expenseRequest", expReq);
		}
		if (!model.containsAttribute("incomeRequest")) {
			FinanceTransactionRequest incReq = new FinanceTransactionRequest();
			incReq.setEntryType("INCOME");
			incReq.setTransactionDate(DateTimeUtils.todayIst());
			model.addAttribute("incomeRequest", incReq);
		}
		return "farmer/finance";
	}

	@PostMapping("/entries")
	public String createEntry(
			@Valid @ModelAttribute FinanceTransactionRequest request,
			BindingResult bindingResult,
			@RequestParam(name = "receipt", required = false) MultipartFile receipt,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/finance";
		}
		try {
			financialService.createTransaction(principal.getUserId(), request, receipt);
			redirectAttributes.addFlashAttribute("successMessage",
					("INCOME".equalsIgnoreCase(request.getEntryType()) ? "Income" : "Expense") + " entry saved.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/farmer/finance";
	}

	@GetMapping("/{transactionId}/edit")
	public String editEntryPage(
			@PathVariable("transactionId") Long transactionId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			Model model) {
		Long farmerId = principal.getUserId();
		FinanceTransactionDto tx = financialService.getTransaction(farmerId, transactionId);
		List<FarmSummaryDto> farms = farmService.getFarmerFarms(farmerId, false);
		List<FieldOption> fields = farms.stream()
				.flatMap(f -> farmService.getFarmDetails(farmerId, f.id()).fields().stream()
						.filter(fld -> !fld.archived())
						.map(fld -> new FieldOption(fld.id(), f.name() + " — " + fld.name())))
				.toList();

		FinanceTransactionRequest form = new FinanceTransactionRequest();
		form.setEntryType(tx.entryType());
		form.setCategory(tx.category());
		form.setAmount(tx.amount());
		form.setTransactionDate(tx.transactionDate());
		form.setFarmId(tx.farmId());
		form.setFieldId(tx.fieldId());
		form.setCropCycleId(tx.cropCycleId());
		form.setDescription(tx.description());
		form.setPaymentMode(tx.paymentMode());
		form.setQuantity(tx.quantity());
		form.setUnit(tx.unit());
		form.setUnitPrice(tx.unitPrice());
		form.setCounterpartyName(tx.counterpartyName());

		model.addAttribute("tx", tx);
		model.addAttribute("financeRequest", form);
		model.addAttribute("farms", farms);
		model.addAttribute("fields", fields);
		model.addAttribute("cropCycles", cropService.getCropCyclesForFarmer(farmerId));
		model.addAttribute("expenseCategories", ExpenseCategory.values());
		model.addAttribute("incomeCategories", IncomeCategory.values());
		return "farmer/finance-edit";
	}

	@PostMapping("/{transactionId}/update")
	public String updateEntry(
			@PathVariable("transactionId") Long transactionId,
			@Valid @ModelAttribute("financeRequest") FinanceTransactionRequest request,
			BindingResult bindingResult,
			@RequestParam(name = "receipt", required = false) MultipartFile receipt,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/finance/" + transactionId + "/edit";
		}
		try {
			financialService.updateTransaction(principal.getUserId(), transactionId, request, receipt);
			redirectAttributes.addFlashAttribute("successMessage", "Financial entry updated.");
			return "redirect:/farmer/finance";
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
			return "redirect:/farmer/finance/" + transactionId + "/edit";
		}
	}

	@PostMapping("/{transactionId}/delete")
	public String deleteEntry(
			@PathVariable("transactionId") Long transactionId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		financialService.deleteTransaction(principal.getUserId(), transactionId);
		redirectAttributes.addFlashAttribute("successMessage", "Financial entry deleted.");
		return "redirect:/farmer/finance";
	}

	@GetMapping("/{transactionId}/receipt")
	public ResponseEntity<byte[]> downloadReceipt(
			@PathVariable("transactionId") Long transactionId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		AuthorizedReceipt receipt = financialService.loadAuthorizedReceipt(principal.getUserId(), transactionId);
		HttpHeaders headers = new HttpHeaders();
		headers.setContentDisposition(ContentDisposition.attachment().filename(receipt.filename()).build());
		return ResponseEntity.ok()
				.headers(headers)
				.cacheControl(CacheControl.noStore().cachePrivate())
				.header("X-Content-Type-Options", "nosniff")
				.contentType(MediaType.parseMediaType(receipt.contentType()))
				.body(receipt.bytes());
	}

	@GetMapping("/export.csv")
	public ResponseEntity<byte[]> exportCsv(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@RequestParam(name = "range", defaultValue = "THIS_YEAR") String range,
			@RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
			@RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
			@RequestParam(name = "entryType", defaultValue = "") String entryType,
			@RequestParam(name = "category", defaultValue = "") String category,
			@RequestParam(name = "farmId", required = false) Long farmId,
			@RequestParam(name = "cropCycleId", required = false) Long cropCycleId,
			@RequestParam(name = "search", defaultValue = "") String search) {
		String csv = financialService.exportTransactionsCsv(
				principal.getUserId(), range, fromDate, toDate, entryType, category, farmId, cropCycleId, search);
		HttpHeaders headers = new HttpHeaders();
		headers.setContentDisposition(ContentDisposition.attachment().filename("krushi-mitra-finance-report.csv").build());
		return ResponseEntity.ok()
				.headers(headers)
				.cacheControl(CacheControl.noStore().cachePrivate())
				.header("X-Content-Type-Options", "nosniff")
				.contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
				.body(csv.getBytes(StandardCharsets.UTF_8));
	}

	@GetMapping("/export.pdf")
	public ResponseEntity<byte[]> exportPdf(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@RequestParam(name = "range", defaultValue = "THIS_YEAR") String range,
			@RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
			@RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
			@RequestParam(name = "entryType", defaultValue = "") String entryType,
			@RequestParam(name = "category", defaultValue = "") String category,
			@RequestParam(name = "farmId", required = false) Long farmId,
			@RequestParam(name = "cropCycleId", required = false) Long cropCycleId,
			@RequestParam(name = "search", defaultValue = "") String search) {
		byte[] pdf = financialService.exportTransactionsPdf(
				principal.getUserId(), range, fromDate, toDate, entryType, category, farmId, cropCycleId, search);
		HttpHeaders headers = new HttpHeaders();
		headers.setContentDisposition(ContentDisposition.attachment().filename("krushi-mitra-finance-report.pdf").build());
		return ResponseEntity.ok()
				.headers(headers)
				.cacheControl(CacheControl.noStore().cachePrivate())
				.header("X-Content-Type-Options", "nosniff")
				.contentType(MediaType.APPLICATION_PDF)
				.body(pdf);
	}

	public record FieldOption(Long id, String label) {
	}
}
