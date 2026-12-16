package com.krushimitra.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;

import com.krushimitra.dto.MarketPriceAlertDto;
import com.krushimitra.dto.MarketPriceAlertRequest;
import com.krushimitra.dto.NotificationItemDto;
import com.krushimitra.dto.NotificationPreferenceDto;
import com.krushimitra.dto.NotificationPreferenceRequest;

public interface NotificationCenterService {

	Page<NotificationItemDto> getNotifications(
			Long userId,
			String category,
			String readFilter,
			LocalDate fromDate,
			LocalDate toDate,
			int page,
			int size
	);

	long getUnreadCount(Long userId);

	void markAsRead(Long userId, Long notificationId);

	int markAllAsRead(Long userId);

	void deleteNotification(Long userId, Long notificationId);

	NotificationPreferenceDto getPreferences(Long userId);

	NotificationPreferenceDto updatePreferences(Long userId, NotificationPreferenceRequest request);

	List<MarketPriceAlertDto> getPriceAlerts(Long farmerId);

	MarketPriceAlertDto createPriceAlert(Long farmerId, MarketPriceAlertRequest request);

	MarketPriceAlertDto togglePriceAlert(Long farmerId, Long alertId);

	void deletePriceAlert(Long farmerId, Long alertId);
}
