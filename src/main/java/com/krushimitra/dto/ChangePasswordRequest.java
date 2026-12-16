package com.krushimitra.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Authenticated password change request requiring current password verification.
 */
public class ChangePasswordRequest {

	@NotBlank(message = "Current password is required")
	@Size(max = 72)
	private String currentPassword;

	@NotBlank(message = "New password is required")
	@Size(min = 8, max = 72, message = "New password must be between 8 and 72 characters")
	@Pattern(
			regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#^()_+=-]).{8,72}$",
			message = "Password must include uppercase, lowercase, number, and special character"
	)
	private String newPassword;

	@NotBlank(message = "Please confirm your new password")
	@Size(max = 72)
	private String confirmNewPassword;

	public String getCurrentPassword() { return currentPassword; }
	public void setCurrentPassword(String currentPassword) { this.currentPassword = currentPassword; }
	public String getNewPassword() { return newPassword; }
	public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
	public String getConfirmNewPassword() { return confirmNewPassword; }
	public void setConfirmNewPassword(String confirmNewPassword) { this.confirmNewPassword = confirmNewPassword; }
}
