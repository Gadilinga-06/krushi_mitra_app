package com.krushimitra.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.krushimitra.service.TenantSubscriptionService;

/**
 * Daily scheduler that evaluates SaaS subscription expirations, auto-renewals, and expiry reminders.
 */
@Component
public class SubscriptionLifecycleScheduler {

	private final TenantSubscriptionService tenantSubscriptionService;

	public SubscriptionLifecycleScheduler(TenantSubscriptionService tenantSubscriptionService) {
		this.tenantSubscriptionService = tenantSubscriptionService;
	}

	@Scheduled(cron = "0 15 1 * * *", zone = "Asia/Kolkata")
	public void runDailySubscriptionLifecycleCheck() {
		tenantSubscriptionService.processSubscriptionLifecycle();
	}
}
