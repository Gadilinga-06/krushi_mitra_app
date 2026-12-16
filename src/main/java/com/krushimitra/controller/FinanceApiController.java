package com.krushimitra.controller;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.krushimitra.dto.ApiResponse;
import com.krushimitra.dto.FinanceDashboardDto;
import com.krushimitra.dto.FinanceTransactionDto;
import com.krushimitra.dto.FinanceTransactionRequest;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.FinancialManagementService;
import com.krushimitra.service.FinancialManagementService.AuthorizedReceipt;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/farmer/finance")
@PreAuthorize("hasRole('FARMER')")
public class FinanceApiController {

	private final FinancialManagementService financialService;

	public FinanceApiController(FinancialManagementService financialService) {
		this.financialService = financialService;
	}

	@GetMapping("/dashboard")
	public ResponseEntity<ApiResponse<FinanceDashboardDto>> dashboard(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@RequestParam(name = "range", defaultValue = "THIS_YEAR") String range,
			@RequestParam(name = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
			@RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
			@RequestParam(name = "entryType", defaultValue = "") String entryType,
			@RequestParam(name = "category", defaultValue = "") String category,
			@RequestParam(name = "farmId", required = false) Long farmId,
			@RequestParam(name = "cropCycleId", required = false) Long cropCycleId,
			@RequestParam(name = "search", defaultValue = "") String search) {
		return ResponseEntity.ok(ApiResponse.ok(financialService.getFinancialDashboard(
				principal.getUserId(), range, fromDate, toDate, entryType, category, farmId, cropCycleId, search)));
	}

	@GetMapping("/{transactionId}")
	public ResponseEntity<ApiResponse<FinanceTransactionDto>> getOne(
			@PathVariable("transactionId") Long transactionId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				financialService.getTransaction(principal.getUserId(), transactionId)));
	}

	@PostMapping
	public ResponseEntity<ApiResponse<FinanceTransactionDto>> createJson(
			@Valid @RequestBody FinanceTransactionRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Financial entry saved.",
				financialService.createTransaction(principal.getUserId(), request, null)));
	}

	@PostMapping(value = "/with-receipt", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ApiResponse<FinanceTransactionDto>> createWithReceipt(
			@Valid @ModelAttribute FinanceTransactionRequest request,
			@RequestParam(name = "receipt", required = false) MultipartFile receipt,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Financial entry saved.",
				financialService.createTransaction(principal.getUserId(), request, receipt)));
	}

	@PutMapping("/{transactionId}")
	public ResponseEntity<ApiResponse<FinanceTransactionDto>> update(
			@PathVariable("transactionId") Long transactionId,
			@Valid @RequestBody FinanceTransactionRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Financial entry updated.",
				financialService.updateTransaction(principal.getUserId(), transactionId, request, null)));
	}

	@DeleteMapping("/{transactionId}")
	public ResponseEntity<ApiResponse<Void>> delete(
			@PathVariable("transactionId") Long transactionId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		financialService.deleteTransaction(principal.getUserId(), transactionId);
		return ResponseEntity.ok(ApiResponse.ok("Financial entry deleted.", null));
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
			@RequestParam(name = "range", defaultValue = "THIS_YEAR") String range) {
		String csv = financialService.exportTransactionsCsv(
				principal.getUserId(), range, null, null, null, null, null, null, null);
		return ResponseEntity.ok()
				.cacheControl(CacheControl.noStore().cachePrivate())
				.header("X-Content-Type-Options", "nosniff")
				.contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
				.body(csv.getBytes(StandardCharsets.UTF_8));
	}

	@GetMapping("/export.pdf")
	public ResponseEntity<byte[]> exportPdf(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@RequestParam(name = "range", defaultValue = "THIS_YEAR") String range) {
		byte[] pdf = financialService.exportTransactionsPdf(
				principal.getUserId(), range, null, null, null, null, null, null, null);
		HttpHeaders headers = new HttpHeaders();
		headers.setContentDisposition(ContentDisposition.attachment().filename("krushi-mitra-finance-report.pdf").build());
		return ResponseEntity.ok()
				.headers(headers)
				.cacheControl(CacheControl.noStore().cachePrivate())
				.header("X-Content-Type-Options", "nosniff")
				.contentType(MediaType.APPLICATION_PDF)
				.body(pdf);
	}
}
