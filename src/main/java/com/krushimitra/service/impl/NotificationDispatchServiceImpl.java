package com.krushimitra.service.impl;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.krushimitra.constants.NotificationCategory;
import com.krushimitra.constants.NotificationPriority;
import com.krushimitra.entity.Notification;
import com.krushimitra.entity.NotificationDeliveryAttempt;
import com.krushimitra.entity.NotificationPreference;
import com.krushimitra.entity.User;
import com.krushimitra.integration.EmailGateway;
import com.krushimitra.integration.SmsGateway;
import com.krushimitra.repository.NotificationDeliveryAttemptRepository;
import com.krushimitra.repository.NotificationPreferenceRepository;
import com.krushimitra.repository.NotificationRepository;
import com.krushimitra.service.NotificationDispatchService;
import com.krushimitra.utils.DateTimeUtils;

@Service
public class NotificationDispatchServiceImpl implements NotificationDispatchService {

	private static final Logger log = LoggerFactory.getLogger(NotificationDispatchServiceImpl.class);

	private final NotificationRepository notificationRepository;
	private final NotificationPreferenceRepository preferenceRepository;
	private final NotificationDeliveryAttemptRepository deliveryAttemptRepository;
	private final EmailGateway emailGateway;
	private final SmsGateway smsGateway;

	public NotificationDispatchServiceImpl(
			NotificationRepository notificationRepository,
			NotificationPreferenceRepository preferenceRepository,
			NotificationDeliveryAttemptRepository deliveryAttemptRepository,
			EmailGateway emailGateway) {
		this(notificationRepository, preferenceRepository, deliveryAttemptRepository, emailGateway, null);
	}

	@Autowired
	public NotificationDispatchServiceImpl(
			NotificationRepository notificationRepository,
			NotificationPreferenceRepository preferenceRepository,
			NotificationDeliveryAttemptRepository deliveryAttemptRepository,
			EmailGateway emailGateway,
			SmsGateway smsGateway) {
		this.notificationRepository = notificationRepository;
		this.preferenceRepository = preferenceRepository;
		this.deliveryAttemptRepository = deliveryAttemptRepository;
		this.emailGateway = emailGateway;
		this.smsGateway = smsGateway;
	}

	@Override
	@Transactional
	public Notification dispatch(
			User user,
			NotificationCategory category,
			NotificationPriority priority,
			String title,
			String message,
			String actionUrl,
			long dedupeHours) {
		Long tenantId = user.getTenantId();
		NotificationPreference pref = preferenceRepository.findByTenantIdAndUserId(tenantId, user.getId())
				.orElseGet(() -> defaultPreferences(tenantId, user));

		if (!isCategoryAllowed(pref, category)) {
			return null;
		}

		if (dedupeHours > 0 && notificationRepository
				.existsByTenantIdAndUserIdAndNotificationTypeAndTitleAndCreatedAtAfter(
						tenantId, user.getId(), category.name(), title,
						Instant.now().minus(dedupeHours, ChronoUnit.HOURS))) {
			return null;
		}

		int currentHourIst = ZonedDateTime.now(DateTimeUtils.IST_ZONE).getHour();
		boolean inQuietHours = category != NotificationCategory.ACCOUNT_SECURITY
				&& priority != NotificationPriority.URGENT
				&& isWithinQuietHours(pref, currentHourIst);

		Notification notification = new Notification();
		notification.setTenantId(tenantId);
		notification.setUser(user);
		notification.setNotificationType(category.name());
		notification.setCategory(category.name());
		notification.setPriority(priority.name());
		notification.setTitle(title);
		notification.setMessage(message);
		notification.setActionUrl(actionUrl);
		notification.setDeliveryChannel("IN_APP");
		notification.setDeliveryStatus(inQuietHours ? "SUPPRESSED_QUIET_HOURS" : "DELIVERED");
		final Notification savedNotification = notificationRepository.save(notification);

		recordAttempt(tenantId, savedNotification, "IN_APP", user.getId().toString(), "SENT", null);

		if (pref.isEmailEnabled() && StringUtils.hasText(user.getEmail()) && !inQuietHours) {
			attemptExternalDelivery(tenantId, savedNotification, "EMAIL", user.getEmail(),
					() -> emailGateway.sendEmail(
							user.getEmail(),
							"[Krushi Mitra] " + savedNotification.getTitle(),
							"<p>" + savedNotification.getMessage() + "</p>"));
		}

		if (smsGateway != null && pref.isSmsEnabled() && StringUtils.hasText(user.getMobileNumber()) && !inQuietHours) {
			String smsText = "[Krushi Mitra] " + savedNotification.getTitle() + ": " + savedNotification.getMessage();
			attemptExternalDelivery(tenantId, savedNotification, "SMS", user.getMobileNumber(),
					() -> smsGateway.sendSms(user.getMobileNumber(), truncate(smsText, 300)));
		}

		return savedNotification;
	}

	@Override
	public boolean isCategoryAllowed(NotificationPreference pref, NotificationCategory category) {
		if (pref == null || category == NotificationCategory.ACCOUNT_SECURITY) {
			return true;
		}
		return switch (category) {
			case WEATHER_ALERT, HEAVY_RAIN_ALERT, EXTREME_TEMP_ALERT -> pref.isWeatherAlertsEnabled();
			case MARKET_PRICE_ALERT -> pref.isMarketAlertsEnabled();
			case CROP_ACTIVITY_REMINDER, IRRIGATION_REMINDER, SOWING_REMINDER, HARVEST_REMINDER ->
					pref.isCropRemindersEnabled();
			case GOVERNMENT_SCHEME_ANNOUNCEMENT, SCHEME_APPLICATION_STATUS, AGRICULTURAL_ANNOUNCEMENT ->
					pref.isSchemeAlertsEnabled();
			case ADVISOR_RESPONSE, DISEASE_UPDATE -> pref.isAdvisorAlertsEnabled();
			case FINANCIAL_REMINDER -> pref.isFinancialAlertsEnabled();
			case ACCOUNT_SECURITY -> true;
		};
	}

	@Override
	public boolean isWithinQuietHours(NotificationPreference pref, int hourIst) {
		if (pref == null || !pref.isQuietHoursEnabled()) {
			return false;
		}
		int start = pref.getQuietStartHour();
		int end = pref.getQuietEndHour();
		if (start == end) {
			return false;
		}
		if (start < end) {
			return hourIst >= start && hourIst < end;
		}
		// Overnight quiet hours e.g. 22:00 -> 06:00
		return hourIst >= start || hourIst < end;
	}

	@Override
	@Transactional
	public int retryFailedDeliveries() {
		Instant now = Instant.now();
		List<NotificationDeliveryAttempt> retryables = deliveryAttemptRepository.findRetryableAttempts(now);
		int retried = 0;
		for (NotificationDeliveryAttempt attempt : retryables) {
			String channel = attempt.getChannel();
			if (!"EMAIL".equalsIgnoreCase(channel) && !("SMS".equalsIgnoreCase(channel) && smsGateway != null)) {
				continue;
			}
			Notification n = attempt.getNotification();
			try {
				if ("EMAIL".equalsIgnoreCase(channel)) {
					emailGateway.sendEmail(attempt.getRecipient(), "[Krushi Mitra] " + n.getTitle(),
							"<p>" + n.getMessage() + "</p>");
				} else {
					smsGateway.sendSms(attempt.getRecipient(),
							truncate("[Krushi Mitra] " + n.getTitle() + ": " + n.getMessage(), 300));
				}
				attempt.setStatus("SENT");
				attempt.setAttemptCount(attempt.getAttemptCount() + 1);
				attempt.setNextRetryAt(null);
				attempt.setLastError(null);
				deliveryAttemptRepository.save(attempt);
				retried++;
			} catch (Exception ex) {
				int nextCount = attempt.getAttemptCount() + 1;
				attempt.setAttemptCount(nextCount);
				attempt.setLastError(truncate(ex.getMessage(), 480));
				if (nextCount >= attempt.getMaxAttempts()) {
					attempt.setStatus("EXHAUSTED");
					attempt.setNextRetryAt(null);
				} else {
					attempt.setStatus("FAILED");
					attempt.setNextRetryAt(now.plus(15L * nextCount, ChronoUnit.MINUTES));
				}
				deliveryAttemptRepository.save(attempt);
				log.warn("Retry #{} failed for notification {}: {}", nextCount, n.getId(), ex.getMessage());
			}
		}
		return retried;
	}

	private void attemptExternalDelivery(
			Long tenantId,
			Notification notification,
			String channel,
			String recipient,
			Runnable sender) {
		NotificationDeliveryAttempt attempt = new NotificationDeliveryAttempt();
		attempt.setTenantId(tenantId);
		attempt.setNotification(notification);
		attempt.setChannel(channel);
		attempt.setRecipient(recipient);
		attempt.setMaxAttempts(3);
		try {
			sender.run();
			attempt.setStatus("SENT");
			attempt.setAttemptCount(1);
		} catch (Exception ex) {
			attempt.setStatus("FAILED");
			attempt.setAttemptCount(1);
			attempt.setNextRetryAt(Instant.now().plus(15, ChronoUnit.MINUTES));
			attempt.setLastError(truncate(ex.getMessage(), 480));
			log.warn("Optional {} delivery failed for {}: {}; in-app notification preserved.",
					channel, recipient, ex.getMessage());
		}
		deliveryAttemptRepository.save(attempt);
	}

	private void recordAttempt(
			Long tenantId,
			Notification notification,
			String channel,
			String recipient,
			String status,
			String error) {
		NotificationDeliveryAttempt attempt = new NotificationDeliveryAttempt();
		attempt.setTenantId(tenantId);
		attempt.setNotification(notification);
		attempt.setChannel(channel);
		attempt.setRecipient(recipient);
		attempt.setStatus(status);
		attempt.setAttemptCount(1);
		attempt.setMaxAttempts(1);
		attempt.setLastError(error);
		deliveryAttemptRepository.save(attempt);
	}

	private NotificationPreference defaultPreferences(Long tenantId, User user) {
		NotificationPreference p = new NotificationPreference();
		p.setTenantId(tenantId);
		p.setUser(user);
		return p;
	}

	private String truncate(String s, int max) {
		if (s == null) return null;
		return s.length() <= max ? s : s.substring(0, max);
	}
}
