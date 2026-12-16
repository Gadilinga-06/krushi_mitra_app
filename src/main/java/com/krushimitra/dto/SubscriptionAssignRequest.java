package com.krushimitra.dto;

import com.krushimitra.constants.SubscriptionStatus;

import jakarta.validation.constraints.NotNull;

/**
 * Request DTO to assign, upgrade, or renew a tenant's SaaS subscription.
 */
public class SubscriptionAssignRequest {

	@NotNull(message = "Tenant is required")
	private Long tenantId;

	@NotNull(message = "Subscription plan is required")
	private Long planId;

	private String billingCycle = "MONTHLY";

	private SubscriptionStatus status = SubscriptionStatus.ACTIVE;

	private boolean autoRenew = false;

	public Long getTenantId() {
		return tenantId;
	}

	public void setTenantId(Long tenantId) {
		this.tenantId = tenantId;
	}

	public Long getPlanId() {
		return planId;
	}

	public void setPlanId(Long planId) {
		this.planId = planId;
	}

	public String getBillingCycle() {
		return billingCycle;
	}

	public void setBillingCycle(String billingCycle) {
		this.billingCycle = billingCycle;
	}

	public SubscriptionStatus getStatus() {
		return status;
	}

	public void setStatus(SubscriptionStatus status) {
		this.status = status;
	}

	public boolean isAutoRenew() {
		return autoRenew;
	}

	public void setAutoRenew(boolean autoRenew) {
		this.autoRenew = autoRenew;
	}
}
