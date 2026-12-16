package com.krushimitra.scheduler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.krushimitra.entity.Crop;
import com.krushimitra.entity.CropActivity;
import com.krushimitra.entity.CropCycle;
import com.krushimitra.entity.FarmField;
import com.krushimitra.entity.Notification;
import com.krushimitra.entity.NotificationPreference;
import com.krushimitra.entity.User;
import com.krushimitra.repository.CropActivityRepository;
import com.krushimitra.repository.CropCycleRepository;
import com.krushimitra.repository.NotificationPreferenceRepository;
import com.krushimitra.repository.NotificationRepository;
import com.krushimitra.utils.DateTimeUtils;

@ExtendWith(MockitoExtension.class)
class CropReminderSchedulerTest {

	@Mock private CropActivityRepository cropActivityRepository;
	@Mock private CropCycleRepository cropCycleRepository;
	@Mock private NotificationRepository notificationRepository;
	@Mock private NotificationPreferenceRepository preferenceRepository;

	@Test
	void createsActivityAndHarvestReminderNotificationsAndMarksSent() {
		CropReminderScheduler scheduler = new CropReminderScheduler(
				cropActivityRepository, cropCycleRepository, notificationRepository, preferenceRepository);

		User farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);

		Crop crop = new Crop();
		crop.setNameEn("Paddy");

		FarmField field = new FarmField();
		field.setName("Plot 1");

		CropCycle cycle = new CropCycle();
		cycle.setId(50L);
		cycle.setTenantId(1L);
		cycle.setFarmer(farmer);
		cycle.setCrop(crop);
		cycle.setField(field);
		cycle.setExpectedHarvestDate(DateTimeUtils.todayIst().plusDays(2));

		CropActivity activity = new CropActivity();
		activity.setId(70L);
		activity.setTenantId(1L);
		activity.setCropCycle(cycle);
		activity.setActivityType("IRRIGATION");
		activity.setTitle("Morning Irrigation");
		activity.setScheduledDate(DateTimeUtils.todayIst().plusDays(1));
		activity.setReminderEnabled(true);
		activity.setReminderSent(false);

		when(preferenceRepository.findByTenantIdAndUserId(1L, 10L)).thenReturn(Optional.empty());
		when(cropActivityRepository.findDueReminders(any(LocalDate.class))).thenReturn(List.of(activity));
		when(cropCycleRepository.findAllByStatusAndExpectedHarvestDateBetween(
				eq("GROWING"), any(LocalDate.class), any(LocalDate.class))).thenReturn(List.of(cycle));
		when(notificationRepository.findTop10ByTenantIdAndUserIdOrderByCreatedAtDesc(1L, 10L))
				.thenReturn(List.of());

		int sent = scheduler.processDueReminders();

		assertEquals(2, sent);
		assertTrue(activity.isReminderSent());
		verify(notificationRepository, org.mockito.Mockito.times(2)).save(any(Notification.class));
	}

	@Test
	void skipsCropAndHarvestRemindersWhenFarmerMutedCropReminders() {
		CropReminderScheduler scheduler = new CropReminderScheduler(
				cropActivityRepository, cropCycleRepository, notificationRepository, preferenceRepository);

		User farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);

		CropCycle cycle = new CropCycle();
		cycle.setId(50L);
		cycle.setTenantId(1L);
		cycle.setFarmer(farmer);

		CropActivity activity = new CropActivity();
		activity.setId(71L);
		activity.setTenantId(1L);
		activity.setCropCycle(cycle);
		activity.setReminderSent(false);

		NotificationPreference muted = new NotificationPreference();
		muted.setCropRemindersEnabled(false);

		when(preferenceRepository.findByTenantIdAndUserId(1L, 10L)).thenReturn(Optional.of(muted));
		when(cropActivityRepository.findDueReminders(any(LocalDate.class))).thenReturn(List.of(activity));
		when(cropCycleRepository.findAllByStatusAndExpectedHarvestDateBetween(
				eq("GROWING"), any(LocalDate.class), any(LocalDate.class))).thenReturn(List.of(cycle));

		int sent = scheduler.processDueReminders();

		assertEquals(0, sent);
		assertTrue(activity.isReminderSent());
		verify(notificationRepository, never()).save(any(Notification.class));
	}
}
