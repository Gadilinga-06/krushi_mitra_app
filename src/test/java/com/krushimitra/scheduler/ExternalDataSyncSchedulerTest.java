package com.krushimitra.scheduler;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.krushimitra.service.GovernmentSchemeService;
import com.krushimitra.service.MarketPriceIntegrationService;
import com.krushimitra.service.WeatherIntegrationService;

@ExtendWith(MockitoExtension.class)
class ExternalDataSyncSchedulerTest {

	@Mock private WeatherIntegrationService weatherIntegrationService;
	@Mock private MarketPriceIntegrationService marketPriceIntegrationService;
	@Mock private GovernmentSchemeService governmentSchemeService;

	@Test
	void skipsWhenDisabledAndSyncsWhenEnabled() {
		ExternalDataSyncScheduler scheduler = new ExternalDataSyncScheduler(
				weatherIntegrationService, marketPriceIntegrationService, governmentSchemeService);

		when(weatherIntegrationService.isAnyProviderEnabled()).thenReturn(false);
		when(marketPriceIntegrationService.isProviderEnabled()).thenReturn(false);
		when(governmentSchemeService.isExternalSchemeSyncEnabled()).thenReturn(false);
		scheduler.syncDistrictWeather();
		scheduler.syncApmcMarketPrices();
		scheduler.syncGovernmentSchemes();

		verify(weatherIntegrationService, never()).syncLocation(any(), any(), any(), any());
		verify(marketPriceIntegrationService, never()).syncMarketPrices(any(), any());
		verify(governmentSchemeService, never()).syncFromMyScheme(any(), any());

		when(marketPriceIntegrationService.isProviderEnabled()).thenReturn(true);
		when(governmentSchemeService.isExternalSchemeSyncEnabled()).thenReturn(true);
		scheduler.syncApmcMarketPrices();
		scheduler.syncGovernmentSchemes();
		verify(marketPriceIntegrationService).syncMarketPrices("Karnataka", null);
		verify(marketPriceIntegrationService).syncMarketPrices(isNull(), isNull());
		verify(governmentSchemeService).syncFromMyScheme("Karnataka", null);
	}
}
