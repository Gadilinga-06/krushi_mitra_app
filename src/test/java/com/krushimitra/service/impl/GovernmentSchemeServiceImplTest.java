package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.mock.web.MockMultipartFile;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.dto.GovernmentSchemeRequest;
import com.krushimitra.dto.SchemeApplicationRequest;
import com.krushimitra.entity.FarmerProfile;
import com.krushimitra.entity.FarmerSchemeApplication;
import com.krushimitra.entity.FarmerSchemeDocument;
import com.krushimitra.entity.GovernmentScheme;
import com.krushimitra.entity.Notification;
import com.krushimitra.entity.User;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.integration.MySchemeIntegrationAdapter;
import com.krushimitra.integration.MySchemeIntegrationAdapter.ExternalSchemeSummary;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.CropCycleRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerProfileRepository;
import com.krushimitra.repository.FarmerSchemeApplicationRepository;
import com.krushimitra.repository.FarmerSchemeDocumentRepository;
import com.krushimitra.repository.GovernmentSchemeRepository;
import com.krushimitra.repository.NotificationRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.utils.SecureDocumentStorageService;

@ExtendWith(MockitoExtension.class)
class GovernmentSchemeServiceImplTest {

	@TempDir
	Path tempDir;

	@Mock private GovernmentSchemeRepository schemeRepository;
	@Mock private FarmerProfileRepository farmerProfileRepository;
	@Mock private FarmRepository farmRepository;
	@Mock private CropCycleRepository cropCycleRepository;
	@Mock private FarmerSchemeApplicationRepository applicationRepository;
	@Mock private FarmerSchemeDocumentRepository documentRepository;
	@Mock private UserRepository userRepository;
	@Mock private NotificationRepository notificationRepository;
	@Mock private AuditLogService auditLogService;

	private GovernmentSchemeServiceImpl service;

	@BeforeEach
	void setUp() {
		AppProperties props = new AppProperties();
		props.getStorage().setUploadDir(tempDir.toString());
		props.getStorage().setDocumentEncryptionKey("test-key-scheme-docs");
		SecureDocumentStorageService docStorage = new SecureDocumentStorageService(props);

		service = new GovernmentSchemeServiceImpl(
				schemeRepository,
				farmerProfileRepository,
				farmRepository,
				cropCycleRepository,
				applicationRepository,
				documentRepository,
				userRepository,
				notificationRepository,
				new SchemeEligibilityServiceImpl(),
				docStorage,
				new TenantIsolationGuard(),
				auditLogService
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void prioritizesKarnatakaSchemeForKarnatakaFarmerAndFiltersByState() {
		TenantContext.setTenantId(1L);
		FarmerProfile profile = new FarmerProfile();
		profile.setState("Karnataka");
		profile.setDistrict("Mandya");
		profile.setTotalLandAcres(new BigDecimal("2.0"));
		profile.setOwnershipStatus("OWNER_CULTIVATOR");
		profile.setPrimaryFarmingActivity("CROP_FARMING");
		profile.setIrrigationAvailableExplicit(false);
		profile.setHasFruitsId(true);
		profile.setHasBankAccount(true);

		GovernmentScheme central = createScheme(1L, "PM-KISAN", "CENTRAL", null, "Farmer Income Support");
		GovernmentScheme ka = createScheme(2L, "Karnataka Krishi Bhagya", "STATE", "Karnataka", "Irrigation Subsidies");
		ka.setRequiresIrrigation(false);
		ka.setRequiresFruitsId(true);
		GovernmentScheme mh = createScheme(3L, "Maharashtra MahaDBT", "STATE", "Maharashtra", "Irrigation Subsidies");

		when(farmerProfileRepository.findByUserIdAndTenantId(10L, 1L)).thenReturn(Optional.of(profile));
		when(farmRepository.findAllByTenantIdAndFarmerIdAndArchivedFalseOrderByCreatedAtDesc(1L, 10L)).thenReturn(List.of());
		when(cropCycleRepository.findAllByTenantIdAndFarmerIdOrderBySowingDateDesc(1L, 10L)).thenReturn(List.of());
		when(applicationRepository.findAllByTenantIdAndFarmerIdOrderByUpdatedAtDesc(1L, 10L)).thenReturn(List.of());
		when(schemeRepository.findAllAvailableForTenant(1L)).thenReturn(List.of(central, mh, ka));

		var kaResults = service.searchAndRecommendSchemes(10L, "", "Karnataka", "", "", "");
		assertEquals(2, kaResults.size());
		assertEquals("Karnataka Krishi Bhagya", kaResults.get(0).titleEn());
	}

	@Test
	void savesApplicationTrackingAndSendsNotificationOnce() {
		TenantContext.setTenantId(1L);
		User farmer = createUser(10L, 1L);
		GovernmentScheme scheme = createScheme(1L, "PM-KISAN", "CENTRAL", null, "Farmer Income Support");

		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));
		when(schemeRepository.findAccessibleScheme(1L, 1L)).thenReturn(Optional.of(scheme));
		when(applicationRepository.findByTenantIdAndFarmerIdAndSchemeId(1L, 10L, 1L)).thenReturn(Optional.empty());
		when(applicationRepository.save(any(FarmerSchemeApplication.class))).thenAnswer(inv -> {
			FarmerSchemeApplication a = inv.getArgument(0);
			a.setId(44L);
			return a;
		});
		when(notificationRepository.existsByTenantIdAndUserIdAndNotificationTypeAndTitleAndCreatedAtAfter(
				eq(1L), eq(10L), eq("SCHEME_STATUS_UPDATED"), any(), any())).thenReturn(false);

		SchemeApplicationRequest req = new SchemeApplicationRequest();
		req.setStatus("SUBMITTED");
		req.setReferenceNumber("PMK-KA-123");

		var dto = service.saveOrUpdateApplication(10L, 1L, req);
		assertEquals("SUBMITTED", dto.status());
		assertEquals("PMK-KA-123", dto.referenceNumber());
		verify(notificationRepository, times(1)).save(any(Notification.class));
	}

	@Test
	void preventsCrossFarmerAndCrossTenantDocumentAccess() throws Exception {
		TenantContext.setTenantId(1L);
		User farmer = createUser(10L, 1L);
		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));
		when(documentRepository.save(any(FarmerSchemeDocument.class))).thenAnswer(inv -> {
			FarmerSchemeDocument d = inv.getArgument(0);
			d.setId(91L);
			return d;
		});

		byte[] pdf = "%PDF-1.4\ntest".getBytes(StandardCharsets.US_ASCII);
		MockMultipartFile file = new MockMultipartFile("file", "rtc.pdf", "application/pdf", pdf);
		var docDto = service.uploadSupportingDocument(10L, null, "LAND_RECORD_RTC", "My RTC", file);
		assertTrue(docDto.encrypted());

		// Another farmer (99L) cannot load farmer 10L's document
		when(documentRepository.findByIdAndTenantIdAndFarmerId(91L, 1L, 99L)).thenReturn(Optional.empty());
		assertThrows(ResourceNotFoundException.class, () -> service.loadAuthorizedDocument(99L, 91L));

		// Cross-tenant (tenant 2L) farmer 10L cannot load tenant 1L's document
		TenantContext.setTenantId(2L);
		when(documentRepository.findByIdAndTenantIdAndFarmerId(91L, 2L, 10L)).thenReturn(Optional.empty());
		assertThrows(ResourceNotFoundException.class, () -> service.loadAuthorizedDocument(10L, 91L));
	}

	@Test
	void adminCreatesSchemeLogsAuditAndNotifiesMatchingStateFarmers() {
		TenantContext.setTenantId(1L);
		User kaFarmer = createUser(10L, 1L);
		User mhFarmer = createUser(11L, 1L);
		FarmerProfile kaProfile = new FarmerProfile();
		kaProfile.setState("Karnataka");
		FarmerProfile mhProfile = new FarmerProfile();
		mhProfile.setState("Maharashtra");

		when(schemeRepository.existsBySchemeCodeIgnoreCase("KA_RAITHA_SIRI")).thenReturn(false);
		when(schemeRepository.save(any(GovernmentScheme.class))).thenAnswer(inv -> {
			GovernmentScheme s = inv.getArgument(0);
			s.setId(55L);
			return s;
		});
		when(userRepository.findUsersByTenantAndRoleAndStatus(null, RoleName.ROLE_FARMER, UserStatus.ACTIVE))
				.thenReturn(List.of(kaFarmer, mhFarmer));
		when(farmerProfileRepository.findByUserIdAndTenantId(10L, 1L)).thenReturn(Optional.of(kaProfile));
		when(farmerProfileRepository.findByUserIdAndTenantId(11L, 1L)).thenReturn(Optional.of(mhProfile));
		when(notificationRepository.existsByTenantIdAndUserIdAndNotificationTypeAndActionUrl(
				1L, 10L, "NEW_SCHEME_AVAILABLE", "/farmer/schemes/55")).thenReturn(false);

		GovernmentSchemeRequest req = new GovernmentSchemeRequest();
		req.setSchemeCode("KA_RAITHA_SIRI");
		req.setTitleEn("Raitha Siri");
		req.setLevel("STATE");
		req.setStateName("Karnataka");
		req.setCategory("Seeds and Fertilizer Assistance");
		req.setSummary("Support for millet farmers.");
		req.setEligibility("Karnataka millet growers.");
		req.setRequiredDocuments("FRUITS ID, RTC");
		req.setApplicationProcess("Apply via RSK");
		req.setOfficialUrl("https://raitamitra.karnataka.gov.in/");

		var result = service.createOrUpdateSchemeByAdmin(null, req, 30L);
		assertEquals("Raitha Siri", result.titleEn());
		verify(auditLogService).log(eq(1L), eq(30L), eq("ROLE_ADMIN"),
				eq("SCHEME_CREATED"), eq("GovernmentScheme"), eq("55"), eq(null), any());
		// Only Karnataka farmer is notified, not Maharashtra farmer
		verify(notificationRepository, times(1)).save(any(Notification.class));

		when(schemeRepository.findManageableSchemesForTenant(eq(1L), any()))
				.thenReturn(new PageImpl<>(List.of(createScheme(55L, "Raitha Siri", "STATE", "Karnataka", "Seeds"))));
		assertEquals(1L, service.getSchemeCompletenessStats().totalSchemes());
	}

	@Test
	void mySchemeSyncMergesNonDestructivelyAndCreatesNewSchemes() {
		TenantContext.setTenantId(1L);
		MySchemeIntegrationAdapter adapter = org.mockito.Mockito.mock(MySchemeIntegrationAdapter.class);
		AppProperties props = new AppProperties();
		props.getStorage().setUploadDir(tempDir.toString());
		props.getStorage().setDocumentEncryptionKey("test-key-scheme-docs");
		GovernmentSchemeServiceImpl syncService = new GovernmentSchemeServiceImpl(
				schemeRepository,
				farmerProfileRepository,
				farmRepository,
				cropCycleRepository,
				applicationRepository,
				documentRepository,
				userRepository,
				notificationRepository,
				new SchemeEligibilityServiceImpl(),
				new SecureDocumentStorageService(props),
				new TenantIsolationGuard(),
				auditLogService,
				adapter
		);

		GovernmentScheme existingPmKisan = createScheme(1L, "PM-KISAN", "CENTRAL", null, "Income Support");
		existingPmKisan.setSchemeCode("PM_KISAN");
		existingPmKisan.setSummary("Curated PM-KISAN summary");

		when(adapter.isEnabled()).thenReturn(true);
		when(adapter.fetchAuthorizedAgricultureSchemes("Karnataka")).thenReturn(List.of(
				new ExternalSchemeSummary("PM_KISAN", "PM Kisan External", "MoA", "", "https://pmkisan.gov.in/"),
				new ExternalSchemeSummary("krishi-yantra", "Krishi Yantra Subsidy", "Karnataka Agri", "Karnataka", "https://raitamitra.karnataka.gov.in/")
		));
		when(schemeRepository.findBySchemeCodeIgnoreCase("PM_KISAN")).thenReturn(Optional.of(existingPmKisan));
		when(schemeRepository.findBySchemeCodeIgnoreCase("KRISHI_YANTRA")).thenReturn(Optional.empty());
		when(schemeRepository.save(any(GovernmentScheme.class))).thenAnswer(inv -> inv.getArgument(0));

		int synced = syncService.syncFromMyScheme("Karnataka", 30L);

		assertEquals(2, synced);
		assertEquals("Curated PM-KISAN summary", existingPmKisan.getSummary());
		verify(schemeRepository, times(2)).save(any(GovernmentScheme.class));
		verify(auditLogService).log(eq(1L), eq(30L), eq("ROLE_ADMIN"),
				eq("MYSCHEME_SYNC"), eq("GovernmentScheme"), eq("SYNC"), eq(null), any());
	}

	private GovernmentScheme createScheme(Long id, String title, String level, String state, String category) {
		GovernmentScheme s = new GovernmentScheme();
		s.setId(id);
		s.setTitleEn(title);
		s.setLevel(level);
		s.setStateName(state);
		s.setCategory(category);
		s.setDepartment("Department of Agriculture");
		s.setOfficialUrl("https://www.myscheme.gov.in/");
		s.setSchemeStatus("ACTIVE");
		s.setEligibilityVerified(true);
		s.setActive(true);
		return s;
	}

	private User createUser(Long id, Long tenantId) {
		User u = new User();
		u.setId(id);
		u.setTenantId(tenantId);
		u.setFullName("Farmer " + id);
		return u;
	}
}
