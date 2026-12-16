package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.krushimitra.dto.AdvisorQueryReplyRequest;
import com.krushimitra.dto.DiseaseGuidanceRequest;
import com.krushimitra.entity.AdvisorQuery;
import com.krushimitra.entity.Crop;
import com.krushimitra.entity.DiseaseRecord;
import com.krushimitra.entity.Notification;
import com.krushimitra.entity.User;
import com.krushimitra.exception.UnauthorizedAccessException;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.AdvisorArticleRepository;
import com.krushimitra.repository.AdvisorProfileRepository;
import com.krushimitra.repository.AdvisorQueryRepository;
import com.krushimitra.repository.DiseaseRecordRepository;
import com.krushimitra.repository.NotificationRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;

@ExtendWith(MockitoExtension.class)
class AdvisorDashboardServiceImplTest {

	@Mock private AdvisorProfileRepository advisorProfileRepository;
	@Mock private AdvisorQueryRepository advisorQueryRepository;
	@Mock private DiseaseRecordRepository diseaseRecordRepository;
	@Mock private AdvisorArticleRepository advisorArticleRepository;
	@Mock private UserRepository userRepository;
	@Mock private NotificationRepository notificationRepository;
	@Mock private AuditLogService auditLogService;

	private AdvisorDashboardServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new AdvisorDashboardServiceImpl(
				advisorProfileRepository, advisorQueryRepository, diseaseRecordRepository,
				advisorArticleRepository, userRepository, notificationRepository,
				new TenantIsolationGuard(), auditLogService
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void advisorCanReplyToUnassignedQueryAndNotifiesFarmer() {
		TenantContext.setTenantId(1L);
		User advisor = new User();
		advisor.setId(20L);
		advisor.setTenantId(1L);
		advisor.setFullName("Dr. Kavitha");

		User farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);
		farmer.setFullName("Ramesh");

		AdvisorQuery query = new AdvisorQuery();
		query.setId(5L);
		query.setTenantId(1L);
		query.setFarmer(farmer);
		query.setSubject("Ragi leaf spot");
		query.setQuestion("Leaves turning brown");
		query.setStatus("OPEN");

		when(userRepository.findByIdAndTenantId(20L, 1L)).thenReturn(Optional.of(advisor));
		when(advisorQueryRepository.findByIdAndTenantId(5L, 1L)).thenReturn(Optional.of(query));
		when(advisorQueryRepository.save(any(AdvisorQuery.class))).thenAnswer(inv -> inv.getArgument(0));

		AdvisorQueryReplyRequest req = new AdvisorQueryReplyRequest();
		req.setResponse("Ensure proper drainage and consult local KVK before spraying.");

		var dto = service.replyToQuery(20L, 5L, req);
		assertEquals("RESOLVED", dto.status());
		verify(notificationRepository).save(any(Notification.class));
	}

	@Test
	void advisorCannotHijackQueryAssignedToAnotherAdvisor() {
		TenantContext.setTenantId(1L);
		User currentAdvisor = new User();
		currentAdvisor.setId(20L);
		currentAdvisor.setTenantId(1L);

		User otherAdvisor = new User();
		otherAdvisor.setId(21L);
		otherAdvisor.setTenantId(1L);

		AdvisorQuery query = new AdvisorQuery();
		query.setId(6L);
		query.setTenantId(1L);
		query.setAdvisor(otherAdvisor);

		when(userRepository.findByIdAndTenantId(20L, 1L)).thenReturn(Optional.of(currentAdvisor));
		when(advisorQueryRepository.findByIdAndTenantId(6L, 1L)).thenReturn(Optional.of(query));

		AdvisorQueryReplyRequest req = new AdvisorQueryReplyRequest();
		req.setResponse("Reply");

		assertThrows(UnauthorizedAccessException.class, () -> service.replyToQuery(20L, 6L, req));
	}

	@Test
	void advisorAddsFinalDiseaseGuidanceRequestsPhotoAndNotifiesFarmer() {
		TenantContext.setTenantId(1L);
		User advisor = new User();
		advisor.setId(20L);
		advisor.setTenantId(1L);
		advisor.setFullName("Dr. Kavitha");

		User farmer = new User();
		farmer.setId(10L);
		farmer.setTenantId(1L);
		farmer.setFullName("Ramesh");

		Crop crop = new Crop();
		crop.setId(3L);
		crop.setNameEn("Rice");

		DiseaseRecord record = new DiseaseRecord();
		record.setId(15L);
		record.setTenantId(1L);
		record.setFarmer(farmer);
		record.setCrop(crop);
		record.setPredictedCondition("Rice Blast");
		record.setStatus("PENDING_ADVISOR_REVIEW");

		when(userRepository.findByIdAndTenantId(20L, 1L)).thenReturn(Optional.of(advisor));
		when(diseaseRecordRepository.findByIdAndTenantId(15L, 1L)).thenReturn(Optional.of(record));
		when(diseaseRecordRepository.save(any(DiseaseRecord.class))).thenAnswer(inv -> inv.getArgument(0));

		DiseaseGuidanceRequest req = new DiseaseGuidanceRequest();
		req.setAdvisorNotes("Lesions look consistent with blast; inspect neck panicles.");
		req.setFinalGuidance("Avoid excess urea top-dressing and drain standing water briefly.");
		req.setRequestAdditionalPhoto(true);

		var dto = service.addDiseaseGuidance(20L, 15L, req);
		assertEquals("ADDITIONAL_PHOTO_REQUESTED", dto.status());
		assertEquals("Avoid excess urea top-dressing and drain standing water briefly.", dto.finalGuidance());
		assertEquals(true, dto.additionalPhotoRequested());
		verify(notificationRepository).save(any(Notification.class));

		req.setRequestAdditionalPhoto(false);
		var reviewedDto = service.addDiseaseGuidance(20L, 15L, req);
		assertEquals("REVIEWED", reviewedDto.status());
	}

	@Test
	void advisorCannotReviewDiseaseRecordAssignedToAnotherAdvisor() {
		TenantContext.setTenantId(1L);
		User currentAdvisor = new User();
		currentAdvisor.setId(20L);
		currentAdvisor.setTenantId(1L);

		User otherAdvisor = new User();
		otherAdvisor.setId(21L);
		otherAdvisor.setTenantId(1L);

		DiseaseRecord record = new DiseaseRecord();
		record.setId(16L);
		record.setTenantId(1L);
		record.setAssignedAdvisor(otherAdvisor);

		when(userRepository.findByIdAndTenantId(20L, 1L)).thenReturn(Optional.of(currentAdvisor));
		when(diseaseRecordRepository.findByIdAndTenantId(16L, 1L)).thenReturn(Optional.of(record));

		DiseaseGuidanceRequest req = new DiseaseGuidanceRequest();
		req.setAdvisorNotes("Notes");
		assertThrows(UnauthorizedAccessException.class, () -> service.addDiseaseGuidance(20L, 16L, req));
	}
}
