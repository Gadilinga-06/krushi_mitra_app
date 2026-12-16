package com.krushimitra.scheduler;

import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.krushimitra.entity.CropActivity;
import com.krushimitra.entity.CropCycle;
import com.krushimitra.entity.Notification;
import com.krushimitra.entity.NotificationPreference;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.repository.CropActivityRepository;
import com.krushimitra.repository.CropCycleRepository;
import com.krushimitra.repository.NotificationPreferenceRepository;
import com.krushimitra.repository.NotificationRepository;
import com.krushimitra.utils.DateTimeUtils;

/**
 * Dispatches scheduled reminders for upcoming crop activities and expected harvests
 * using the existing Notification system.
 */
@Component
public class CropReminderScheduler {

	private static final Logger log = LoggerFactory.getLogger(CropReminderScheduler.class);

	private final CropActivityRepository cropActivityRepository;
	private final CropCycleRepository cropCycleRepository;
	private final NotificationRepository notificationRepository;
	private final NotificationPreferenceRepository preferenceRepository;

	public CropReminderScheduler(
			CropActivityRepository cropActivityRepository,
			CropCycleRepository cropCycleRepository,
			NotificationRepository notificationRepository,
			NotificationPreferenceRepository preferenceRepository) {
		this.cropActivityRepository = cropActivityRepository;
		this.cropCycleRepository = cropCycleRepository;
		this.notificationRepository = notificationRepository;
		this.preferenceRepository = preferenceRepository;
	}

	@Scheduled(cron = "0 0 6 * * *", zone = "Asia/Kolkata")
	@Transactional
	public void sendDailyCropReminders() {
		int sentCount = processDueReminders();
		if (sentCount > 0) {
			log.info("Dispatched {} crop activity/harvest reminders", sentCount);
		}
	}

	@Transactional
	public int processDueReminders() {
		LocalDate today = DateTimeUtils.todayIst();
		LocalDate tomorrow = today.plusDays(1);
		int count = 0;

		List<CropActivity> dueActivities = cropActivityRepository.findDueReminders(tomorrow);
		for (CropActivity activity : dueActivities) {
			try {
				TenantContext.setTenantId(activity.getTenantId());
				if (!isCropReminderAllowed(activity.getTenantId(), activity.getCropCycle().getFarmer().getId())) {
					activity.setReminderSent(true);
					cropActivityRepository.save(activity);
					continue;
				}
				String actType = activity.getActivityType() != null ? activity.getActivityType().toUpperCase() : "";
				String mappedCategory = actType.contains("IRRIGAT") ? "IRRIGATION_REMINDER"
						: (actType.contains("SOW") ? "SOWING_REMINDER"
								: (actType.contains("HARVEST") ? "HARVEST_REMINDER" : "CROP_ACTIVITY_REMINDER"));
				Notification notification = new Notification();
				notification.setTenantId(activity.getTenantId());
				notification.setUser(activity.getCropCycle().getFarmer());
				notification.setNotificationType("CROP_ACTIVITY_REMINDER");
				notification.setCategory(mappedCategory);
				notification.setPriority("NORMAL");
				notification.setTitle("Crop Reminder: " + activity.getTitle());
				notification.setMessage("Scheduled for " + activity.getScheduledDate()
						+ " on " + activity.getCropCycle().getCrop().getNameEn()
						+ " (" + activity.getActivityType() + ")");
				notification.setActionUrl("/farmer/cycles/" + activity.getCropCycle().getId());
				notificationRepository.save(notification);

				activity.setReminderSent(true);
				cropActivityRepository.save(activity);
				count++;
			} finally {
				TenantContext.clear();
			}
		}

		List<CropCycle> nearHarvest = cropCycleRepository.findAllByStatusAndExpectedHarvestDateBetween(
				"GROWING", today, today.plusDays(3));
		for (CropCycle cycle : nearHarvest) {
			try {
				TenantContext.setTenantId(cycle.getTenantId());
				if (!isCropReminderAllowed(cycle.getTenantId(), cycle.getFarmer().getId())) {
					continue;
				}
				String title = "Harvest Approaching: " + cycle.getCrop().getNameEn();
				boolean alreadySentToday = notificationRepository
						.findTop10ByTenantIdAndUserIdOrderByCreatedAtDesc(
								cycle.getTenantId(), cycle.getFarmer().getId())
						.stream()
						.anyMatch(n -> title.equals(n.getTitle())
								&& n.getActionUrl() != null
								&& n.getActionUrl().endsWith("/" + cycle.getId()));
				if (!alreadySentToday) {
					Notification notification = new Notification();
					notification.setTenantId(cycle.getTenantId());
					notification.setUser(cycle.getFarmer());
					notification.setNotificationType("HARVEST_REMINDER");
					notification.setCategory("HARVEST_REMINDER");
					notification.setPriority("HIGH");
					notification.setTitle(title);
					notification.setMessage("Expected harvest date is " + cycle.getExpectedHarvestDate()
							+ " for field " + cycle.getField().getName() + ".");
					notification.setActionUrl("/farmer/cycles/" + cycle.getId());
					notificationRepository.save(notification);
					count++;
				}
			} finally {
				TenantContext.clear();
			}
		}
		return count;
	}

	private boolean isCropReminderAllowed(Long tenantId, Long userId) {
		return preferenceRepository.findByTenantIdAndUserId(tenantId, userId)
				.map(NotificationPreference::isCropRemindersEnabled)
				.orElse(true);
	}
}
