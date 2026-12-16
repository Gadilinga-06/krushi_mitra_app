package com.krushimitra.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.controller.FinanceApiController;
import com.krushimitra.controller.FinanceController;
import com.krushimitra.controller.NotificationApiController;
import com.krushimitra.controller.NotificationCenterController;
import com.krushimitra.dto.FinanceDashboardDto;
import com.krushimitra.dto.FinanceTransactionDto;
import com.krushimitra.dto.MarketPriceFilterOptionsDto;
import com.krushimitra.dto.NotificationPreferenceDto;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.service.CropManagementService;
import com.krushimitra.service.FarmManagementService;
import com.krushimitra.service.FinancialManagementService;
import com.krushimitra.service.FinancialManagementService.AuthorizedReceipt;
import com.krushimitra.service.MarketPriceIntegrationService;
import com.krushimitra.service.NotificationCenterService;

@WebMvcTest(controllers = {
		FinanceController.class,
		FinanceApiController.class,
		NotificationCenterController.class,
		NotificationApiController.class
})
@Import({
		SecurityConfig.class,
		JwtTokenProvider.class,
		JwtAuthenticationFilter.class,
		AuthenticatedTenantSyncFilter.class,
		RoleBasedAuthSuccessHandler.class,
		TenantContextFilter.class
})
@EnableConfigurationProperties(AppProperties.class)
class Phase9FinanceAndNotificationSecurityWebTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean private TenantResolverService tenantResolverService;
	@MockitoBean private CustomUserDetailsService customUserDetailsService;
	@MockitoBean private FinancialManagementService financialService;
	@MockitoBean private FarmManagementService farmService;
	@MockitoBean private CropManagementService cropService;
	@MockitoBean private NotificationCenterService notificationCenterService;
	@MockitoBean private MarketPriceIntegrationService marketPriceService;

	private CustomUserPrincipal farmerPrincipal;
	private CustomUserPrincipal advisorPrincipal;
	private CustomUserPrincipal adminPrincipal;

	@BeforeEach
	void setUp() {
		Tenant tenant = new Tenant();
		tenant.setId(1L);
		tenant.setCode("DEFAULT_PLATFORM");
		tenant.setStatus(TenantStatus.ACTIVE);
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(any())).thenReturn(tenant);
		when(tenantResolverService.resolveActiveTenantById(1L)).thenReturn(tenant);

		when(financialService.getFinancialDashboard(anyLong(), any(), any(), any(), any(), any(), any(), any(), any()))
				.thenReturn(new FinanceDashboardDto(
						"THIS_YEAR", LocalDate.now().withDayOfYear(1), LocalDate.now(),
						BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
						null, BigDecimal.ZERO, null, BigDecimal.ZERO, null, BigDecimal.ZERO,
						List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of()));
		when(farmService.getFarmerFarms(anyLong(), any(Boolean.class))).thenReturn(List.of());
		when(cropService.getCropCyclesForFarmer(anyLong())).thenReturn(List.of());

		when(notificationCenterService.getNotifications(anyLong(), any(), any(), any(), any(), anyInt(), anyInt()))
				.thenReturn(Page.empty());
		when(notificationCenterService.getUnreadCount(anyLong())).thenReturn(0L);
		when(notificationCenterService.getPreferences(anyLong())).thenReturn(
				new NotificationPreferenceDto(true, true, true, true, true, true, false, false, "kn", false, 22, 6, "IMMEDIATE"));
		when(notificationCenterService.getPriceAlerts(anyLong())).thenReturn(List.of());
		when(marketPriceService.getFilterOptions(any(), any()))
				.thenReturn(new MarketPriceFilterOptionsDto(List.of(), List.of(), List.of(), List.of()));

		farmerPrincipal = createPrincipal(10L, 1L, "Ramesh", RoleName.ROLE_FARMER);
		advisorPrincipal = createPrincipal(20L, 1L, "Dr. Kavitha", RoleName.ROLE_ADVISOR);
		adminPrincipal = createPrincipal(30L, 1L, "Admin", RoleName.ROLE_ADMIN);
	}

	@Test
	void blocksUnauthenticatedAndNonFarmerAccessToPrivateFinanceAndNotifications() throws Exception {
		mockMvc.perform(get("/farmer/finance"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login"));

		mockMvc.perform(get("/api/farmer/finance/dashboard"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/farmer/finance").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/farmer/finance/export.csv").with(user(adminPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/farmer/notifications").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/farmer/finance/dashboard").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/farmer/finance/5/receipt").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());
	}

	@Test
	void authenticatedFarmerViewsPagesDownloadsCsvReceiptAndRequiresCsrf() throws Exception {
		when(financialService.exportTransactionsCsv(anyLong(), any(), any(), any(), any(), any(), any(), any(), any()))
				.thenReturn("Date,Type,Category,Amount(INR)\n");
		when(financialService.exportTransactionsPdf(anyLong(), any(), any(), any(), any(), any(), any(), any(), any()))
				.thenReturn("%PDF-1.4\n%%EOF\n".getBytes());
		when(financialService.loadAuthorizedReceipt(10L, 5L))
				.thenReturn(new AuthorizedReceipt(new byte[] { 37, 80, 68, 70 }, "application/pdf", "bill.pdf"));
		when(financialService.createTransaction(anyLong(), any(), any())).thenReturn(
				new FinanceTransactionDto(1L, "EXPENSE", "SEEDS", new BigDecimal("500"),
						LocalDate.now(), null, null, null, null, null, null, "Seeds", "CASH",
						null, null, null, null, false, null));

		mockMvc.perform(get("/farmer/finance").with(user(farmerPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(get("/farmer/notifications").with(user(farmerPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(get("/farmer/notifications/preferences").with(user(farmerPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(get("/farmer/finance/export.csv").with(user(farmerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store, private"));

		mockMvc.perform(get("/farmer/finance/export.pdf").with(user(farmerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store, private"))
				.andExpect(header().string("X-Content-Type-Options", "nosniff"));

		mockMvc.perform(get("/api/farmer/finance/export.pdf").with(user(farmerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store, private"));

		mockMvc.perform(get("/farmer/finance/5/receipt").with(user(farmerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store, private"))
				.andExpect(header().string("X-Content-Type-Options", "nosniff"));

		mockMvc.perform(post("/farmer/finance/entries")
						.param("entryType", "EXPENSE")
						.param("category", "SEEDS")
						.param("amount", "500")
						.param("transactionDate", LocalDate.now().toString())
						.with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/farmer/finance/entries")
						.param("entryType", "EXPENSE")
						.param("category", "SEEDS")
						.param("amount", "500")
						.param("transactionDate", LocalDate.now().toString())
						.with(user(farmerPrincipal))
						.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/farmer/finance"));
	}

	private CustomUserPrincipal createPrincipal(Long id, Long tenantId, String name, RoleName roleName) {
		User user = new User();
		user.setId(id);
		user.setTenantId(tenantId);
		user.setFullName(name);
		user.setStatus(UserStatus.ACTIVE);
		Role role = new Role();
		role.setName(roleName);
		user.setRoles(Set.of(role));
		return new CustomUserPrincipal(user, true);
	}
}
