package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import com.krushimitra.dto.MarketPriceAlertRequest;
import com.krushimitra.dto.NotificationPreferenceRequest;
import com.krushimitra.entity.MarketPriceAlert;
import com.krushimitra.entity.Notification;
import com.krushimitra.entity.NotificationPreference;
import com.krushimitra.entity.User;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.MarketLocationRepository;
import com.krushimitra.repository.MarketPriceAlertRepository;
import com.krushimitra.repository.NotificationPreferenceRepository;
import com.krushimitra.repository.NotificationRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;

@ExtendWith(MockitoExtension.class)
class NotificationCenterServiceImplTest {

	@Mock private NotificationRepository notificationRepository;
	@Mock private NotificationPreferenceRepository preferenceRepository;
	@Mock private MarketPriceAlertRepository priceAlertRepository;
	@Mock private MarketLocationRepository marketLocationRepository;
	@Mock private UserRepository userRepository;
	@Mock private AuditLogService auditLogService;

	private NotificationCenterServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new NotificationCenterServiceImpl(
				notificationRepository, preferenceRepository, priceAlertRepository,
				marketLocationRepository, userRepository, new TenantIsolationGuard(), auditLogService
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void listsFiltersMarksReadDeletesAndUpdatesPreferencesAndPriceAlerts() {
		TenantContext.setTenantId(1L);
		User farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);

		Notification n = new Notification();
		n.setId(5L);
		n.setTenantId(1L);
		n.setUser(farmer);
		n.setNotificationType("WEATHER_ALERT");
		n.setCategory("WEATHER_ALERT");
		n.setPriority("HIGH");
		n.setTitle("Rain Alert");
		n.setMessage("Heavy rain expected");

		when(notificationRepository.findFilteredForUser(eq(1L), eq(10L), any(), any(), any(), any(), any()))
				.thenReturn(new PageImpl<>(List.of(n)));
		assertEquals(1, service.getNotifications(10L, null, null, null, null, 0, 10).getTotalElements());

		when(notificationRepository.findByIdAndTenantIdAndUserId(5L, 1L, 10L)).thenReturn(Optional.of(n));
		service.markAsRead(10L, 5L);
		assertEquals(true, n.isRead());

		when(notificationRepository.markAllReadForUser(1L, 10L)).thenReturn(3);
		assertEquals(3, service.markAllAsRead(10L));

		service.deleteNotification(10L, 5L);
		verify(notificationRepository).delete(n);

		// Cross-farmer / tenant isolation on notification
		when(notificationRepository.findByIdAndTenantIdAndUserId(5L, 1L, 99L)).thenReturn(Optional.empty());
		assertThrows(ResourceNotFoundException.class, () -> service.markAsRead(99L, 5L));

		// Update preferences & price alert
		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));
		when(preferenceRepository.findByTenantIdAndUserId(1L, 10L)).thenReturn(Optional.empty());
		when(preferenceRepository.save(any(NotificationPreference.class))).thenAnswer(inv -> {
			NotificationPreference p = inv.getArgument(0);
			p.setId(3L);
			return p;
		});

		NotificationPreferenceRequest prefReq = new NotificationPreferenceRequest();
		prefReq.setQuietHoursEnabled(true);
		prefReq.setQuietStartHour(21);
		prefReq.setQuietEndHour(6);
		var prefDto = service.updatePreferences(10L, prefReq);
		assertEquals(true, prefDto.quietHoursEnabled());

		when(priceAlertRepository.save(any(MarketPriceAlert.class))).thenAnswer(inv -> {
			MarketPriceAlert a = inv.getArgument(0);
			a.setId(8L);
			return a;
		});
		MarketPriceAlertRequest alertReq = new MarketPriceAlertRequest();
		alertReq.setCommodityName("Onion");
		alertReq.setConditionType("ABOVE");
		alertReq.setTargetPrice(new BigDecimal("3000"));
		var alertDto = service.createPriceAlert(10L, alertReq);
		assertEquals("Onion", alertDto.commodityName());
		assertEquals(new BigDecimal("3000"), alertDto.targetPrice());
	}
}
