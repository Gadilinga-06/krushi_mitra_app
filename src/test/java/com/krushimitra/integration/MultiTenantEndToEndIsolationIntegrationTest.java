package com.krushimitra.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Set;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.krushimitra.constants.ApprovalStatus;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.entity.AdvisorProfile;
import com.krushimitra.entity.DiseaseRecord;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmerExpense;
import com.krushimitra.entity.FarmerSchemeDocument;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.repository.AdvisorProfileRepository;
import com.krushimitra.repository.DiseaseRecordRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerExpenseRepository;
import com.krushimitra.repository.FarmerSchemeDocumentRepository;
import com.krushimitra.repository.RoleRepository;
import com.krushimitra.repository.TenantRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.security.JwtTokenProvider;
import com.krushimitra.utils.SecureDocumentStorageService;
import com.krushimitra.utils.SecureImageStorageService;

import jakarta.persistence.EntityManager;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
		"spring.datasource.url=jdbc:h2:mem:krushimitra_mt_it;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=false",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.flyway.enabled=false",
		"krushimitra.security.admin-bootstrap-email=",
		"krushimitra.security.admin-bootstrap-password=",
		"krushimitra.security.jwt-secret=multi-tenant-isolation-integration-test-jwt-secret-key-256bit",
		"krushimitra.storage.document-encryption-key=multi-tenant-isolation-test-doc-key",
		"krushimitra.integrations.open-meteo-enabled=false",
		"krushimitra.integrations.market-sync-enabled=false",
		"management.endpoints.web.exposure.include=health,info",
		"management.health.mail.enabled=false"
})
@Transactional
class MultiTenantEndToEndIsolationIntegrationTest {

	@org.junit.jupiter.api.io.TempDir
	static java.nio.file.Path tempUploadDir;

	@DynamicPropertySource
	static void overrideUploadDir(DynamicPropertyRegistry registry) {
		registry.add("krushimitra.storage.upload-dir", () -> tempUploadDir.toAbsolutePath().toString());
	}

	@Autowired private MockMvc mockMvc;
	@Autowired private TenantRepository tenantRepository;
	@Autowired private RoleRepository roleRepository;
	@Autowired private UserRepository userRepository;
	@Autowired private AdvisorProfileRepository advisorProfileRepository;
	@Autowired private FarmRepository farmRepository;
	@Autowired private FarmerExpenseRepository expenseRepository;
	@Autowired private FarmerSchemeDocumentRepository documentRepository;
	@Autowired private DiseaseRecordRepository diseaseRecordRepository;
	@Autowired private SecureDocumentStorageService documentStorageService;
	@Autowired private SecureImageStorageService imageStorageService;
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private JwtTokenProvider jwtTokenProvider;
	@Autowired private EntityManager entityManager;

	private Tenant tenant1;
	private Tenant tenant2;
	private User t1FarmerA;
	private User t1FarmerB;
	private User t2FarmerC;
	private User t1Advisor;
	private User t2Admin;
	private Farm t1FarmerAFarm;
	private FarmerExpense t1FarmerAExpense;
	private FarmerSchemeDocument t1FarmerADoc;
	private DiseaseRecord t2FarmerCDisease;

	@BeforeEach
	void setUp() throws Exception {
		tenant1 = tenantRepository.findByCodeIgnoreCase("DEFAULT_PLATFORM").orElseGet(() -> {
			Tenant t = new Tenant();
			t.setCode("DEFAULT_PLATFORM");
			t.setName("Default Platform");
			t.setStatus(TenantStatus.ACTIVE);
			return tenantRepository.save(t);
		});

		tenant2 = tenantRepository.findByCodeIgnoreCase("FPO_COOP").orElseGet(() -> {
			Tenant t = new Tenant();
			t.setCode("FPO_COOP");
			t.setName("FPO Cooperative");
			t.setStatus(TenantStatus.ACTIVE);
			return tenantRepository.save(t);
		});

		Role farmerRole = findOrCreateRole(RoleName.ROLE_FARMER);
		Role advisorRole = findOrCreateRole(RoleName.ROLE_ADVISOR);
		Role adminRole = findOrCreateRole(RoleName.ROLE_ADMIN);

		t1FarmerA = createUser(tenant1.getId(), "Farmer A", null, "+919800000001", farmerRole);
		t1FarmerB = createUser(tenant1.getId(), "Farmer B", null, "+919800000002", farmerRole);
		t2FarmerC = createUser(tenant2.getId(), "Farmer C", null, "+919800000003", farmerRole);
		t1Advisor = createUser(tenant1.getId(), "Advisor T1", "adv1@t1.in", null, advisorRole);
		t2Admin = createUser(tenant2.getId(), "Admin T2", "admin2@t2.in", null, adminRole);

		TenantContext.setTenantId(tenant1.getId());
		AdvisorProfile advProfile = new AdvisorProfile();
		advProfile.setTenantId(tenant1.getId());
		advProfile.setUser(t1Advisor);
		advProfile.setQualification("M.Sc Agriculture");
		advProfile.setSpecialization("Crop Protection");
		advProfile.setApprovalStatus(ApprovalStatus.APPROVED);
		advisorProfileRepository.save(advProfile);

		t1FarmerAFarm = new Farm();
		t1FarmerAFarm.setTenantId(tenant1.getId());
		t1FarmerAFarm.setFarmer(t1FarmerA);
		t1FarmerAFarm.setName("Farmer A Secret Farm");
		t1FarmerAFarm.setDistrict("Mandya");
		t1FarmerAFarm.setState("Karnataka");
		t1FarmerAFarm.setTotalAreaAcres(new BigDecimal("3.50"));
		t1FarmerAFarm = farmRepository.save(t1FarmerAFarm);

		byte[] samplePdf = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF".getBytes(StandardCharsets.UTF_8);
		MockMultipartFile receiptPart = new MockMultipartFile(
				"receipt", "receipt.pdf", "application/pdf", samplePdf);
		var storedReceipt = documentStorageService.validateEncryptAndStoreReceipt(
				receiptPart, tenant1.getId(), t1FarmerA.getId());

		t1FarmerAExpense = new FarmerExpense();
		t1FarmerAExpense.setTenantId(tenant1.getId());
		t1FarmerAExpense.setFarmer(t1FarmerA);
		t1FarmerAExpense.setFarm(t1FarmerAFarm);
		t1FarmerAExpense.setEntryType("EXPENSE");
		t1FarmerAExpense.setCategory("SEEDS");
		t1FarmerAExpense.setAmount(new BigDecimal("950.00"));
		t1FarmerAExpense.setTransactionDate(LocalDate.now());
		t1FarmerAExpense.setReceiptStorageKey(storedReceipt.storageKey());
		t1FarmerAExpense.setReceiptFilename("receipt.pdf");
		t1FarmerAExpense.setReceiptContentType("application/pdf");
		t1FarmerAExpense = expenseRepository.save(t1FarmerAExpense);

		MockMultipartFile schemeDocPart = new MockMultipartFile(
				"file", "rtc.pdf", "application/pdf", samplePdf);
		var storedDoc = documentStorageService.validateEncryptAndStore(
				schemeDocPart, tenant1.getId(), t1FarmerA.getId());

		t1FarmerADoc = new FarmerSchemeDocument();
		t1FarmerADoc.setTenantId(tenant1.getId());
		t1FarmerADoc.setFarmer(t1FarmerA);
		t1FarmerADoc.setDocumentType("LAND_RECORD");
		t1FarmerADoc.setDocumentLabel("RTC Document");
		t1FarmerADoc.setOriginalFilename("rtc.pdf");
		t1FarmerADoc.setContentType("application/pdf");
		t1FarmerADoc.setFileSizeBytes(storedDoc.fileSizeBytes());
		t1FarmerADoc.setStorageKey(storedDoc.storageKey());
		t1FarmerADoc.setEncrypted(true);
		t1FarmerADoc.setEncryptionIv(storedDoc.encryptionIvBase64());
		t1FarmerADoc = documentRepository.save(t1FarmerADoc);

		TenantContext.setTenantId(tenant2.getId());
		BufferedImage img = new BufferedImage(150, 150, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		ImageIO.write(img, "png", baos);
		MockMultipartFile leafImage = new MockMultipartFile(
				"image", "leaf.png", "image/png", baos.toByteArray());
		var storedImg = imageStorageService.validateAndStore(leafImage, tenant2.getId(), t2FarmerC.getId());

		t2FarmerCDisease = new DiseaseRecord();
		t2FarmerCDisease.setTenantId(tenant2.getId());
		t2FarmerCDisease.setFarmer(t2FarmerC);
		t2FarmerCDisease.setImagePath(storedImg.relativeKey());
		t2FarmerCDisease.setDisclaimerText("AI possibility only.");
		t2FarmerCDisease.setStatus("PENDING_ADVISOR_REVIEW");
		t2FarmerCDisease = diseaseRecordRepository.save(t2FarmerCDisease);

		TenantContext.clear();
		entityManager.flush();
		entityManager.clear();
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void healthEndpointsReturnUpAndDatabaseHealthDetails() throws Exception {
		mockMvc.perform(get("/api/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.status").value("UP"));

		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));
	}

	@Test
	void farmerCannotAccessAnotherFarmersFarmsFinancesReceiptsOrDocumentsWithinOrAcrossTenants() throws Exception {
		String farmerBJwt = jwtTokenProvider.generateToken(new CustomUserPrincipal(t1FarmerB, true));
		String farmerCJwt = jwtTokenProvider.generateToken(new CustomUserPrincipal(t2FarmerC, true));

		// Same-tenant cross-owner isolation (Farmer B -> Farmer A resources)
		mockMvc.perform(get("/api/farmer/farms/" + t1FarmerAFarm.getId())
				.header("Authorization", "Bearer " + farmerBJwt))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/farmer/finance/" + t1FarmerAExpense.getId())
				.header("Authorization", "Bearer " + farmerBJwt))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/farmer/finance/" + t1FarmerAExpense.getId() + "/receipt")
				.header("Authorization", "Bearer " + farmerBJwt))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/farmer/schemes/documents/" + t1FarmerADoc.getId() + "/download")
				.header("Authorization", "Bearer " + farmerBJwt))
				.andExpect(status().isNotFound());

		// Cross-tenant isolation + spoofed X-Tenant-Code header (Farmer C in Tenant 2 -> Tenant 1 resources)
		mockMvc.perform(get("/api/farmer/farms/" + t1FarmerAFarm.getId())
				.header("Authorization", "Bearer " + farmerCJwt)
				.header("X-Tenant-Code", "DEFAULT_PLATFORM"))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/farmer/schemes/documents/" + t1FarmerADoc.getId() + "/download")
				.header("Authorization", "Bearer " + farmerCJwt)
				.header("X-Tenant-Code", "DEFAULT_PLATFORM")
				.param("tenantCode", "DEFAULT_PLATFORM"))
				.andExpect(status().isNotFound());

		// Owner Farmer A CAN access own encrypted document & receipt even if client sends X-Tenant-Code=FPO_COOP
		String farmerAJwt = jwtTokenProvider.generateToken(new CustomUserPrincipal(t1FarmerA, true));
		mockMvc.perform(get("/api/farmer/schemes/documents/" + t1FarmerADoc.getId() + "/download")
				.header("Authorization", "Bearer " + farmerAJwt)
				.header("X-Tenant-Code", "FPO_COOP"))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.APPLICATION_PDF));

		mockMvc.perform(get("/api/farmer/finance/" + t1FarmerAExpense.getId() + "/receipt")
				.header("Authorization", "Bearer " + farmerAJwt))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.APPLICATION_PDF));
	}

	@Test
	void advisorAndTenantAdminCannotCrossTenantBoundaries() throws Exception {
		String advisorT1Jwt = jwtTokenProvider.generateToken(new CustomUserPrincipal(t1Advisor, true));
		String adminT2Jwt = jwtTokenProvider.generateToken(new CustomUserPrincipal(t2Admin, true));

		// Tenant 1 advisor cannot view Tenant 2 farmer's disease image even with spoofed header
		mockMvc.perform(get("/api/advisor/disease-images/" + t2FarmerCDisease.getId())
				.header("Authorization", "Bearer " + advisorT1Jwt)
				.header("X-Tenant-Code", "FPO_COOP"))
				.andExpect(status().isNotFound());

		// Tenant 2 admin cannot suspend Tenant 1
		mockMvc.perform(post("/api/admin/tenants/" + tenant1.getId() + "/status")
				.header("Authorization", "Bearer " + adminT2Jwt)
				.header("X-Tenant-Code", "DEFAULT_PLATFORM")
				.param("status", "SUSPENDED"))
				.andExpect(status().isForbidden());

		// Tenant 2 admin cannot read Tenant 1 farmer's user status
		mockMvc.perform(post("/api/admin/users/" + t1FarmerA.getId() + "/status")
				.header("Authorization", "Bearer " + adminT2Jwt)
				.param("status", "SUSPENDED"))
				.andExpect(status().isNotFound());
	}

	@Test
	void authenticationWithValidAndInvalidCredentialsWorksAndEnforcesPortalTenantBinding() throws Exception {
		// Tenant 2 admin cannot authenticate under DEFAULT_PLATFORM
		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"admin2@t2.in\",\"password\":\"StrongPass@123\",\"loginRole\":\"ADMIN\"}"))
				.andExpect(status().isUnauthorized());

		// Valid login for Tenant 2 Admin with tenantCode=FPO_COOP issues JWT bound to Tenant 2
		mockMvc.perform(post("/api/auth/login")
				.header("X-Tenant-Code", "FPO_COOP")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"admin2@t2.in\",\"password\":\"StrongPass@123\",\"tenantCode\":\"FPO_COOP\",\"loginRole\":\"ADMIN\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.user.tenantId").value(tenant2.getId()))
				.andExpect(jsonPath("$.data.accessToken").isNotEmpty());

		// Wrong password returns uniform 401
		mockMvc.perform(post("/api/auth/login")
				.header("X-Tenant-Code", "FPO_COOP")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"admin2@t2.in\",\"password\":\"WrongPassword!1\",\"tenantCode\":\"FPO_COOP\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value(containsString("Invalid credentials")));

		entityManager.flush();
		entityManager.clear();

		// Farmer cannot upload non-PDF/image payload via multipart
		String farmerAJwt = jwtTokenProvider.generateToken(new CustomUserPrincipal(t1FarmerA, true));
		MockMultipartFile fakeExe = new MockMultipartFile(
				"file", "payload.pdf", "application/pdf", "MZ-not-a-pdf-payload".getBytes(StandardCharsets.UTF_8));
		mockMvc.perform(multipart("/api/farmer/schemes/documents")
				.file(fakeExe)
				.param("documentType", "LAND_RECORD")
				.header("Authorization", "Bearer " + farmerAJwt))
				.andExpect(status().isBadRequest());

		assertThat(TenantContext.getTenantId()).isNull();
	}

	private Role findOrCreateRole(RoleName roleName) {
		return roleRepository.findByName(roleName).orElseGet(() -> {
			Role r = new Role();
			r.setName(roleName);
			return roleRepository.save(r);
		});
	}

	private User createUser(Long tenantId, String name, String email, String mobile, Role role) {
		TenantContext.setTenantId(tenantId);
		try {
			User u = new User();
			u.setTenantId(tenantId);
			u.setFullName(name);
			u.setEmail(email);
			u.setMobileNumber(mobile);
			u.setPasswordHash(passwordEncoder.encode("StrongPass@123"));
			u.setStatus(UserStatus.ACTIVE);
			u.setEmailVerified(true);
			u.setMobileVerified(true);
			u.setRoles(Set.of(role));
			return userRepository.save(u);
		} finally {
			TenantContext.clear();
		}
	}
}
