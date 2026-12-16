package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.krushimitra.config.AppProperties;
import com.krushimitra.dto.ExternalMarketPriceDto;
import com.krushimitra.entity.Commodity;
import com.krushimitra.entity.MarketLocation;
import com.krushimitra.entity.MarketPrice;
import com.krushimitra.integration.MarketPriceProviderAdapter;
import com.krushimitra.repository.CommodityRepository;
import com.krushimitra.repository.MarketLocationRepository;
import com.krushimitra.repository.MarketPriceRepository;
import com.krushimitra.utils.DateTimeUtils;

@ExtendWith(MockitoExtension.class)
class MarketPriceIntegrationServiceImplTest {

	@Mock private MarketPriceProviderAdapter adapter;
	@Mock private MarketPriceRepository marketPriceRepository;
	@Mock private MarketLocationRepository marketLocationRepository;
	@Mock private CommodityRepository commodityRepository;

	@Test
	void syncsDeduplicatesAndFlagsStaleMarketPrices() {
		AppProperties props = new AppProperties();
		var service = new MarketPriceIntegrationServiceImpl(
				List.of(adapter), marketPriceRepository, marketLocationRepository, commodityRepository, props);

		when(adapter.isEnabled()).thenReturn(true);
		LocalDate today = DateTimeUtils.todayIst();
		ExternalMarketPriceDto valid = new ExternalMarketPriceDto(
				"Karnataka", "Mandya", "Mandya APMC", "Ragi", "Local", "FAQ",
				today, new BigDecimal("3100"), new BigDecimal("3600"), new BigDecimal("3400"),
				new BigDecimal("150"), "Quintal", "AGMARKNET / data.gov.in (GODL)", Instant.now()
		);
		ExternalMarketPriceDto invalidMinMax = new ExternalMarketPriceDto(
				"Karnataka", "Mandya", "Mandya APMC", "Ragi", "Local", "FAQ",
				today, new BigDecimal("5000"), new BigDecimal("3000"), new BigDecimal("3400"),
				null, "Quintal", "AGMARKNET / data.gov.in (GODL)", Instant.now()
		);
		when(adapter.fetchPrices("Karnataka", null, 0, 500)).thenReturn(List.of(valid, invalidMinMax));

		MarketLocation loc = new MarketLocation();
		loc.setId(1L);
		loc.setState("Karnataka");
		loc.setDistrict("Mandya");
		loc.setMarketName("Mandya APMC");

		Commodity comm = new Commodity();
		comm.setId(2L);
		comm.setNameEn("Ragi");

		MarketPrice existing = new MarketPrice();
		existing.setId(99L);

		when(marketLocationRepository.findByStateIgnoreCaseAndDistrictIgnoreCaseAndMarketNameIgnoreCase(
				"Karnataka", "Mandya", "Mandya APMC")).thenReturn(Optional.of(loc));
		when(commodityRepository.findByNameEnIgnoreCase("Ragi")).thenReturn(Optional.of(comm));
		when(marketPriceRepository.findBySourceRecordKey(anyString())).thenReturn(Optional.of(existing));

		int synced = service.syncMarketPrices("Karnataka", null);
		assertEquals(1, synced);
		verify(marketPriceRepository).save(existing);

		// Verify stale flag on 5-day-old price
		MarketPrice oldPrice = new MarketPrice();
		oldPrice.setId(100L);
		oldPrice.setMarketLocation(loc);
		oldPrice.setCommodity(comm);
		oldPrice.setPriceDate(today.minusDays(5));
		oldPrice.setMinPrice(new BigDecimal("3000"));
		oldPrice.setMaxPrice(new BigDecimal("3500"));
		oldPrice.setModalPrice(new BigDecimal("3300"));
		oldPrice.setOriginalUnit("Quintal");
		oldPrice.setNormalizedUnit("Quintal");
		oldPrice.setDataSource("AGMARKNET / data.gov.in (GODL)");
		oldPrice.setSourceUpdatedAt(Instant.now());
		oldPrice.setRetrievedAt(Instant.now());

		when(marketPriceRepository.searchMarketPrices(any(), any(), any(), any(), any(), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(oldPrice)));

		var page = service.searchMarketPrices("Karnataka", null, null, null, null, 0, 15);
		assertTrue(page.getContent().get(0).stale());
		assertEquals("STALE", page.getContent().get(0).freshnessStatus());
	}

	@Test
	void syncIfEmptyFallsBackToAllIndiaAndRespectsCooldown() {
		AppProperties props = new AppProperties();
		var service = new MarketPriceIntegrationServiceImpl(
				List.of(adapter), marketPriceRepository, marketLocationRepository, commodityRepository, props);

		when(adapter.isEnabled()).thenReturn(true);
		when(marketPriceRepository.count()).thenReturn(0L);
		when(adapter.fetchPrices("Karnataka", null, 0, 500)).thenReturn(List.of());
		ExternalMarketPriceDto tnPrice = new ExternalMarketPriceDto(
				"Tamil Nadu", "Thiruchirappalli", "Thuraiyur RM", "Tomato", "Other", "Local",
				DateTimeUtils.todayIst(), new BigDecimal("2000"), new BigDecimal("2400"), new BigDecimal("2200"),
				null, "Quintal", "AGMARKNET / data.gov.in (GODL)", Instant.now()
		);
		when(adapter.fetchPrices(null, null, 0, 500)).thenReturn(List.of(tnPrice));

		MarketLocation loc = new MarketLocation();
		loc.setId(5L);
		Commodity comm = new Commodity();
		comm.setId(6L);
		when(marketLocationRepository.findByStateIgnoreCaseAndDistrictIgnoreCaseAndMarketNameIgnoreCase(
				"Tamil Nadu", "Thiruchirappalli", "Thuraiyur RM")).thenReturn(Optional.of(loc));
		when(commodityRepository.findByNameEnIgnoreCase("Tomato")).thenReturn(Optional.of(comm));
		when(marketPriceRepository.findBySourceRecordKey(anyString())).thenReturn(Optional.empty());

		int first = service.syncIfEmpty();
		int second = service.syncIfEmpty();

		assertEquals(1, first);
		assertEquals(0, second);
	}
}
