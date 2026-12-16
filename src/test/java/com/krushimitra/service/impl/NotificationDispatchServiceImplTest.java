package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.krushimitra.constants.NotificationCategory;
import com.krushimitra.constants.NotificationPriority;
import com.krushimitra.entity.Notification;
import com.krushimitra.entity.NotificationDeliveryAttempt;
import com.krushimitra.entity.NotificationPreference;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.integration.EmailGateway;
import com.krushimitra.integration.SmsGateway;
import com.krushimitra.repository.NotificationDeliveryAttemptRepository;
import com.krushimitra.repository.NotificationPreferenceRepository;
import com.krushimitra.repository.NotificationRepository;

@ExtendWith(MockitoExtension.class)
class NotificationDispatchServiceImplTest {

	@Mock private NotificationRepository notificationRepository;
	@Mock private NotificationPreferenceRepository preferenceRepository;
	@Mock private NotificationDeliveryAttemptRepository attemptRepository;
	@Mock private EmailGateway emailGateway;
	@Mock private SmsGateway smsGateway;

	private NotificationDispatchServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new NotificationDispatchServiceImpl(
				notificationRepository, preferenceRepository, attemptRepository, emailGateway, smsGateway
		);
	}

	@Test
	void respectsUserCategoryPreferencesAndAlwaysAllowsSecurityAlerts() {
		User farmer = createUser(10L, 1L, "ramesh@example.in");
		NotificationPreference pref = new NotificationPreference();
		pref.setTenantId(1L);
		pref.setUser(farmer);
		pref.setWeatherAlertsEnabled(false);

		when(preferenceRepository.findByTenantIdAndUserId(1L, 10L)).thenReturn(Optional.of(pref));

		var muted = service.dispatch(
				farmer, NotificationCategory.WEATHER_ALERT, NotificationPriority.NORMAL,
				"Weather", "Light rain", "/farmer/weather", 12);
		assertNull(muted);
		verify(notificationRepository, never()).save(any());

		when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
			Notification n = inv.getArgument(0);
			n.setId(5L);
			return n;
		});
		var security = service.dispatch(
				farmer, NotificationCategory.ACCOUNT_SECURITY, NotificationPriority.URGENT,
				"Password Changed", "Your password was reset", "/auth/login", 0);
		assertNotNull(security);
		verify(notificationRepository, times(1)).save(any());
	}

	@Test
	void evaluatesOvernightQuietHoursAndPreventsDuplicates() {
		NotificationPreference pref = new NotificationPreference();
		pref.setQuietHoursEnabled(true);
		pref.setQuietStartHour(22);
		pref.setQuietEndHour(6);

		assertTrue(service.isWithinQuietHours(pref, 23));
		assertTrue(service.isWithinQuietHours(pref, 4));
		assertFalse(service.isWithinQuietHours(pref, 14));

		User farmer = createUser(10L, 1L, null);
		when(preferenceRepository.findByTenantIdAndUserId(1L, 10L)).thenReturn(Optional.empty());
		when(notificationRepository.existsByTenantIdAndUserIdAndNotificationTypeAndTitleAndCreatedAtAfter(
				eq(1L), eq(10L), eq("MARKET_PRICE_ALERT"), eq("Onion ₹3000"), any())).thenReturn(true);

		var dup = service.dispatch(
				farmer, NotificationCategory.MARKET_PRICE_ALERT, NotificationPriority.HIGH,
				"Onion ₹3000", "Price high", "/farmer/market-prices", 12);
		assertNull(dup);
	}

	@Test
	void keepsInAppDeliveredWhenEmailFailsAndHandlesRetryExhaustion() {
		User farmer = createUser(10L, 1L, "ramesh@example.in");
		NotificationPreference pref = new NotificationPreference();
		pref.setTenantId(1L);
		pref.setUser(farmer);
		pref.setEmailEnabled(true);

		when(preferenceRepository.findByTenantIdAndUserId(1L, 10L)).thenReturn(Optional.of(pref));
		when(notificationRepository.existsByTenantIdAndUserIdAndNotificationTypeAndTitleAndCreatedAtAfter(
				any(), any(), any(), any(), any())).thenReturn(false);
		when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
			Notification n = inv.getArgument(0);
			n.setId(9L);
			return n;
		});
		doThrow(new BusinessValidationException("SMTP timeout")).when(emailGateway).sendEmail(any(), any(), any());

		var delivered = service.dispatch(
				farmer, NotificationCategory.ADVISOR_RESPONSE, NotificationPriority.URGENT,
				"Advisor Replied", "Check crop report", "/farmer/dashboard", 1);
		assertNotNull(delivered);
		verify(attemptRepository, times(2)).save(any(NotificationDeliveryAttempt.class));

		// Retry attempt exhaustion test
		NotificationDeliveryAttempt failed = new NotificationDeliveryAttempt();
		failed.setNotification(delivered);
		failed.setChannel("EMAIL");
		failed.setRecipient("ramesh@example.in");
		failed.setStatus("FAILED");
		failed.setAttemptCount(2);
		failed.setMaxAttempts(3);

		when(attemptRepository.findRetryableAttempts(any())).thenReturn(List.of(failed));
		int retried = service.retryFailedDeliveries();
		assertEquals(0, retried);
		assertEquals("EXHAUSTED", failed.getStatus());
		assertEquals(3, failed.getAttemptCount());
	}

	@Test
	void dispatchesAndRetriesSmsWhenSmsEnabledAndMobilePresent() {
		User farmer = createUser(11L, 1L, null);
		farmer.setMobileNumber("+919876543210");
		NotificationPreference pref = new NotificationPreference();
		pref.setTenantId(1L);
		pref.setUser(farmer);
		pref.setSmsEnabled(true);
		pref.setEmailEnabled(false);

		when(preferenceRepository.findByTenantIdAndUserId(1L, 11L)).thenReturn(Optional.of(pref));
		when(notificationRepository.existsByTenantIdAndUserIdAndNotificationTypeAndTitleAndCreatedAtAfter(
				any(), any(), any(), any(), any())).thenReturn(false);
		when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
			Notification n = inv.getArgument(0);
			n.setId(15L);
			return n;
		});

		var delivered = service.dispatch(
				farmer, NotificationCategory.WEATHER_ALERT, NotificationPriority.URGENT,
				"Heavy Rain", "Expect 60mm rain today", "/farmer/weather", 4);
		assertNotNull(delivered);
		verify(smsGateway).sendSms(eq("+919876543210"), any());
		verify(attemptRepository, times(2)).save(any(NotificationDeliveryAttempt.class));

		NotificationDeliveryAttempt failedSms = new NotificationDeliveryAttempt();
		failedSms.setNotification(delivered);
		failedSms.setChannel("SMS");
		failedSms.setRecipient("+919876543210");
		failedSms.setStatus("FAILED");
		failedSms.setAttemptCount(1);
		failedSms.setMaxAttempts(3);

		when(attemptRepository.findRetryableAttempts(any())).thenReturn(List.of(failedSms));
		int retried = service.retryFailedDeliveries();
		assertEquals(1, retried);
		assertEquals("SENT", failedSms.getStatus());
		assertEquals(2, failedSms.getAttemptCount());
	}

	private User createUser(Long id, Long tenantId, String email) {
		User u = new User();
		u.setId(id);
		u.setTenantId(tenantId);
		u.setEmail(email);
		u.setFullName("Ramesh");
		return u;
	}
}
