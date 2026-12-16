package com.krushimitra.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;

class ProductionProfileConfigResolutionTest {

	@Configuration
	@EnableAutoConfiguration(exclude = {
			DataSourceAutoConfiguration.class,
			HibernateJpaAutoConfiguration.class,
			FlywayAutoConfiguration.class
	})
	static class MinimalPropertyConfig {
	}

	@Test
	void productionProfileResolvesAllRequiredEnvVarsAndHardeningDefaults() {
		Map<String, Object> envProps = Map.ofEntries(
				Map.entry("DB_HOST", "gateway01.ap-southeast-1.prod.aws.tidbcloud.com"),
				Map.entry("DB_PORT", "4000"),
				Map.entry("DB_NAME", "krushi_mitra"),
				Map.entry("DB_USERNAME", "tidb_prod_user"),
				Map.entry("DB_PASSWORD", "test-prod-db-password"),
				Map.entry("JWT_SECRET", "0123456789abcdef0123456789abcdef0123456789abcdef"),
				Map.entry("DOCUMENT_ENCRYPTION_KEY", "test-doc-encryption-key-0123456789abcdef"),
				Map.entry("ADMIN_BOOTSTRAP_USERNAME", "ops-admin@krushimitra.in"),
				Map.entry("ADMIN_BOOTSTRAP_PASSWORD", "StrongOpsPass!99"),
				Map.entry("APP_BASE_URL", "https://krushimitra.example.in")
		);

		try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(MinimalPropertyConfig.class)
				.web(WebApplicationType.NONE)
				.profiles("production")
				.properties(envProps)
				.run()) {
			var env = ctx.getEnvironment();

			String jdbcUrl = env.getProperty("spring.datasource.url");
			assertThat(jdbcUrl).startsWith("jdbc:mysql://gateway01.ap-southeast-1.prod.aws.tidbcloud.com:4000/krushi_mitra?");
			assertThat(jdbcUrl).contains("sslMode=VERIFY_IDENTITY");
			assertThat(jdbcUrl).contains("tlsVersions=TLSv1.2,TLSv1.3");
			assertThat(jdbcUrl).contains("allowPublicKeyRetrieval=false");

			assertEquals("tidb_prod_user", env.getProperty("spring.datasource.username"));
			assertEquals("test-prod-db-password", env.getProperty("spring.datasource.password"));
			assertEquals("validate", env.getProperty("spring.jpa.hibernate.ddl-auto"));
			assertEquals("false", env.getProperty("spring.jpa.open-in-view"));
			assertEquals("true", env.getProperty("spring.flyway.enabled"));
			assertEquals("true", env.getProperty("spring.flyway.validate-on-migrate"));
			assertEquals("127.0.0.1", env.getProperty("server.address"));
			assertEquals("true", env.getProperty("server.servlet.session.cookie.http-only"));
			assertEquals("true", env.getProperty("server.servlet.session.cookie.secure"));
			assertEquals("5", env.getProperty("spring.datasource.hikari.maximum-pool-size"));
			assertEquals("300000", env.getProperty("spring.datasource.hikari.max-lifetime"));
			assertEquals("health,info", env.getProperty("management.endpoints.web.exposure.include"));
			assertEquals("ops-admin@krushimitra.in", env.getProperty("krushimitra.security.admin-bootstrap-email"));
			assertEquals("StrongOpsPass!99", env.getProperty("krushimitra.security.admin-bootstrap-password"));
			assertEquals("https://krushimitra.example.in", env.getProperty("krushimitra.app.allowed-origins"));
		}
	}

	@Test
	void preservesExistingAdminBootstrapEmailWhenBothEmailAndUsernameAreProvided() {
		Map<String, Object> envProps = Map.ofEntries(
				Map.entry("DB_HOST", "db.internal"),
				Map.entry("DB_PORT", "3306"),
				Map.entry("DB_NAME", "krushi_mitra"),
				Map.entry("DB_USERNAME", "u"),
				Map.entry("DB_PASSWORD", "p"),
				Map.entry("JWT_SECRET", "0123456789abcdef0123456789abcdef"),
				Map.entry("DOCUMENT_ENCRYPTION_KEY", "doc-key-0123456789abcdef0123456789"),
				Map.entry("ADMIN_BOOTSTRAP_EMAIL", "primary-email@krushimitra.in"),
				Map.entry("ADMIN_BOOTSTRAP_USERNAME", "fallback-user@krushimitra.in"),
				Map.entry("ADMIN_BOOTSTRAP_PASSWORD", "Pass!1234"),
				Map.entry("APP_BASE_URL", "https://app.example.in")
		);

		try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(MinimalPropertyConfig.class)
				.web(WebApplicationType.NONE)
				.profiles("production")
				.properties(envProps)
				.run()) {
			assertEquals("primary-email@krushimitra.in",
					ctx.getEnvironment().getProperty("krushimitra.security.admin-bootstrap-email"));
		}
	}
}
