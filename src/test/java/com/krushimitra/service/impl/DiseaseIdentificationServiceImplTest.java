package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.krushimitra.config.AppProperties;
import com.krushimitra.dto.AiProviderSettingsRequest;
import com.krushimitra.dto.DiseaseCatalogRequest;
import com.krushimitra.dto.DiseaseDiagnosisCandidate;
import com.krushimitra.dto.DiseaseUploadRequest;
import com.krushimitra.dto.ExternalDiseaseAnalysisDto;
import com.krushimitra.entity.AiProviderConfig;
import com.krushimitra.entity.Crop;
import com.krushimitra.entity.DiseaseCatalogItem;
import com.krushimitra.entity.DiseaseRecord;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.exception.UnauthorizedAccessException;
import com.krushimitra.integration.DiseaseAiProviderAdapter;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.AiProviderConfigRepository;
import com.krushimitra.repository.CropRepository;
import com.krushimitra.repository.DiseaseCatalogRepository;
import com.krushimitra.repository.DiseaseRecordRepository;
import com.krushimitra.repository.FarmFieldRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.utils.SecureImageStorageService;

@ExtendWith(MockitoExtension.class)
class DiseaseIdentificationServiceImplTest {

	@TempDir
	Path tempDir;

	@Mock private DiseaseAiProviderAdapter mockAdapter;
	@Mock private DiseaseRecordRepository diseaseRecordRepository;
	@Mock private DiseaseCatalogRepository diseaseCatalogRepository;
	@Mock private AiProviderConfigRepository aiProviderConfigRepository;
	@Mock private UserRepository userRepository;
	@Mock private CropRepository cropRepository;
	@Mock private FarmRepository farmRepository;
	@Mock private FarmFieldRepository farmFieldRepository;
	@Mock private AuditLogService auditLogService;

	private AppProperties appProperties;
	private SecureImageStorageService imageStorageService;
	private DiseaseIdentificationServiceImpl service;

	@BeforeEach
	void setUp() {
		appProperties = new AppProperties();
		appProperties.getStorage().setUploadDir(tempDir.toString());
		appProperties.getIntegrations().setMaxDiseaseUploadsPerHour(5);
		imageStorageService = new SecureImageStorageService(appProperties);

		service = new DiseaseIdentificationServiceImpl(
				List.of(mockAdapter),
				diseaseRecordRepository,
				diseaseCatalogRepository,
				aiProviderConfigRepository,
				userRepository,
				cropRepository,
				farmRepository,
				farmFieldRepository,
				imageStorageService,
				new TenantIsolationGuard(),
				auditLogService,
				appProperties
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void fallsBackToPendingAdvisorReviewWhenAiIsDisabledWithoutFakingDiagnosis() throws Exception {
		TenantContext.setTenantId(1L);
		User farmer = createFarmer(10L, 1L);
		Crop crop = createCrop(3L, "Rice");

		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));
		when(diseaseRecordRepository.countByTenantIdAndFarmerIdAndCreatedAtAfter(eq(1L), eq(10L), any())).thenReturn(0L);
		when(cropRepository.findById(3L)).thenReturn(Optional.of(crop));
		when(aiProviderConfigRepository.findFirstByTenantIdOrderByIdDesc(1L)).thenReturn(Optional.empty());
		when(aiProviderConfigRepository.findFirstByTenantIdIsNullOrderByIdDesc()).thenReturn(Optional.empty());
		when(mockAdapter.isEnabled()).thenReturn(false);
		when(diseaseRecordRepository.save(any(DiseaseRecord.class))).thenAnswer(inv -> {
			DiseaseRecord r = inv.getArgument(0);
			r.setId(55L);
			return r;
		});

		DiseaseUploadRequest req = new DiseaseUploadRequest();
		req.setCropId(3L);
		req.setSymptomsNotes("Diamond spots on leaves");

		var result = service.submitForIdentification(10L, createValidJpegFile(), req);

		assertEquals("PENDING_ADVISOR_REVIEW", result.status());
		assertEquals("NONE", result.aiProvider());
		assertTrue(result.predictedCondition().contains("Unavailable"));
		assertTrue(result.advisorReviewRequested());
		assertTrue(result.expertConsultationRecommended());
		assertEquals("/farmer/disease-images/55", result.imageUrl());
		verify(auditLogService).log(eq(1L), eq(10L), eq("ROLE_FARMER"),
				eq("DISEASE_IMAGE_SUBMITTED"), eq("DiseaseRecord"), eq("55"), eq(null), any());
	}

	@Test
	void matchesCatalogGuidanceWhenAiIdentifiesConditionConfidently() throws Exception {
		TenantContext.setTenantId(1L);
		User farmer = createFarmer(10L, 1L);
		Crop crop = createCrop(3L, "Rice");

		AiProviderConfig cfg = new AiProviderConfig();
		cfg.setTenantId(1L);
		cfg.setProviderCode("KINDWISE_PLANT_ID");
		cfg.setIdentificationEnabled(true);
		cfg.setConfidenceThreshold(new BigDecimal("0.55"));

		DiseaseCatalogItem catalog = new DiseaseCatalogItem();
		catalog.setNameEn("Rice Blast");
		catalog.setNameKn("ಭತ್ತದ ಬೆಂಕಿ ರೋಗ");
		catalog.setSymptoms("Spindle-shaped necrotic spots.");
		catalog.setPreventiveMeasures("Avoid excess nitrogen.");
		catalog.setCropManagementGuidance("Maintain water level.");
		catalog.setTreatmentGuidance("Consult KVK before fungicide use.");
		catalog.setSafetyPrecautions("Wear gloves.");
		catalog.setReferenceSource("UAS Bengaluru");

		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));
		when(diseaseRecordRepository.countByTenantIdAndFarmerIdAndCreatedAtAfter(eq(1L), eq(10L), any())).thenReturn(0L);
		when(cropRepository.findById(3L)).thenReturn(Optional.of(crop));
		when(aiProviderConfigRepository.findFirstByTenantIdOrderByIdDesc(1L)).thenReturn(Optional.of(cfg));
		when(mockAdapter.getProviderCode()).thenReturn("KINDWISE_PLANT_ID");
		when(mockAdapter.isEnabled()).thenReturn(true);
		when(mockAdapter.analyze(any(), eq("image/jpeg"), eq("Rice"), any(), eq(new BigDecimal("0.55"))))
				.thenReturn(new ExternalDiseaseAnalysisDto(
						"KINDWISE_PLANT_ID", "v3-health", true, true, "Oryza sativa",
						new BigDecimal("18.00"),
						List.of(new DiseaseDiagnosisCandidate("Rice Blast", new BigDecimal("82.50"), "Fungal leaf spots", false)),
						false, "OK"
				));
		when(diseaseCatalogRepository.findFirstByNameEnContainingIgnoreCaseAndActiveTrue("Rice Blast"))
				.thenReturn(Optional.of(catalog));
		when(diseaseRecordRepository.save(any(DiseaseRecord.class))).thenAnswer(inv -> {
			DiseaseRecord r = inv.getArgument(0);
			r.setId(77L);
			return r;
		});

		DiseaseUploadRequest req = new DiseaseUploadRequest();
		req.setCropId(3L);

		var result = service.submitForIdentification(10L, createValidJpegFile(), req);

		assertEquals("ANALYZED", result.status());
		assertEquals("Rice Blast", result.predictedCondition());
		assertEquals("ಭತ್ತದ ಬೆಂಕಿ ರೋಗ", result.predictedConditionKn());
		assertEquals(new BigDecimal("82.50"), result.confidenceScore());
		assertEquals("UAS Bengaluru", result.referenceSource());
	}

	@Test
	void enforcesHourlyRateLimitAndPreventsFarmIdor() throws Exception {
		TenantContext.setTenantId(1L);
		User farmer = createFarmer(10L, 1L);
		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));
		when(diseaseRecordRepository.countByTenantIdAndFarmerIdAndCreatedAtAfter(eq(1L), eq(10L), any())).thenReturn(5L);

		assertThrows(BusinessValidationException.class,
				() -> service.submitForIdentification(10L, createValidJpegFile(), new DiseaseUploadRequest()));

		when(diseaseRecordRepository.countByTenantIdAndFarmerIdAndCreatedAtAfter(eq(1L), eq(10L), any())).thenReturn(0L);
		when(farmRepository.findByIdAndTenantIdAndFarmerId(999L, 1L, 10L)).thenReturn(Optional.empty());

		DiseaseUploadRequest req = new DiseaseUploadRequest();
		req.setFarmId(999L);
		assertThrows(ResourceNotFoundException.class,
				() -> service.submitForIdentification(10L, createValidJpegFile(), req));
	}

	@Test
	void restrictsPrivateImageLoadingToAuthorizedFarmerOrAdvisor() {
		TenantContext.setTenantId(1L);
		when(diseaseRecordRepository.findByIdAndTenantIdAndFarmerId(12L, 1L, 99L)).thenReturn(Optional.empty());
		assertThrows(ResourceNotFoundException.class, () -> service.loadAuthorizedImageForFarmer(99L, 12L));

		User assigned = new User();
		assigned.setId(20L);
		DiseaseRecord record = new DiseaseRecord();
		record.setId(12L);
		record.setTenantId(1L);
		record.setAssignedAdvisor(assigned);
		when(diseaseRecordRepository.findByIdAndTenantId(12L, 1L)).thenReturn(Optional.of(record));

		assertThrows(UnauthorizedAccessException.class, () -> service.loadAuthorizedImageForAdvisor(21L, 12L));
	}

	@Test
	void adminUpdatesAiConfigAndCreatesDiseaseCatalogEntryWithAuditLog() {
		TenantContext.setTenantId(1L);
		AiProviderSettingsRequest aiReq = new AiProviderSettingsRequest();
		aiReq.setProviderCode("HUGGINGFACE_VIT");
		aiReq.setIdentificationEnabled(true);
		aiReq.setConfidenceThreshold(new BigDecimal("0.60"));

		when(aiProviderConfigRepository.findFirstByTenantIdOrderByIdDesc(1L)).thenReturn(Optional.empty());
		when(aiProviderConfigRepository.save(any(AiProviderConfig.class))).thenAnswer(inv -> {
			AiProviderConfig c = inv.getArgument(0);
			c.setId(5L);
			return c;
		});

		var settings = service.updateAiProviderSettings(aiReq, 30L);
		assertNotNull(settings);
		verify(auditLogService).log(eq(1L), eq(30L), eq("ROLE_ADMIN"),
				eq("AI_PROVIDER_CONFIG_UPDATED"), eq("AiProviderConfig"), eq("5"), eq(null), any());

		DiseaseCatalogRequest catReq = new DiseaseCatalogRequest();
		catReq.setDiseaseCode("TOMATO_LATE_BLIGHT");
		catReq.setNameEn("Tomato Late Blight");
		catReq.setSymptoms("Water-soaked dark patches.");
		catReq.setPreventiveMeasures("Space plants for airflow.");
		catReq.setCropManagementGuidance("Remove infected leaves.");
		catReq.setTreatmentGuidance("Seek advisor confirmation.");
		catReq.setSafetyPrecautions("Wear gloves.");
		catReq.setReferenceSource("ICAR");

		when(diseaseCatalogRepository.findByDiseaseCodeIgnoreCase("TOMATO_LATE_BLIGHT")).thenReturn(Optional.empty());
		when(diseaseCatalogRepository.save(any(DiseaseCatalogItem.class))).thenAnswer(inv -> {
			DiseaseCatalogItem item = inv.getArgument(0);
			item.setId(8L);
			return item;
		});

		var dto = service.createDiseaseCatalogEntry(catReq, 30L);
		assertEquals("TOMATO_LATE_BLIGHT", dto.diseaseCode());
		verify(auditLogService).log(eq(1L), eq(30L), eq("ROLE_ADMIN"),
				eq("DISEASE_CATALOG_CREATED"), eq("DiseaseCatalogItem"), eq("8"), eq(null), any());
	}

	@Test
	void usesEnabledAdapterAutomaticallyWhenDbConfigIsDefaultNone() throws Exception {
		TenantContext.setTenantId(1L);
		User farmer = createFarmer(10L, 1L);
		Crop chilli = createCrop(9L, "Chilli (Dry & Green)");

		AiProviderConfig defaultNone = new AiProviderConfig();
		defaultNone.setProviderCode("NONE");
		defaultNone.setIdentificationEnabled(false);
		defaultNone.setConfidenceThreshold(new BigDecimal("0.55"));

		when(userRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(farmer));
		when(diseaseRecordRepository.countByTenantIdAndFarmerIdAndCreatedAtAfter(eq(1L), eq(10L), any())).thenReturn(0L);
		when(cropRepository.findById(9L)).thenReturn(Optional.of(chilli));
		when(aiProviderConfigRepository.findFirstByTenantIdOrderByIdDesc(1L)).thenReturn(Optional.of(defaultNone));
		when(mockAdapter.getProviderCode()).thenReturn("HUGGINGFACE_VIT");
		when(mockAdapter.isEnabled()).thenReturn(true);
		when(mockAdapter.analyze(any(), eq("image/jpeg"), eq("Chilli (Dry & Green)"), any(), eq(new BigDecimal("0.55"))))
				.thenReturn(new ExternalDiseaseAnalysisDto(
						"HUGGINGFACE_VIT", "crop_leaf_diseases_vit", true, true, "Chilli",
						new BigDecimal("10.00"),
						List.of(new DiseaseDiagnosisCandidate("Chilli Leaf Curl", new BigDecimal("88.00"), "", false)),
						false, "OK"
				));
		when(diseaseCatalogRepository.findFirstByNameEnContainingIgnoreCaseAndActiveTrue("Chilli Leaf Curl"))
				.thenReturn(Optional.empty());
		when(diseaseRecordRepository.save(any(DiseaseRecord.class))).thenAnswer(inv -> {
			DiseaseRecord r = inv.getArgument(0);
			r.setId(91L);
			return r;
		});

		DiseaseUploadRequest req = new DiseaseUploadRequest();
		req.setCropId(9L);
		var result = service.submitForIdentification(10L, createValidJpegFile(), req);

		assertEquals("ANALYZED", result.status());
		assertEquals("HUGGINGFACE_VIT", result.aiProvider());
		assertEquals("Chilli Leaf Curl", result.predictedCondition());
		assertTrue(service.getAiProviderSettings().identificationEnabled());
	}

	private User createFarmer(Long id, Long tenantId) {
		User u = new User();
		u.setId(id);
		u.setTenantId(tenantId);
		u.setFullName("Ramesh");
		return u;
	}

	private Crop createCrop(Long id, String nameEn) {
		Crop c = new Crop();
		c.setId(id);
		c.setNameEn(nameEn);
		return c;
	}

	private MockMultipartFile createValidJpegFile() throws Exception {
		BufferedImage image = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		g.setColor(Color.GREEN);
		g.fillRect(0, 0, 200, 200);
		g.dispose();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(image, "jpg", out);
		return new MockMultipartFile("image", "leaf.jpg", "image/jpeg", out.toByteArray());
	}
}
