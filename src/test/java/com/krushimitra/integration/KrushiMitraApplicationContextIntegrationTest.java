package com.krushimitra.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.entity.Crop;
import com.krushimitra.entity.FarmerExpense;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.repository.CropRepository;
import com.krushimitra.repository.FarmerExpenseRepository;
import com.krushimitra.repository.RoleRepository;
import com.krushimitra.repository.TenantRepository;
import com.krushimitra.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
		"spring.datasource.url=jdbc:h2:mem:krushimitra_it;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=false",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.flyway.enabled=false",
		"krushimitra.security.admin-bootstrap-email=",
		"krushimitra.security.admin-bootstrap-password=",
		"krushimitra.security.jwt-secret=test-integration-jwt-secret-key-with-sufficient-length-256bits",
		"krushimitra.storage.document-encryption-key=test-integration-doc-encryption-key",
		"krushimitra.integrations.open-meteo-enabled=false",
		"krushimitra.integrations.market-sync-enabled=false"
})
@Transactional
class KrushiMitraApplicationContextIntegrationTest {

	@Autowired private MockMvc mockMvc;
	@Autowired private TenantRepository tenantRepository;
	@Autowired private RoleRepository roleRepository;
	@Autowired private UserRepository userRepository;
	@Autowired private CropRepository cropRepository;
	@Autowired private FarmerExpenseRepository farmerExpenseRepository;
	@Autowired private PasswordEncoder passwordEncoder;

	@Test
	void bootsFullApplicationContextPersistsRealJpaEntitiesAndServesOpenApi() throws Exception {
		Tenant tenant = tenantRepository.findByCodeIgnoreCase("DEFAULT_PLATFORM").orElseGet(() -> {
			Tenant t = new Tenant();
			t.setCode("DEFAULT_PLATFORM");
			t.setName("Krushi Mitra Platform");
			t.setStatus(TenantStatus.ACTIVE);
			return tenantRepository.save(t);
		});

		Role farmerRole = roleRepository.findByName(RoleName.ROLE_FARMER).orElseGet(() -> {
			Role r = new Role();
			r.setName(RoleName.ROLE_FARMER);
			return roleRepository.save(r);
		});

		User farmer = new User();
		farmer.setTenantId(tenant.getId());
		farmer.setFullName("Integration Farmer");
		farmer.setMobileNumber("+919876501234");
		farmer.setPasswordHash(passwordEncoder.encode("StrongPass@123"));
		farmer.setStatus(UserStatus.ACTIVE);
		farmer.setRoles(Set.of(farmerRole));
		farmer = userRepository.save(farmer);

		Crop crop = new Crop();
		crop.setNameEn("Ragi Test");
		crop.setCategory("Millet");
		crop.setSeason("Kharif");
		crop.setDurationDays(115);
		crop.setActive(true);
		cropRepository.save(crop);

		FarmerExpense expense = new FarmerExpense();
		expense.setTenantId(tenant.getId());
		expense.setFarmer(farmer);
		expense.setEntryType("EXPENSE");
		expense.setCategory("SEEDS");
		expense.setAmount(new BigDecimal("1250.00"));
		expense.setTransactionDate(LocalDate.now());
		farmerExpenseRepository.save(expense);

		assertThat(cropRepository.findAvailableCropsForTenant(tenant.getId())).isNotEmpty();
		assertThat(farmerExpenseRepository.findAllByTenantIdAndFarmerIdOrderByTransactionDateDesc(
				tenant.getId(), farmer.getId())).hasSize(1);

		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.openapi").value("3.0.3"))
				.andExpect(jsonPath("$.paths['/api/farmer/profile'].get").exists())
				.andExpect(jsonPath("$.paths['/api/farmer/crops/recommendations'].get").exists())
				.andExpect(jsonPath("$.paths['/api/farmer/finance/export.pdf'].get").exists());

		mockMvc.perform(post("/api/auth/login")
						.header("X-Tenant-Code", "UNKNOWN_TENANT_999")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"identifier\":\"9876501234\",\"password\":\"StrongPass@123\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.success").value(false));
	}
}
