package com.krushimitra;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.krushimitra.config.AppProperties;

/**
 * Main Spring Boot entry point for the Krushi Mitra AgriTech SaaS platform.
 */
@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(AppProperties.class)
public class KrushiMitraApplication {

	public static void main(String[] args) {
		SpringApplication.run(KrushiMitraApplication.class, args);
	}
}
