package com.krushimitra.controller;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.krushimitra.dto.EquipmentItemRequest;
import com.krushimitra.dto.InventoryItemRequest;
import com.krushimitra.dto.LabourRecordRequest;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.FarmManagementService;
import com.krushimitra.service.FarmOperationsService;

import jakarta.validation.Valid;

/**
 * Thymeleaf controller for Farm Operations: Labour Wages, Input Inventory & Machinery Equipment.
 */
@Controller
@RequestMapping("/farmer/operations")
@PreAuthorize("hasRole('FARMER')")
public class FarmOperationsController {

	private final FarmOperationsService farmOperationsService;
	private final FarmManagementService farmManagementService;

	public FarmOperationsController(
			FarmOperationsService farmOperationsService,
			FarmManagementService farmManagementService) {
		this.farmOperationsService = farmOperationsService;
		this.farmManagementService = farmManagementService;
	}

	@GetMapping
	public String operationsPage(@AuthenticationPrincipal CustomUserPrincipal principal, Model model) {
		model.addAttribute("ops", farmOperationsService.getOperationsSummary(principal.getUserId()));
		model.addAttribute("farms", farmManagementService.getFarmerFarms(principal.getUserId(), false));
		if (!model.containsAttribute("labourRequest")) {
			model.addAttribute("labourRequest", new LabourRecordRequest());
		}
		if (!model.containsAttribute("inventoryRequest")) {
			model.addAttribute("inventoryRequest", new InventoryItemRequest());
		}
		if (!model.containsAttribute("equipmentRequest")) {
			model.addAttribute("equipmentRequest", new EquipmentItemRequest());
		}
		return "farmer/operations";
	}

	@PostMapping("/labour")
	public String addLabour(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@Valid @ModelAttribute("labourRequest") LabourRecordRequest request,
			BindingResult bindingResult,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage",
					bindingResult.getAllErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/operations";
		}
		try {
			farmOperationsService.addLabourRecord(principal.getUserId(), request);
			redirectAttributes.addFlashAttribute("successMessage", "Labour record saved.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/farmer/operations";
	}

	@PostMapping("/labour/{id}/pay")
	public String markLabourPaid(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@PathVariable Long id,
			RedirectAttributes redirectAttributes) {
		farmOperationsService.markLabourPaid(principal.getUserId(), id);
		redirectAttributes.addFlashAttribute("successMessage", "Labour payment marked as PAID.");
		return "redirect:/farmer/operations";
	}

	@PostMapping("/labour/{id}/delete")
	public String deleteLabour(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@PathVariable Long id,
			RedirectAttributes redirectAttributes) {
		farmOperationsService.deleteLabourRecord(principal.getUserId(), id);
		redirectAttributes.addFlashAttribute("successMessage", "Labour record removed.");
		return "redirect:/farmer/operations";
	}

	@PostMapping("/inventory")
	public String addInventory(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@Valid @ModelAttribute("inventoryRequest") InventoryItemRequest request,
			BindingResult bindingResult,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage",
					bindingResult.getAllErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/operations";
		}
		try {
			farmOperationsService.addInventoryItem(principal.getUserId(), request);
			redirectAttributes.addFlashAttribute("successMessage", "Inventory item added.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/farmer/operations";
	}

	@PostMapping("/inventory/{id}/adjust")
	public String adjustInventory(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@PathVariable Long id,
			@RequestParam BigDecimal delta,
			RedirectAttributes redirectAttributes) {
		try {
			farmOperationsService.adjustInventoryQuantity(principal.getUserId(), id, delta);
			redirectAttributes.addFlashAttribute("successMessage", "Stock quantity updated.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/farmer/operations";
	}

	@PostMapping("/inventory/{id}/delete")
	public String deleteInventory(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@PathVariable Long id,
			RedirectAttributes redirectAttributes) {
		farmOperationsService.deleteInventoryItem(principal.getUserId(), id);
		redirectAttributes.addFlashAttribute("successMessage", "Inventory item removed.");
		return "redirect:/farmer/operations";
	}

	@PostMapping("/equipment")
	public String addEquipment(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@Valid @ModelAttribute("equipmentRequest") EquipmentItemRequest request,
			BindingResult bindingResult,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage",
					bindingResult.getAllErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/operations";
		}
		try {
			farmOperationsService.addEquipmentItem(principal.getUserId(), request);
			redirectAttributes.addFlashAttribute("successMessage", "Equipment added.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/farmer/operations";
	}

	@PostMapping("/equipment/{id}/maintain")
	public String recordMaintenance(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@PathVariable Long id,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate nextMaintenanceDate,
			@RequestParam(required = false) String conditionStatus,
			@RequestParam(required = false) String maintenanceNotes,
			RedirectAttributes redirectAttributes) {
		farmOperationsService.recordEquipmentMaintenance(
				principal.getUserId(), id, nextMaintenanceDate, conditionStatus, maintenanceNotes);
		redirectAttributes.addFlashAttribute("successMessage", "Maintenance log recorded.");
		return "redirect:/farmer/operations";
	}

	@PostMapping("/equipment/{id}/delete")
	public String deleteEquipment(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@PathVariable Long id,
			RedirectAttributes redirectAttributes) {
		farmOperationsService.deleteEquipmentItem(principal.getUserId(), id);
		redirectAttributes.addFlashAttribute("successMessage", "Equipment record deleted.");
		return "redirect:/farmer/operations";
	}
}
