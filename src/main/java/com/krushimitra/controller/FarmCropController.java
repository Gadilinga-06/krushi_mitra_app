package com.krushimitra.controller;

import org.springframework.beans.factory.annotation.Autowired;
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

import com.krushimitra.dto.CropActivityRequest;
import com.krushimitra.dto.CropCycleCreateRequest;
import com.krushimitra.dto.CropCycleUpdateRequest;
import com.krushimitra.dto.FarmCreateRequest;
import com.krushimitra.dto.FarmDetailDto;
import com.krushimitra.dto.FieldRequest;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.repository.FarmFieldRepository;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.CropManagementService;
import com.krushimitra.service.CropRecommendationService;
import com.krushimitra.service.FarmManagementService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/farmer")
@PreAuthorize("hasRole('FARMER')")
public class FarmCropController {

	private final FarmManagementService farmManagementService;
	private final CropManagementService cropManagementService;
	private final FarmFieldRepository farmFieldRepository;
	private final CropRecommendationService cropRecommendationService;

	public FarmCropController(
			FarmManagementService farmManagementService,
			CropManagementService cropManagementService,
			FarmFieldRepository farmFieldRepository) {
		this(farmManagementService, cropManagementService, farmFieldRepository, null);
	}

	@Autowired
	public FarmCropController(
			FarmManagementService farmManagementService,
			CropManagementService cropManagementService,
			FarmFieldRepository farmFieldRepository,
			CropRecommendationService cropRecommendationService) {
		this.farmManagementService = farmManagementService;
		this.cropManagementService = cropManagementService;
		this.farmFieldRepository = farmFieldRepository;
		this.cropRecommendationService = cropRecommendationService;
	}

	@GetMapping("/farms")
	public String listFarms(
			@RequestParam(defaultValue = "false") boolean showArchived,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			Model model) {
		model.addAttribute("farms", farmManagementService.getFarmerFarms(principal.getUserId(), showArchived));
		model.addAttribute("showArchived", showArchived);
		if (!model.containsAttribute("farmCreateRequest")) {
			model.addAttribute("farmCreateRequest", new FarmCreateRequest());
		}
		return "farmer/farms";
	}

	@GetMapping("/farms/{farmId}")
	public String farmDetails(
			@PathVariable Long farmId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			Model model) {
		FarmDetailDto detail = farmManagementService.getFarmDetails(principal.getUserId(), farmId);
		model.addAttribute("detail", detail);

		FarmCreateRequest editForm = new FarmCreateRequest();
		editForm.setName(detail.farm().name());
		editForm.setAddressLine(detail.farm().addressLine());
		editForm.setVillage(detail.farm().village());
		editForm.setTaluk(detail.farm().taluk());
		editForm.setDistrict(detail.farm().district());
		editForm.setState(detail.farm().state());
		editForm.setPincode(detail.farm().pincode());
		editForm.setLatitude(detail.farm().latitude());
		editForm.setLongitude(detail.farm().longitude());
		editForm.setTotalAreaAcres(detail.farm().totalAreaAcres());
		editForm.setAreaUnit(detail.farm().areaUnit());
		editForm.setSoilType(detail.farm().soilType() != null ? detail.farm().soilType() : "Red Loam");
		editForm.setOwnershipType(detail.farm().ownershipType());
		editForm.setWaterSource(detail.farm().waterSource());
		model.addAttribute("farmEditRequest", editForm);

		if (!model.containsAttribute("fieldRequest")) {
			model.addAttribute("fieldRequest", new FieldRequest());
		}
		return "farmer/farm-detail";
	}

	@PostMapping("/farms/{farmId}/update")
	public String updateFarm(
			@PathVariable Long farmId,
			@Valid @ModelAttribute("farmEditRequest") FarmCreateRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/farms/" + farmId;
		}
		farmManagementService.updateFarm(principal.getUserId(), farmId, request);
		redirectAttributes.addFlashAttribute("successMessage", "Farm details updated.");
		return "redirect:/farmer/farms/" + farmId;
	}

	@PostMapping("/farms/{farmId}/archive")
	public String archiveFarm(
			@PathVariable Long farmId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		farmManagementService.archiveFarm(principal.getUserId(), farmId);
		redirectAttributes.addFlashAttribute("successMessage", "Farm archived safely.");
		return "redirect:/farmer/farms";
	}

	@PostMapping("/farms/{farmId}/fields")
	public String createField(
			@PathVariable Long farmId,
			@Valid @ModelAttribute("fieldRequest") FieldRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/farms/" + farmId;
		}
		try {
			farmManagementService.createField(principal.getUserId(), farmId, request);
			redirectAttributes.addFlashAttribute("successMessage", "Field added to farm.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/farmer/farms/" + farmId;
	}

	@PostMapping("/fields/{fieldId}/update")
	public String updateField(
			@PathVariable Long fieldId,
			@RequestParam Long farmId,
			@Valid @ModelAttribute FieldRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/farms/" + farmId;
		}
		farmManagementService.updateField(principal.getUserId(), fieldId, request);
		redirectAttributes.addFlashAttribute("successMessage", "Field updated.");
		return "redirect:/farmer/farms/" + farmId;
	}

	@PostMapping("/fields/{fieldId}/archive")
	public String archiveField(
			@PathVariable Long fieldId,
			@RequestParam Long farmId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		farmManagementService.archiveField(principal.getUserId(), fieldId);
		redirectAttributes.addFlashAttribute("successMessage", "Field archived.");
		return "redirect:/farmer/farms/" + farmId;
	}

	@GetMapping("/crops")
	public String cropsAndCycles(
			@RequestParam(required = false) String season,
			@RequestParam(required = false) String soilType,
			@RequestParam(required = false) Boolean irrigationAvailable,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			Model model) {
		model.addAttribute("catalogue", cropManagementService.getActiveCropCatalogue());
		model.addAttribute("cycles", cropManagementService.getCropCyclesForFarmer(principal.getUserId()));
		model.addAttribute("fields", farmFieldRepository.findAllByTenantIdAndFarmFarmerIdAndArchivedFalseOrderByNameAsc(
				principal.getTenantId(), principal.getUserId()));
		if (cropRecommendationService != null) {
			model.addAttribute("recommendationResult", cropRecommendationService.getRecommendations(
					principal.getUserId(), season, soilType, irrigationAvailable));
		}
		if (!model.containsAttribute("cropCycleCreateRequest")) {
			model.addAttribute("cropCycleCreateRequest", new CropCycleCreateRequest());
		}
		return "farmer/crops";
	}

	@GetMapping("/cycles/{cycleId}")
	public String cropCycleDetail(
			@PathVariable Long cycleId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			Model model) {
		var cycle = cropManagementService.getCropCycleDetails(principal.getUserId(), cycleId);
		model.addAttribute("cycle", cycle);

		CropCycleUpdateRequest updateReq = new CropCycleUpdateRequest();
		updateReq.setExpectedHarvestDate(cycle.expectedHarvestDate());
		updateReq.setActualHarvestDate(cycle.actualHarvestDate());
		updateReq.setActualYieldQuintals(cycle.actualYieldQuintals());
		updateReq.setYieldUnit(cycle.yieldUnit());
		updateReq.setStatus(cycle.status());
		updateReq.setNotes(cycle.notes());
		model.addAttribute("cycleUpdateRequest", updateReq);

		if (!model.containsAttribute("activityRequest")) {
			model.addAttribute("activityRequest", new CropActivityRequest());
		}
		return "farmer/crop-cycle-detail";
	}

	@PostMapping("/cycles/{cycleId}/update")
	public String updateCropCycle(
			@PathVariable Long cycleId,
			@Valid @ModelAttribute("cycleUpdateRequest") CropCycleUpdateRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/cycles/" + cycleId;
		}
		try {
			cropManagementService.updateCropCycle(principal.getUserId(), cycleId, request);
			redirectAttributes.addFlashAttribute("successMessage", "Crop cycle updated.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/farmer/cycles/" + cycleId;
	}

	@PostMapping("/cycles/{cycleId}/activities")
	public String addCropActivity(
			@PathVariable Long cycleId,
			@Valid @ModelAttribute("activityRequest") CropActivityRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/cycles/" + cycleId;
		}
		try {
			cropManagementService.addCropActivity(principal.getUserId(), cycleId, request);
			redirectAttributes.addFlashAttribute("successMessage", "Activity added to crop timeline.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/farmer/cycles/" + cycleId;
	}

	@PostMapping("/activities/{activityId}/complete")
	public String completeActivity(
			@PathVariable Long activityId,
			@RequestParam Long cycleId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		cropManagementService.markActivityCompleted(principal.getUserId(), activityId);
		redirectAttributes.addFlashAttribute("successMessage", "Activity marked as completed!");
		return "redirect:/farmer/cycles/" + cycleId;
	}

	@PostMapping("/activities/{activityId}/delete")
	public String deleteActivity(
			@PathVariable Long activityId,
			@RequestParam Long cycleId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		cropManagementService.deleteActivity(principal.getUserId(), activityId);
		redirectAttributes.addFlashAttribute("successMessage", "Activity removed.");
		return "redirect:/farmer/cycles/" + cycleId;
	}

	@GetMapping("/reports")
	public String reports(@AuthenticationPrincipal CustomUserPrincipal principal, Model model) {
		model.addAttribute("report", cropManagementService.getFarmAndCropReports(principal.getUserId()));
		return "farmer/reports";
	}
}
