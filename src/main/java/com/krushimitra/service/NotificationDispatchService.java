package com.krushimitra.service;

import com.krushimitra.constants.NotificationCategory;
import com.krushimitra.constants.NotificationPriority;
import com.krushimitra.entity.Notification;
import com.krushimitra.entity.NotificationPreference;
import com.krushimitra.entity.User;

public interface NotificationDispatchService {

	Notification dispatch(
			User user,
			NotificationCategory category,
			NotificationPriority priority,
			String title,
			String message,
			String actionUrl,
			long dedupeHours
	);

	boolean isCategoryAllowed(NotificationPreference pref, NotificationCategory category);

	boolean isWithinQuietHours(NotificationPreference pref, int hourIst);

	int retryFailedDeliveries();
}
