package com.krushimitra.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.DefaultResourceLoader;

class DevProfileConfigResolutionTest {

	@TempDir
	Path tempDir;

	@Configuration
	@EnableAutoConfiguration(exclude = {
			DataSourceAutoConfiguration.class,
			HibernateJpaAutoConfiguration.class,
			FlywayAutoConfiguration.class
	})
	static class MinimalPropertyConfig {
	}

	@Test
	void devProfileResolvesLocalOverrideFromClasspathWithoutOverridingConfigImport() throws Exception {
		Path localFile = tempDir.resolve("application-local.properties");
		Files.writeString(localFile, """
				DB_USERNAME=local_user
				DB_PASSWORD=local_pass
				ADMIN_BOOTSTRAP_EMAIL=local-admin@example.in
				ADMIN_BOOTSTRAP_PASSWORD=LocalAdminPass!1
				JWT_SECRET=0123456789abcdef0123456789abcdef
				""");

		try (URLClassLoader loader = new URLClassLoader(
				new URL[] { tempDir.toUri().toURL() },
				Thread.currentThread().getContextClassLoader());
				ConfigurableApplicationContext ctx = new SpringApplicationBuilder(MinimalPropertyConfig.class)
						.web(WebApplicationType.NONE)
						.resourceLoader(new DefaultResourceLoader(loader))
						.profiles("dev")
						.run()) {
			assertEquals("local_user", ctx.getEnvironment().getProperty("spring.datasource.username"));
			assertEquals("local_pass", ctx.getEnvironment().getProperty("spring.datasource.password"));
			assertEquals("local-admin@example.in",
					ctx.getEnvironment().getProperty("krushimitra.security.admin-bootstrap-email"));
			assertEquals("0123456789abcdef0123456789abcdef",
					ctx.getEnvironment().getProperty("krushimitra.security.jwt-secret"));
		}
	}

	@Test
	void directSpringDatasourcePasswordInLocalOverrideFile() throws Exception {
		Path localFile = tempDir.resolve("application-local.properties");
		Files.writeString(localFile, """
				spring.datasource.password=direct_local_pass
				""");

		try (URLClassLoader loader = new URLClassLoader(
				new URL[] { tempDir.toUri().toURL() },
				Thread.currentThread().getContextClassLoader());
				ConfigurableApplicationContext ctx = new SpringApplicationBuilder(MinimalPropertyConfig.class)
						.web(WebApplicationType.NONE)
						.resourceLoader(new DefaultResourceLoader(loader))
						.profiles("dev")
						.run()) {
			assertEquals("direct_local_pass", ctx.getEnvironment().getProperty("spring.datasource.password"));
		}
	}
}
