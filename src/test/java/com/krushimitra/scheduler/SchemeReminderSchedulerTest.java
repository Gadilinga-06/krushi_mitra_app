package com.krushimitra.scheduler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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

@ExtendWith(MockitoExtension.class)
class SchemeReminderSchedulerTest {

	@Mock private FarmerSchemeApplicationRepository applicationRepository;
	@Mock private FarmerSchemeDocumentRepository documentRepository;
	@Mock private GovernmentSchemeRepository schemeRepository;
	@Mock private UserRepository userRepository;
	@Mock private NotificationRepository notificationRepository;

	private SchemeReminderScheduler scheduler;

	@BeforeEach
	void setUp() {
		scheduler = new SchemeReminderScheduler(
				applicationRepository, documentRepository, schemeRepository,
				userRepository, notificationRepository
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void sendsDeduplicatedFollowUpDocumentAndDeadlineReminders() {
		LocalDate today = DateTimeUtils.todayIst();
		User farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);

		GovernmentScheme scheme = new GovernmentScheme();
		scheme.setId(5L);
		scheme.setTitleEn("PMFBY");
		scheme.setRequiredDocuments("Aadhaar, RTC");
		scheme.setDeadlineDate(today.plusDays(3));
		scheme.setOfficialSourceName("PMFBY Official Portal");

		FarmerSchemeApplication app = new FarmerSchemeApplication();
		app.setId(22L);
		app.setTenantId(1L);
		app.setFarmer(farmer);
		app.setScheme(scheme);
		app.setStatus("DOCUMENTS_PENDING");
		app.setFollowUpDate(today.plusDays(1));

		when(applicationRepository.findApplicationsNeedingFollowUp(any(), any())).thenReturn(List.of(app));
		when(applicationRepository.findPendingDocumentApplications()).thenReturn(List.of(app));
		when(documentRepository.countByTenantIdAndFarmerIdAndSchemeId(1L, 10L, 5L)).thenReturn(0L);
		when(schemeRepository.findAllByActiveTrueAndDeadlineDateBetween(any(), any())).thenReturn(List.of(scheme));
		when(userRepository.findUsersByTenantAndRoleAndStatus(null, RoleName.ROLE_FARMER, UserStatus.ACTIVE))
				.thenReturn(List.of(farmer));

		when(notificationRepository.existsByTenantIdAndUserIdAndNotificationTypeAndTitleAndCreatedAtAfter(
				eq(1L), eq(10L), any(), any(), any())).thenReturn(false);

		int sent = scheduler.processDueSchemeReminders();
		assertEquals(2, sent);
		// Second reminder in same run sees app.lastRemindedOn set to today so pending-doc skipped;
		// follow-up (1) + deadline (1) = 2 notifications
		verify(notificationRepository, times(2)).save(any(Notification.class));
	}
}
