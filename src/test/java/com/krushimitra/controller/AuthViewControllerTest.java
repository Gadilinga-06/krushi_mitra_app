package com.krushimitra.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.exception.GlobalExceptionHandler;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.security.AuthenticatedTenantSyncFilter;
import com.krushimitra.security.CustomUserDetailsService;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.security.JwtAuthenticationFilter;
import com.krushimitra.security.JwtTokenProvider;
import com.krushimitra.security.RoleBasedAuthSuccessHandler;
import com.krushimitra.security.SecurityConfig;
import com.krushimitra.security.TenantContextFilter;
import com.krushimitra.service.AuthService;
import com.krushimitra.service.TenantSubscriptionService;

import jakarta.servlet.http.Cookie;

@WebMvcTest(AuthViewController.class)
@Import({
		SecurityConfig.class,
		JwtTokenProvider.class,
		JwtAuthenticationFilter.class,
		AuthenticatedTenantSyncFilter.class,
		RoleBasedAuthSuccessHandler.class,
		TenantContextFilter.class,
		GlobalExceptionHandler.class
})
@EnableConfigurationProperties(AppProperties.class)
class AuthViewControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@MockitoBean
	private AuthService authService;

	@MockitoBean
	private TenantResolverService tenantResolverService;

	@MockitoBean
	private CustomUserDetailsService customUserDetailsService;

	@MockitoBean
	private TenantSubscriptionService tenantSubscriptionService;

	@BeforeEach
	void setUp() {
		Tenant defaultTenant = new Tenant();
		defaultTenant.setId(1L);
		defaultTenant.setCode("DEFAULT_PLATFORM");
		defaultTenant.setStatus(TenantStatus.ACTIVE);
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(any())).thenReturn(defaultTenant);
	}

	@Test
	void loginPageRendersCinematicVideoPosterThreeRoleCardsAndNoOtpOrFourthTab() throws Exception {
		mockMvc.perform(get("/auth/login"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("name=\"_csrf\"")))
				.andExpect(content().string(containsString("KRUSHI MITRA")))
				.andExpect(content().string(containsString("Smart Agriculture. Better Decisions. Stronger Farmers.")))
				.andExpect(content().string(containsString("Your trusted digital companion for smarter farming.")))
				.andExpect(content().string(containsString("id=\"kmBgVideo\"")))
				.andExpect(content().string(containsString("autoplay")))
				.andExpect(content().string(containsString("muted")))
				.andExpect(content().string(containsString("loop")))
				.andExpect(content().string(containsString("playsinline")))
				.andExpect(content().string(containsString("/videos/farm-background.mp4")))
				.andExpect(content().string(containsString("/images/login-farm-sunrise.jpg")))
				.andExpect(content().string(containsString("km-video-poster")))
				.andExpect(content().string(containsString("id=\"tab-farmer\"")))
				.andExpect(content().string(containsString("id=\"tab-advisor\"")))
				.andExpect(content().string(containsString("id=\"tab-admin\"")))
				.andExpect(content().string(containsString("value=\"FARMER\"")))
				.andExpect(content().string(containsString("value=\"ADVISOR\"")))
				.andExpect(content().string(containsString("value=\"ADMIN\"")))
				.andExpect(content().string(not(containsString("data-role=\"other\""))))
				.andExpect(content().string(not(containsString("optionalOtpDrawer"))))
				.andExpect(content().string(not(containsString("send-otp"))))
				.andExpect(content().string(not(containsString("verify-otp"))))
				.andExpect(content().string(not(containsString("toggleMotionBtn"))))
				.andExpect(content().string(not(containsString("admin@krushimitra.local"))));

		// Verify other auth pages render cleanly and legacy role=other clamps to 3-role model
		mockMvc.perform(get("/auth/login").param("role", "other"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("data-initial-role=\"farmer\"")));
		mockMvc.perform(get("/auth/login").param("lang", "kn"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("ಕೃಷಿ ಮಿತ್ರ")));
		mockMvc.perform(get("/auth/register/farmer")).andExpect(status().isOk())
				.andExpect(content().string(containsString("acceptTerms")));
		mockMvc.perform(get("/auth/register/advisor")).andExpect(status().isOk());
		mockMvc.perform(get("/auth/forgot-password")).andExpect(status().isOk());
		mockMvc.perform(get("/auth/reset-password").param("token", "sample")).andExpect(status().isOk());
		mockMvc.perform(get("/auth/register/tenant")).andExpect(status().isOk());
	}

	@Test
	void farmerRegistrationValidatesStrongPasswordAndTermsAndRedirectsCleanly() throws Exception {
		CsrfPair csrf = fetchCsrfPair("/auth/register/farmer");

		// Weak password & missing terms must remain on form (no redirect)
		mockMvc.perform(post("/auth/register/farmer")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("fullName", "Ramesh Gowda")
				.param("mobileNumber", "9876543210")
				.param("password", "weak")
				.param("confirmPassword", "weak")
				.param("district", "Mandya")
				.param("state", "Karnataka"))
				.andExpect(status().isOk());

		// Valid strong password + accepted terms redirects cleanly to Farmer login card
		mockMvc.perform(post("/auth/register/farmer")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("fullName", "Ramesh Gowda")
				.param("mobileNumber", "9876543210")
				.param("email", "ramesh@agri.in")
				.param("password", "Farmer@123")
				.param("confirmPassword", "Farmer@123")
				.param("district", "Mandya")
				.param("state", "Karnataka")
				.param("acceptTerms", "true"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login?role=farmer"));
	}

	@Test
	void farmerMobilePasswordLoginWorksAndBlocksWrongCredentialsOrNonFarmerAccounts() throws Exception {
		CustomUserPrincipal farmerPrincipal = buildPrincipal(
				10L, "Ramesh", null, "+919876543210", "Farmer@123", RoleName.ROLE_FARMER, true, true);
		CustomUserPrincipal advisorPrincipal = buildPrincipal(
				20L, "Dr. Kavitha", "kavitha@agri.in", "+919876500001", "Advisor@123", RoleName.ROLE_ADVISOR, true, true);
		CustomUserPrincipal adminPrincipal = buildPrincipal(
				1L, "Platform Admin", "admin@krushimitra.org", null, "Admin@1234", RoleName.ROLE_ADMIN, true, true);

		when(customUserDetailsService.loadUserByUsername("9876543210")).thenReturn(farmerPrincipal);
		when(customUserDetailsService.loadUserByUsername("9876500001")).thenReturn(advisorPrincipal);
		when(customUserDetailsService.loadUserByUsername("admin@krushimitra.org")).thenReturn(adminPrincipal);

		CsrfPair csrf = fetchCsrfPair("/auth/login");

		// Valid farmer mobile + password succeeds
		mockMvc.perform(post("/auth/login")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("loginRole", "FARMER")
				.param("email", "9876543210")
				.param("password", "Farmer@123"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/farmer/dashboard"));

		// Wrong farmer password fails back to farmer card
		mockMvc.perform(post("/auth/login")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("loginRole", "FARMER")
				.param("email", "9876543210")
				.param("password", "WrongPassword@1"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login?role=farmer&error=true"));

		// Advisor cannot authenticate through the Farmer login form even with right password
		mockMvc.perform(post("/auth/login")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("loginRole", "FARMER")
				.param("email", "9876500001")
				.param("password", "Advisor@123"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login?role=farmer&error=true"));

		// Admin cannot authenticate through the Farmer login form
		mockMvc.perform(post("/auth/login")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("loginRole", "FARMER")
				.param("email", "admin@krushimitra.org")
				.param("password", "Admin@1234"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login?role=farmer&error=true"));
	}

	@Test
	void advisorLoginPermitsOnlyVerifiedApprovedAdvisorsAndBlocksWrongPortalRoles() throws Exception {
		CustomUserPrincipal approvedAdvisor = buildPrincipal(
				21L, "Dr. Kavitha", "kavitha@agri.in", null, "Advisor@123", RoleName.ROLE_ADVISOR, true, true);
		CustomUserPrincipal unapprovedAdvisor = buildPrincipal(
				22L, "Dr. Pending", "pending@agri.in", null, "Advisor@123", RoleName.ROLE_ADVISOR, true, false);
		CustomUserPrincipal farmerWithEmail = buildPrincipal(
				11L, "Ramesh", "ramesh@agri.in", "+919876543211", "Farmer@123", RoleName.ROLE_FARMER, true, true);

		when(customUserDetailsService.loadUserByUsername("kavitha@agri.in")).thenReturn(approvedAdvisor);
		when(customUserDetailsService.loadUserByUsername("pending@agri.in")).thenReturn(unapprovedAdvisor);
		when(customUserDetailsService.loadUserByUsername("ramesh@agri.in")).thenReturn(farmerWithEmail);

		CsrfPair csrf = fetchCsrfPair("/auth/login?role=advisor");

		// Approved advisor signs in cleanly
		mockMvc.perform(post("/auth/login")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("loginRole", "ADVISOR")
				.param("email", "kavitha@agri.in")
				.param("password", "Advisor@123"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/advisor/dashboard"));

		// Unapproved advisor is blocked
		mockMvc.perform(post("/auth/login")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("loginRole", "ADVISOR")
				.param("email", "pending@agri.in")
				.param("password", "Advisor@123"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login?role=advisor&error=true"));

		// Farmer cannot escalate or sign in via Advisor card
		mockMvc.perform(post("/auth/login")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("loginRole", "ADVISOR")
				.param("email", "ramesh@agri.in")
				.param("password", "Farmer@123"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login?role=advisor&error=true"));
	}

	@Test
	void adminLoginEnforcesRoleRejectsTamperedRoleAndBlocksPublicAdminSignup() throws Exception {
		CustomUserPrincipal adminPrincipal = buildPrincipal(
				1L, "Platform Admin", "admin@krushimitra.org", null, "Admin@1234", RoleName.ROLE_ADMIN, true, true);
		CustomUserPrincipal farmerPrincipal = buildPrincipal(
				12L, "Farmer", "farmer@agri.in", "+919876543212", "Farmer@123", RoleName.ROLE_FARMER, true, true);

		when(customUserDetailsService.loadUserByUsername("admin@krushimitra.org")).thenReturn(adminPrincipal);
		when(customUserDetailsService.loadUserByUsername("farmer@agri.in")).thenReturn(farmerPrincipal);

		CsrfPair csrf = fetchCsrfPair("/auth/login?role=admin");

		mockMvc.perform(post("/auth/login")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("loginRole", "ADMIN")
				.param("email", "admin@krushimitra.org")
				.param("password", "Admin@1234"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/dashboard"));

		// Farmer cannot sign in on Admin form
		mockMvc.perform(post("/auth/login")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("loginRole", "ADMIN")
				.param("email", "farmer@agri.in")
				.param("password", "Farmer@123"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login?role=admin&error=true"));

		// Tampered browser loginRole value cannot authenticate or bypass
		mockMvc.perform(post("/auth/login")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("loginRole", "SUPERUSER")
				.param("email", "admin@krushimitra.org")
				.param("password", "Admin@1234"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login?role=farmer&error=true"));

		// Public admin registration route does not exist
		mockMvc.perform(get("/auth/register/admin")).andExpect(status().isNotFound());
		mockMvc.perform(post("/auth/register/admin")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token()))
				.andExpect(status().isNotFound());
	}

	@Test
	void obsoleteFarmerOtpRoutesReturn404AndLogoutInvalidatesSession() throws Exception {
		CsrfPair csrf = fetchCsrfPair("/auth/login");

		mockMvc.perform(post("/auth/farmer/send-otp")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("mobileNumber", "9876543210"))
				.andExpect(status().isNotFound());

		mockMvc.perform(post("/auth/farmer/verify-otp")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("mobileNumber", "9876543210")
				.param("otp", "123456"))
				.andExpect(status().isNotFound());

		CustomUserPrincipal farmerPrincipal = buildPrincipal(
				10L, "Ramesh", null, "+919876543210", "Farmer@123", RoleName.ROLE_FARMER, true, true);
		when(customUserDetailsService.loadUserByUsername("9876543210")).thenReturn(farmerPrincipal);

		MvcResult loginResult = mockMvc.perform(post("/auth/login")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("loginRole", "FARMER")
				.param("email", "9876543210")
				.param("password", "Farmer@123"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/farmer/dashboard"))
				.andReturn();

		MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
		Assertions.assertNotNull(session);

		mockMvc.perform(post("/auth/logout")
				.session(session)
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login?logout=true"))
				.andExpect(cookie().maxAge("JSESSIONID", 0));

		Assertions.assertTrue(session.isInvalid());
	}

	@Test
	void tenantRegistrationRedirectsToAdminCardAndStaleCsrfRedirectsSafely() throws Exception {
		var sampleUsage = new com.krushimitra.dto.TenantUsageDto(
				2L, "MANDYA_FPO", "Mandya FPO", "FPO", "info@mandyafpo.in", "9876543210",
				"Karnataka", "Mandya", "ACTIVE", 10L, 2L, "FPO_STANDARD", "FPO Standard",
				"TRIAL", "MONTHLY", java.time.LocalDate.now(), java.time.LocalDate.now().plusDays(14),
				false, 0, 1000, 0, 25, 0, 15, 0, 50, true, "kn", true, true, "");
		when(tenantSubscriptionService.onboardTenantOrganization(any())).thenReturn(sampleUsage);

		CsrfPair csrf = fetchCsrfPair("/auth/register/tenant");

		mockMvc.perform(post("/auth/register/tenant")
				.cookie(csrf.cookie())
				.param("_csrf", csrf.token())
				.param("code", "MANDYA_FPO")
				.param("name", "Mandya FPO")
				.param("organizationType", "FPO")
				.param("contactEmail", "info@mandyafpo.in")
				.param("state", "Karnataka")
				.param("adminFullName", "Suresh Kumar")
				.param("adminEmail", "lead@mandyafpo.in")
				.param("adminPassword", "Strong@123")
				.param("confirmPassword", "Strong@123"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login?role=admin"));

		mockMvc.perform(post("/auth/register/farmer")
				.param("fullName", "Ramesh Gowda"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/register/farmer?sessionExpired=true"));

		mockMvc.perform(post("/auth/register/tenant")
				.param("code", "MANDYA_FPO"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/register/tenant?sessionExpired=true"));
	}

	private CsrfPair fetchCsrfPair(String url) throws Exception {
		MvcResult getResult = mockMvc.perform(get(url))
				.andExpect(status().isOk())
				.andReturn();
		String html = getResult.getResponse().getContentAsString();
		Matcher matcher = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(html);
		Assertions.assertTrue(matcher.find(), "Expected _csrf input in page HTML for " + url);
		Cookie xsrfCookie = extractXsrfCookie(getResult.getResponse());
		Assertions.assertNotNull(xsrfCookie, "Expected XSRF-TOKEN cookie for " + url);
		return new CsrfPair(matcher.group(1), xsrfCookie);
	}

	private record CsrfPair(String token, Cookie cookie) {
	}

	private CustomUserPrincipal buildPrincipal(
			Long id,
			String name,
			String email,
			String mobile,
			String rawPassword,
			RoleName roleName,
			boolean emailVerified,
			boolean advisorApproved) {
		User user = new User();
		user.setId(id);
		user.setTenantId(1L);
		user.setFullName(name);
		user.setEmail(email);
		user.setMobileNumber(mobile);
		user.setPasswordHash(passwordEncoder.encode(rawPassword));
		user.setEmailVerified(emailVerified);
		user.setStatus(emailVerified ? UserStatus.ACTIVE : UserStatus.PENDING_VERIFICATION);
		Role role = new Role();
		role.setName(roleName);
		user.setRoles(Set.of(role));
		return new CustomUserPrincipal(user, advisorApproved);
	}

	private Cookie extractXsrfCookie(org.springframework.mock.web.MockHttpServletResponse response) {
		Cookie direct = response.getCookie("XSRF-TOKEN");
		if (direct != null) {
			return direct;
		}
		for (String header : response.getHeaders("Set-Cookie")) {
			if (header.startsWith("XSRF-TOKEN=")) {
				String value = header.substring("XSRF-TOKEN=".length()).split(";", 2)[0];
				if (!value.isEmpty()) {
					return new Cookie("XSRF-TOKEN", value);
				}
			}
		}
		return null;
	}
}
