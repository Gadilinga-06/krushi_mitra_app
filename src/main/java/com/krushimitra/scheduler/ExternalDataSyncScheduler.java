package com.krushimitra.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.krushimitra.service.GovernmentSchemeService;
import com.krushimitra.service.MarketPriceIntegrationService;
import com.krushimitra.service.WeatherIntegrationService;
import com.krushimitra.utils.IndianDistrictGeoRegistry;

/**
 * Scheduled synchronization for weather observations/forecasts, live APMC market prices,
 * and authorized government scheme feeds on Asia/Kolkata schedule. Runs only when authorized providers are enabled.
 */
@Component
public class ExternalDataSyncScheduler {

	private static final Logger log = LoggerFactory.getLogger(ExternalDataSyncScheduler.class);

	private final WeatherIntegrationService weatherIntegrationService;
	private final MarketPriceIntegrationService marketPriceIntegrationService;
	private final GovernmentSchemeService governmentSchemeService;

	public ExternalDataSyncScheduler(
			WeatherIntegrationService weatherIntegrationService,
			MarketPriceIntegrationService marketPriceIntegrationService) {
		this(weatherIntegrationService, marketPriceIntegrationService, null);
	}

	@Autowired
	public ExternalDataSyncScheduler(
			WeatherIntegrationService weatherIntegrationService,
			MarketPriceIntegrationService marketPriceIntegrationService,
			GovernmentSchemeService governmentSchemeService) {
		this.weatherIntegrationService = weatherIntegrationService;
		this.marketPriceIntegrationService = marketPriceIntegrationService;
		this.governmentSchemeService = governmentSchemeService;
	}

	@EventListener(ApplicationReadyEvent.class)
	public void syncInitialMarketPricesIfEmpty() {
		if (!marketPriceIntegrationService.isProviderEnabled()) {
			return;
		}
		Thread worker = new Thread(() -> {
			try {
				int synced = marketPriceIntegrationService.syncIfEmpty();
				if (synced > 0) {
					log.info("Initial startup APMC sync populated {} market price records", synced);
				}
			} catch (Exception ex) {
				log.warn("Initial startup APMC market sync skipped: {}", ex.getMessage());
			}
		}, "km-initial-market-sync");
		worker.setDaemon(true);
		worker.start();
	}

	@Scheduled(cron = "${krushimitra.scheduler.weather-sync-cron:0 15 * * * *}", zone = "Asia/Kolkata")
	public void syncDistrictWeather() {
		if (!weatherIntegrationService.isAnyProviderEnabled()) {
			return;
		}
		int total = 0;
		for (var coord : IndianDistrictGeoRegistry.allSupportedDistricts()) {
			try {
				total += weatherIntegrationService.syncLocation(
						coord.state(), coord.district(), coord.latitude(), coord.longitude());
			} catch (Exception ex) {
				log.warn("Weather sync failed for {}, {}: {}", coord.district(), coord.state(), ex.getMessage());
			}
		}
		log.info("Scheduled weather sync stored/updated {} records", total);
	}

	@Scheduled(cron = "${krushimitra.scheduler.market-sync-cron:0 30 7,13,18 * * *}", zone = "Asia/Kolkata")
	public void syncApmcMarketPrices() {
		if (!marketPriceIntegrationService.isProviderEnabled()) {
			return;
		}
		try {
			int karnatakaCount = marketPriceIntegrationService.syncMarketPrices("Karnataka", null);
			int allIndiaCount = marketPriceIntegrationService.syncMarketPrices(null, null);
			log.info("Scheduled APMC sync processed Karnataka={} and All-India={} records",
					karnatakaCount, allIndiaCount);
		} catch (Exception ex) {
			log.warn("Scheduled APMC market sync failed: {}", ex.getMessage());
		}
	}

	@Scheduled(cron = "${krushimitra.scheduler.scheme-sync-cron:0 0 6 * * *}", zone = "Asia/Kolkata")
	public void syncGovernmentSchemes() {
		if (governmentSchemeService == null || !governmentSchemeService.isExternalSchemeSyncEnabled()) {
			return;
		}
		try {
			int synced = governmentSchemeService.syncFromMyScheme("Karnataka", null);
			log.info("Scheduled myScheme sync processed {} records", synced);
		} catch (Exception ex) {
			log.warn("Scheduled myScheme sync failed: {}", ex.getMessage());
		}
	}
}
