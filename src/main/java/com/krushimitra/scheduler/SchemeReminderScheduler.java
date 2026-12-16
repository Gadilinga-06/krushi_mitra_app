package com.krushimitra.scheduler;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.entity.FarmerSchemeApplication;
import com.krushimitra.entity.GovernmentScheme;
import com.krushimitra.entity.Notification;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.repository.FarmerSchemeApplicationRepository;
import com.krushimitra.repository.FarmerSchemeDocumentRepository;
import com.krushimitra.repository.GovernmentSchemeRepository;
import com.krushimitra.repository.NotificationRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.utils.DateTimeUtils;

/**
 * Dispatches deduplicated scheme deadline, follow-up, and pending-document reminders
 * using the existing Notification system.
 */
@Component
public class SchemeReminderScheduler {

	private static final Logger log = LoggerFactory.getLogger(SchemeReminderScheduler.class);

	private final FarmerSchemeApplicationRepository applicationRepository;
	private final FarmerSchemeDocumentRepository documentRepository;
	private final GovernmentSchemeRepository schemeRepository;
	private final UserRepository userRepository;
	private final NotificationRepository notificationRepository;

	public SchemeReminderScheduler(
			FarmerSchemeApplicationRepository applicationRepository,
			FarmerSchemeDocumentRepository documentRepository,
			GovernmentSchemeRepository schemeRepository,
			UserRepository userRepository,
			NotificationRepository notificationRepository) {
		this.applicationRepository = applicationRepository;
		this.documentRepository = documentRepository;
		this.schemeRepository = schemeRepository;
		this.userRepository = userRepository;
		this.notificationRepository = notificationRepository;
	}

	@Scheduled(cron = "0 0 7 * * *", zone = "Asia/Kolkata")
	@Transactional
	public void sendDailySchemeReminders() {
		int sent = processDueSchemeReminders();
		if (sent > 0) {
			log.info("Dispatched {} government scheme reminders", sent);
		}
	}

	@Transactional
	public int processDueSchemeReminders() {
		LocalDate today = DateTimeUtils.todayIst();
		int count = 0;

		// 1. Follow-up date reminders (within next 2 days)
		List<FarmerSchemeApplication> followUps = applicationRepository.findApplicationsNeedingFollowUp(
				today, today.plusDays(2));
		for (FarmerSchemeApplication app : followUps) {
			try {
				TenantContext.setTenantId(app.getTenantId());
				String title = "Scheme Follow-up Due: " + app.getScheme().getTitleEn();
				if (sendUniqueReminder(
						app.getTenantId(), app.getFarmer(), "SCHEME_FOLLOWUP_REMINDER", title,
						"Follow-up scheduled for " + app.getFollowUpDate() + " (Current status: " + app.getStatus() + ")",
						"/farmer/schemes/" + app.getScheme().getId(), 24)) {
					app.setLastRemindedOn(today);
					applicationRepository.save(app);
					count++;
				}
			} finally {
				TenantContext.clear();
			}
		}

		// 2. Missing documents reminders for tracked INTERESTED / DOCUMENTS_PENDING applications
		List<FarmerSchemeApplication> docPending = applicationRepository.findPendingDocumentApplications();
		for (FarmerSchemeApplication app : docPending) {
			try {
				TenantContext.setTenantId(app.getTenantId());
				long docs = documentRepository.countByTenantIdAndFarmerIdAndSchemeId(
						app.getTenantId(), app.getFarmer().getId(), app.getScheme().getId());
				if (docs == 0 && (app.getLastRemindedOn() == null
						|| app.getLastRemindedOn().isBefore(today.minusDays(7)))) {
					String title = "Documents Needed: " + app.getScheme().getTitleEn();
					if (sendUniqueReminder(
							app.getTenantId(), app.getFarmer(), "SCHEME_DOCUMENTS_REMINDER", title,
							"Prepare/upload supporting documents before applying: " + app.getScheme().getRequiredDocuments(),
							"/farmer/schemes/" + app.getScheme().getId(), 168)) {
						app.setLastRemindedOn(today);
						applicationRepository.save(app);
						count++;
					}
				}
			} finally {
				TenantContext.clear();
			}
		}

		// 3. Official application deadline reminders (within next 7 days)
		List<GovernmentScheme> closingSoon = schemeRepository.findAllByActiveTrueAndDeadlineDateBetween(
				today, today.plusDays(7));
		for (GovernmentScheme scheme : closingSoon) {
			List<User> farmers = userRepository.findUsersByTenantAndRoleAndStatus(
					scheme.getTenantId(), RoleName.ROLE_FARMER, UserStatus.ACTIVE);
			for (User farmer : farmers) {
				try {
					TenantContext.setTenantId(farmer.getTenantId());
					String title = "Scheme Closing Soon: " + scheme.getTitleEn();
					if (sendUniqueReminder(
							farmer.getTenantId(), farmer, "SCHEME_DEADLINE_REMINDER", title,
							"Application window closes on " + scheme.getDeadlineDate()
									+ ". Apply via " + scheme.getOfficialSourceName(),
							"/farmer/schemes/" + scheme.getId(), 168)) {
						count++;
					}
				} finally {
					TenantContext.clear();
				}
			}
		}
		return count;
	}

	private boolean sendUniqueReminder(
			Long tenantId,
			User farmer,
			String type,
			String title,
			String message,
			String actionUrl,
			long dedupeHours) {
		boolean alreadySent = notificationRepository
				.existsByTenantIdAndUserIdAndNotificationTypeAndTitleAndCreatedAtAfter(
						tenantId, farmer.getId(), type, title, Instant.now().minus(dedupeHours, ChronoUnit.HOURS));
		if (alreadySent) {
			return false;
		}
		Notification notification = new Notification();
		notification.setTenantId(tenantId);
		notification.setUser(farmer);
		notification.setNotificationType(type);
		notification.setTitle(title);
		notification.setMessage(message);
		notification.setActionUrl(actionUrl);
		notificationRepository.save(notification);
		return true;
	}
}
