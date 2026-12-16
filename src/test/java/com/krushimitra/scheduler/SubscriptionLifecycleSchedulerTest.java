package com.krushimitra.scheduler;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.krushimitra.service.TenantSubscriptionService;

@ExtendWith(MockitoExtension.class)
class SubscriptionLifecycleSchedulerTest {

	@Mock
	private TenantSubscriptionService tenantSubscriptionService;

	@Test
	void dailySchedulerDelegatesToLifecycleProcessor() {
		when(tenantSubscriptionService.processSubscriptionLifecycle()).thenReturn(2);
		SubscriptionLifecycleScheduler scheduler = new SubscriptionLifecycleScheduler(tenantSubscriptionService);
		scheduler.runDailySubscriptionLifecycleCheck();
		verify(tenantSubscriptionService).processSubscriptionLifecycle();
	}
}
