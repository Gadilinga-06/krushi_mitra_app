package com.krushimitra.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.krushimitra.dto.AdvisorProfileDto;
import com.krushimitra.dto.AdvisorProfileUpdateRequest;
import com.krushimitra.dto.ChangePasswordRequest;
import com.krushimitra.dto.FarmerProfileDto;
import com.krushimitra.dto.FarmerProfileUpdateRequest;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.ProfileService;

import jakarta.validation.Valid;

/**
 * Self-service profile and password management pages for Farmers and Advisors.
 */
@Controller
public class ProfileController {

	private final ProfileService profileService;

	public ProfileController(ProfileService profileService) {
		this.profileService = profileService;
	}

	@GetMapping("/farmer/profile")
	@PreAuthorize("hasRole('FARMER')")
	public String farmerProfile(@AuthenticationPrincipal CustomUserPrincipal principal, Model model) {
		FarmerProfileDto profile = profileService.getFarmerProfile(principal.getUserId());
		model.addAttribute("profile", profile);

		if (!model.containsAttribute("farmerProfileRequest")) {
			FarmerProfileUpdateRequest form = new FarmerProfileUpdateRequest();
			form.setFullName(profile.fullName());
			form.setEmail(profile.email());
			form.setPreferredLanguage(profile.preferredLanguage());
			form.setVillage(profile.village());
			form.setTaluk(profile.taluk());
			form.setDistrict(profile.district());
			form.setState(profile.state());
			form.setPincode(profile.pincode());
			form.setTotalLandAcres(profile.totalLandAcres());
			form.setLandholdingCategory(profile.landholdingCategory());
			form.setOwnershipStatus(profile.ownershipStatus());
			form.setPrimaryFarmingActivity(profile.primaryFarmingActivity());
			form.setPrimaryCrops(profile.primaryCrops());
			form.setSocialCategory(profile.socialCategory());
			form.setAnnualIncomeRange(profile.annualIncomeRange());
			form.setFarmingExperienceYears(profile.farmingExperienceYears());
			form.setPrimarySoilType(profile.primarySoilType());
			form.setIrrigationAccess(profile.irrigationAccess());
			form.setHasBankAccount(profile.hasBankAccount());
			form.setHasAadhaar(profile.hasAadhaar());
			form.setHasFruitsId(profile.hasFruitsId());
			model.addAttribute("farmerProfileRequest", form);
		}
		if (!model.containsAttribute("passwordRequest")) {
			model.addAttribute("passwordRequest", new ChangePasswordRequest());
		}
		return "farmer/profile";
	}

	@PostMapping("/farmer/profile")
	@PreAuthorize("hasRole('FARMER')")
	public String updateFarmerProfile(
			@Valid @ModelAttribute("farmerProfileRequest") FarmerProfileUpdateRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/profile";
		}
		try {
			profileService.updateFarmerProfile(principal.getUserId(), request);
			redirectAttributes.addFlashAttribute("successMessage", "Farmer profile updated successfully.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/farmer/profile";
	}

	@PostMapping("/farmer/profile/password")
	@PreAuthorize("hasRole('FARMER')")
	public String changeFarmerPassword(
			@Valid @ModelAttribute("passwordRequest") ChangePasswordRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		return handlePasswordChange(request, bindingResult, principal.getUserId(), "ROLE_FARMER",
				"/farmer/profile", redirectAttributes);
	}

	@GetMapping("/advisor/profile")
	@PreAuthorize("hasRole('ADVISOR')")
	public String advisorProfile(@AuthenticationPrincipal CustomUserPrincipal principal, Model model) {
		AdvisorProfileDto profile = profileService.getAdvisorProfile(principal.getUserId());
		model.addAttribute("profile", profile);

		if (!model.containsAttribute("advisorProfileRequest")) {
			AdvisorProfileUpdateRequest form = new AdvisorProfileUpdateRequest();
			form.setFullName(profile.fullName());
			form.setMobileNumber(profile.mobileNumber());
			form.setPreferredLanguage(profile.preferredLanguage());
			form.setQualification(profile.qualification());
			form.setSpecialization(profile.specialization());
			form.setExperienceYears(profile.experienceYears());
			form.setRegistrationNumber(profile.registrationNumber());
			form.setDistrict(profile.district());
			form.setState(profile.state());
			form.setLanguagesSpoken(profile.languagesSpoken());
			form.setBio(profile.bio());
			form.setAvailableForConsultation(profile.availableForConsultation());
			form.setAvailabilityNote(profile.availabilityNote());
			model.addAttribute("advisorProfileRequest", form);
		}
		if (!model.containsAttribute("passwordRequest")) {
			model.addAttribute("passwordRequest", new ChangePasswordRequest());
		}
		return "advisor/profile";
	}

	@PostMapping("/advisor/profile")
	@PreAuthorize("hasRole('ADVISOR')")
	public String updateAdvisorProfile(
			@Valid @ModelAttribute("advisorProfileRequest") AdvisorProfileUpdateRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/advisor/profile";
		}
		try {
			profileService.updateAdvisorProfile(principal.getUserId(), request);
			redirectAttributes.addFlashAttribute("successMessage", "Advisor profile updated successfully.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/advisor/profile";
	}

	@PostMapping("/advisor/profile/password")
	@PreAuthorize("hasRole('ADVISOR')")
	public String changeAdvisorPassword(
			@Valid @ModelAttribute("passwordRequest") ChangePasswordRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		return handlePasswordChange(request, bindingResult, principal.getUserId(), "ROLE_ADVISOR",
				"/advisor/profile", redirectAttributes);
	}

	private String handlePasswordChange(
			ChangePasswordRequest request,
			BindingResult bindingResult,
			Long userId,
			String roleName,
			String redirectPath,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:" + redirectPath;
		}
		try {
			profileService.changePassword(userId, roleName, request);
			redirectAttributes.addFlashAttribute("successMessage", "Password updated successfully.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:" + redirectPath;
	}
}
