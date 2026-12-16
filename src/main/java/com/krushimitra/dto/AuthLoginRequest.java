package com.krushimitra.dto;

import jakarta.validation.constraints.NotBlank;

public class AuthLoginRequest {

	@NotBlank(message = "Email or mobile number is required")
	private String email;

	@NotBlank(message = "Password is required")
	private String password;

	private String tenantCode;

	private String loginRole;

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getTenantCode() {
		return tenantCode;
	}

	public void setTenantCode(String tenantCode) {
		this.tenantCode = tenantCode;
	}

	public String getLoginRole() {
		return loginRole;
	}

	public void setLoginRole(String loginRole) {
		this.loginRole = loginRole;
	}
}
