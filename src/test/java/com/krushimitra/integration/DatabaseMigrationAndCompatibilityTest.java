package com.krushimitra.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

class DatabaseMigrationAndCompatibilityTest {

	private static final Pattern VERSION_PATTERN = Pattern.compile("^V(\\d+)__.*\\.sql$");

	@Test
	void flywayMigrationsV1ThroughV11ExistSequentiallyAndContainNoDestructiveOperations() throws Exception {
		var resolver = new PathMatchingResourcePatternResolver();
		Resource[] resources = resolver.getResources("classpath:db/migration/V*.sql");

		assertThat(resources).hasSizeGreaterThanOrEqualTo(11);

		List<Integer> versions = java.util.Arrays.stream(resources)
				.map(Resource::getFilename)
				.map(name -> {
					Matcher m = VERSION_PATTERN.matcher(name == null ? "" : name);
					assertThat(m.matches()).as("Valid Flyway filename: " + name).isTrue();
					return Integer.parseInt(m.group(1));
				})
				.sorted()
				.toList();

		for (int v = 1; v <= 11; v++) {
			assertThat(versions).contains(v);
		}

		for (Resource resource : resources) {
			String sql = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
			String upper = sql.toUpperCase();
			assertThat(sql.trim()).as("Non-empty migration: " + resource.getFilename()).isNotEmpty();
			assertThat(upper).as("No destructive DROP TABLE in " + resource.getFilename())
					.doesNotContain("DROP TABLE");
			assertThat(upper).as("No destructive TRUNCATE in " + resource.getFilename())
					.doesNotContain("TRUNCATE TABLE");
			assertThat(upper).as("No destructive DROP DATABASE in " + resource.getFilename())
					.doesNotContain("DROP DATABASE");
		}
	}

	@Test
	void flywayBaselineValidationSucceedsOnMigrationsLocation() {
		Flyway flyway = Flyway.configure()
				.dataSource("jdbc:h2:mem:flyway_meta_check;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "")
				.locations("classpath:db/migration")
				.load();

		// Verify all V1..V11 scripts are discovered and parsed cleanly by Flyway
		var pending = flyway.info().pending();
		assertThat(pending.length).isGreaterThanOrEqualTo(11);
		assertThat(pending[0].getVersion().getVersion()).isEqualTo("1");
		assertThat(pending[10].getVersion().getVersion()).isEqualTo("11");
	}
}
