package com.krushimitra.controller;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.krushimitra.dto.ApiResponse;
import com.krushimitra.dto.EquipmentItemRequest;
import com.krushimitra.dto.FarmOperationsSummaryDto;
import com.krushimitra.dto.FarmOperationsSummaryDto.EquipmentItemDto;
import com.krushimitra.dto.FarmOperationsSummaryDto.InventoryItemDto;
import com.krushimitra.dto.FarmOperationsSummaryDto.LabourRecordDto;
import com.krushimitra.dto.InventoryItemRequest;
import com.krushimitra.dto.LabourRecordRequest;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.FarmOperationsService;

import jakarta.validation.Valid;

/**
 * REST API endpoints for Farmer Labour, Input Inventory, and Equipment Operations.
 */
@RestController
@RequestMapping("/api/farmer/operations")
@PreAuthorize("hasRole('FARMER')")
public class FarmOperationsApiController {

	private final FarmOperationsService farmOperationsService;

	public FarmOperationsApiController(FarmOperationsService farmOperationsService) {
		this.farmOperationsService = farmOperationsService;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<FarmOperationsSummaryDto>> summary(
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(farmOperationsService.getOperationsSummary(principal.getUserId())));
	}

	@PostMapping("/labour")
	public ResponseEntity<ApiResponse<LabourRecordDto>> addLabour(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@Valid @RequestBody LabourRecordRequest request) {
		LabourRecordDto created = farmOperationsService.addLabourRecord(principal.getUserId(), request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Labour record created.", created));
	}

	@PatchMapping("/labour/{id}/pay")
	public ResponseEntity<ApiResponse<LabourRecordDto>> markLabourPaid(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@PathVariable Long id) {
		return ResponseEntity.ok(ApiResponse.ok("Labour marked as paid.",
				farmOperationsService.markLabourPaid(principal.getUserId(), id)));
	}

	@DeleteMapping("/labour/{id}")
	public ResponseEntity<ApiResponse<Void>> deleteLabour(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@PathVariable Long id) {
		farmOperationsService.deleteLabourRecord(principal.getUserId(), id);
		return ResponseEntity.ok(ApiResponse.ok("Labour record deleted.", null));
	}

	@PostMapping("/inventory")
	public ResponseEntity<ApiResponse<InventoryItemDto>> addInventory(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@Valid @RequestBody InventoryItemRequest request) {
		InventoryItemDto created = farmOperationsService.addInventoryItem(principal.getUserId(), request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Inventory item created.", created));
	}

	@PatchMapping("/inventory/{id}/adjust")
	public ResponseEntity<ApiResponse<InventoryItemDto>> adjustInventory(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@PathVariable Long id,
			@RequestParam BigDecimal delta) {
		return ResponseEntity.ok(ApiResponse.ok("Inventory quantity adjusted.",
				farmOperationsService.adjustInventoryQuantity(principal.getUserId(), id, delta)));
	}

	@DeleteMapping("/inventory/{id}")
	public ResponseEntity<ApiResponse<Void>> deleteInventory(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@PathVariable Long id) {
		farmOperationsService.deleteInventoryItem(principal.getUserId(), id);
		return ResponseEntity.ok(ApiResponse.ok("Inventory item deleted.", null));
	}

	@PostMapping("/equipment")
	public ResponseEntity<ApiResponse<EquipmentItemDto>> addEquipment(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@Valid @RequestBody EquipmentItemRequest request) {
		EquipmentItemDto created = farmOperationsService.addEquipmentItem(principal.getUserId(), request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Equipment created.", created));
	}

	@PatchMapping("/equipment/{id}/maintain")
	public ResponseEntity<ApiResponse<EquipmentItemDto>> recordMaintenance(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@PathVariable Long id,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate nextMaintenanceDate,
			@RequestParam(required = false) String conditionStatus,
			@RequestParam(required = false) String maintenanceNotes) {
		return ResponseEntity.ok(ApiResponse.ok("Equipment maintenance recorded.",
				farmOperationsService.recordEquipmentMaintenance(
						principal.getUserId(), id, nextMaintenanceDate, conditionStatus, maintenanceNotes)));
	}

	@DeleteMapping("/equipment/{id}")
	public ResponseEntity<ApiResponse<Void>> deleteEquipment(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@PathVariable Long id) {
		farmOperationsService.deleteEquipmentItem(principal.getUserId(), id);
		return ResponseEntity.ok(ApiResponse.ok("Equipment deleted.", null));
	}
}
