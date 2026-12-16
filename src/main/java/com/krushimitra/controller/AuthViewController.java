package com.krushimitra.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.krushimitra.dto.AdvisorRegisterRequest;
import com.krushimitra.dto.FarmerRegisterRequest;
import com.krushimitra.dto.ForgotPasswordRequest;
import com.krushimitra.dto.ResetPasswordRequest;
import com.krushimitra.dto.TenantOnboardingRequest;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.security.LoginPortalPolicy;
import com.krushimitra.security.RoleBasedAuthSuccessHandler;
import com.krushimitra.service.AuthService;
import com.krushimitra.service.TenantSubscriptionService;

import jakarta.validation.Valid;

/**
 * Thymeleaf controller for role-based login, registration, email verification, and password recovery.
 */
@Controller
@RequestMapping("/auth")
public class AuthViewController {

	private final AuthService authService;
	private final TenantSubscriptionService tenantSubscriptionService;

	public AuthViewController(AuthService authService) {
		this(authService, null);
	}

	@Autowired
	public AuthViewController(
			AuthService authService,
			TenantSubscriptionService tenantSubscriptionService) {
		this.authService = authService;
		this.tenantSubscriptionService = tenantSubscriptionService;
	}

	@GetMapping("/login")
	public String loginPage(
			@RequestParam(required = false) String role,
			Authentication authentication,
			Model model) {
		if (authentication != null && authentication.isAuthenticated()
				&& authentication.getPrincipal() instanceof CustomUserPrincipal) {
			return "redirect:" + RoleBasedAuthSuccessHandler.resolveDashboardUrl(authentication);
		}
		String selectedRole = LoginPortalPolicy.normalizeUiRole(role);
		model.addAttribute("selectedRole", selectedRole);
		return "auth/login";
	}

	@GetMapping("/register/farmer")
	public String farmerRegisterPage(Model model) {
		if (!model.containsAttribute("farmerRegisterRequest")) {
			model.addAttribute("farmerRegisterRequest", new FarmerRegisterRequest());
		}
		return "auth/register-farmer";
	}

	@PostMapping("/register/farmer")
	public String registerFarmer(
			@Valid @ModelAttribute("farmerRegisterRequest") FarmerRegisterRequest request,
			BindingResult bindingResult,
			Model model,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			return "auth/register-farmer";
		}
		try {
			authService.registerFarmer(request);
			redirectAttributes.addFlashAttribute("successMessage",
					"Farmer account created! Sign in below using your registered mobile number and password.");
			return "redirect:/auth/login?role=farmer";
		} catch (BusinessValidationException ex) {
			model.addAttribute("errorMessage", ex.getMessage());
			return "auth/register-farmer";
		}
	}

	@GetMapping("/register/advisor")
	public String advisorRegisterPage(Model model) {
		if (!model.containsAttribute("advisorRegisterRequest")) {
			model.addAttribute("advisorRegisterRequest", new AdvisorRegisterRequest());
		}
		return "auth/register-advisor";
	}

	@PostMapping("/register/advisor")
	public String registerAdvisor(
			@Valid @ModelAttribute("advisorRegisterRequest") AdvisorRegisterRequest request,
			BindingResult bindingResult,
			Model model,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			return "auth/register-advisor";
		}
		try {
			authService.registerAdvisor(request);
			redirectAttributes.addFlashAttribute("successMessage",
					"Registration submitted! Please verify your email via the link sent to your inbox "
							+ "(or printed in the dev console under [DEV-ONLY EMAIL] if SMTP is unconfigured), "
							+ "then wait for administrator approval before signing in.");
			return "redirect:/auth/login?role=advisor";
		} catch (BusinessValidationException ex) {
			model.addAttribute("errorMessage", ex.getMessage());
			return "auth/register-advisor";
		}
	}

	@GetMapping("/verify-email")
	public String verifyEmail(@RequestParam("token") String token, Model model) {
		try {
			authService.verifyEmailToken(token);
			model.addAttribute("verified", true);
			model.addAttribute("message",
					"Your email is verified! An administrator will approve your advisor profile shortly.");
		} catch (BusinessValidationException ex) {
			model.addAttribute("verified", false);
			model.addAttribute("message", ex.getMessage());
		}
		return "auth/verify-email-result";
	}

	@GetMapping("/forgot-password")
	public String forgotPasswordPage(Model model) {
		if (!model.containsAttribute("forgotPasswordRequest")) {
			model.addAttribute("forgotPasswordRequest", new ForgotPasswordRequest());
		}
		return "auth/forgot-password";
	}

	@PostMapping("/forgot-password")
	public String forgotPasswordSubmit(
			@Valid @ModelAttribute("forgotPasswordRequest") ForgotPasswordRequest request,
			BindingResult bindingResult,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			return "auth/forgot-password";
		}
		authService.requestPasswordReset(request);
		redirectAttributes.addFlashAttribute("successMessage",
				"If an account exists for that email, a password reset link has been sent.");
		return "redirect:/auth/forgot-password";
	}

	@GetMapping("/reset-password")
	public String resetPasswordPage(@RequestParam("token") String token, Model model) {
		ResetPasswordRequest req = new ResetPasswordRequest();
		req.setToken(token);
		model.addAttribute("resetPasswordRequest", req);
		return "auth/reset-password";
	}

	@PostMapping("/reset-password")
	public String resetPasswordSubmit(
			@Valid @ModelAttribute("resetPasswordRequest") ResetPasswordRequest request,
			BindingResult bindingResult,
			Model model,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			return "auth/reset-password";
		}
		try {
			authService.resetPassword(request);
			redirectAttributes.addFlashAttribute("successMessage",
					"Password updated successfully. You may now sign in with your new password.");
			return "redirect:/auth/login";
		} catch (BusinessValidationException ex) {
			model.addAttribute("errorMessage", ex.getMessage());
			return "auth/reset-password";
		}
	}

	@GetMapping("/register/tenant")
	public String tenantRegisterPage(Model model) {
		if (!model.containsAttribute("tenantOnboardingRequest")) {
			model.addAttribute("tenantOnboardingRequest", new TenantOnboardingRequest());
		}
		if (tenantSubscriptionService != null) {
			model.addAttribute("plans", tenantSubscriptionService.getPlans(true));
		}
		return "auth/register-tenant";
	}

	@PostMapping("/register/tenant")
	public String registerTenant(
			@Valid @ModelAttribute("tenantOnboardingRequest") TenantOnboardingRequest request,
			BindingResult bindingResult,
			Model model,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			if (tenantSubscriptionService != null) {
				model.addAttribute("plans", tenantSubscriptionService.getPlans(true));
			}
			return "auth/register-tenant";
		}
		try {
			var onboarded = tenantSubscriptionService.onboardTenantOrganization(request);
			redirectAttributes.addFlashAttribute("successMessage",
					"Organization '" + onboarded.tenantName() + "' registered (Tenant Code: "
							+ onboarded.tenantCode() + "). Sign in as your organization administrator below.");
			redirectAttributes.addFlashAttribute("prefillTenantCode", onboarded.tenantCode());
			return "redirect:/auth/login?role=admin";
		} catch (BusinessValidationException ex) {
			model.addAttribute("errorMessage", ex.getMessage());
			if (tenantSubscriptionService != null) {
				model.addAttribute("plans", tenantSubscriptionService.getPlans(true));
			}
			return "auth/register-tenant";
		}
	}
}