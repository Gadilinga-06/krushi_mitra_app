package com.krushimitra.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.krushimitra.config.AppProperties;
import com.krushimitra.dto.ExternalMarketPriceDto;
import com.krushimitra.dto.MarketPriceDetailDto;
import com.krushimitra.dto.MarketPriceFilterOptionsDto;
import com.krushimitra.entity.Commodity;
import com.krushimitra.entity.MarketLocation;
import com.krushimitra.entity.MarketPrice;
import com.krushimitra.integration.MarketPriceProviderAdapter;
import com.krushimitra.repository.CommodityRepository;
import com.krushimitra.repository.MarketLocationRepository;
import com.krushimitra.repository.MarketPriceRepository;
import com.krushimitra.service.MarketPriceIntegrationService;
import com.krushimitra.utils.DateTimeUtils;
import com.krushimitra.utils.TokenHashUtils;

@Service
public class MarketPriceIntegrationServiceImpl implements MarketPriceIntegrationService {

	private static final Logger log = LoggerFactory.getLogger(MarketPriceIntegrationServiceImpl.class);
	private static final Duration EMPTY_SYNC_COOLDOWN = Duration.ofMinutes(5);

	private final List<MarketPriceProviderAdapter> marketAdapters;
	private final MarketPriceRepository marketPriceRepository;
	private final MarketLocationRepository marketLocationRepository;
	private final CommodityRepository commodityRepository;
	private final AppProperties appProperties;
	private final AtomicReference<Instant> lastEmptySyncAttempt = new AtomicReference<>();

	public MarketPriceIntegrationServiceImpl(
			List<MarketPriceProviderAdapter> marketAdapters,
			MarketPriceRepository marketPriceRepository,
			MarketLocationRepository marketLocationRepository,
			CommodityRepository commodityRepository,
			AppProperties appProperties) {
		this.marketAdapters = marketAdapters;
		this.marketPriceRepository = marketPriceRepository;
		this.marketLocationRepository = marketLocationRepository;
		this.commodityRepository = commodityRepository;
		this.appProperties = appProperties;
	}

	@Override
	public boolean isProviderEnabled() {
		return marketAdapters.stream().anyMatch(MarketPriceProviderAdapter::isEnabled);
	}

	@Override
	@Transactional
	public int syncMarketPrices(String state, String commodity) {
		MarketPriceProviderAdapter adapter = marketAdapters.stream()
				.filter(MarketPriceProviderAdapter::isEnabled)
				.findFirst()
				.orElse(null);
		if (adapter == null) {
			return 0;
		}
		List<ExternalMarketPriceDto> fetched = adapter.fetchPrices(state, commodity, 0, 500);
		int savedCount = 0;
		Instant now = Instant.now();

		for (ExternalMarketPriceDto item : fetched) {
			if (item.minPrice().compareTo(item.maxPrice()) > 0) {
				log.debug("Skipping inconsistent price record where minPrice > maxPrice for {}", item.commodityName());
				continue;
			}
			MarketLocation location = marketLocationRepository
					.findByStateIgnoreCaseAndDistrictIgnoreCaseAndMarketNameIgnoreCase(
							item.state(), item.district(), item.marketName())
					.orElseGet(() -> {
						MarketLocation created = new MarketLocation();
						created.setState(item.state());
						created.setDistrict(item.district());
						created.setMarketName(item.marketName());
						created.setActive(true);
						return marketLocationRepository.save(created);
					});

			Commodity comm = commodityRepository.findByNameEnIgnoreCase(item.commodityName())
					.orElseGet(() -> {
						Commodity created = new Commodity();
						created.setNameEn(item.commodityName());
						created.setCategory("Agricultural Produce");
						created.setUnit("Quintal");
						created.setActive(true);
						return commodityRepository.save(created);
					});

			String sourceKey = buildSourceKey(location.getId(), comm.getId(), item.variety(), item.grade(), item.priceDate());
			MarketPrice entity = marketPriceRepository.findBySourceRecordKey(sourceKey)
					.orElseGet(MarketPrice::new);

			entity.setMarketLocation(location);
			entity.setCommodity(comm);
			entity.setVariety(item.variety());
			entity.setGrade(item.grade());
			entity.setPriceDate(item.priceDate());
			entity.setMinPrice(item.minPrice());
			entity.setMaxPrice(item.maxPrice());
			entity.setModalPrice(item.modalPrice());
			entity.setArrivalQuantity(item.arrivalQuantity());
			entity.setArrivalUnit(item.originalUnit());
			entity.setOriginalUnit(item.originalUnit());
			entity.setNormalizedUnit("Quintal");
			entity.setDataSource(item.dataSource());
			entity.setSourceUpdatedAt(item.sourceUpdatedAt());
			entity.setRetrievedAt(now);
			entity.setFreshnessStatus(isPriceStale(item.priceDate()) ? "STALE" : "FRESH");
			entity.setSourceRecordKey(sourceKey);

			marketPriceRepository.save(entity);
			savedCount++;
		}
		return savedCount;
	}

	@Override
	@Transactional
	public int syncIfEmpty() {
		if (!isProviderEnabled() || marketPriceRepository.count() > 0) {
			return 0;
		}
		Instant now = Instant.now();
		Instant prev = lastEmptySyncAttempt.get();
		if (prev != null && Duration.between(prev, now).compareTo(EMPTY_SYNC_COOLDOWN) < 0) {
			return 0;
		}
		if (!lastEmptySyncAttempt.compareAndSet(prev, now)) {
			return 0;
		}
		int count = syncMarketPrices("Karnataka", null);
		if (count == 0) {
			count = syncMarketPrices(null, null);
		}
		return count;
	}

	@Override
	@Transactional(readOnly = true)
	public Page<MarketPriceDetailDto> searchMarketPrices(
			String state,
			String district,
			Long marketId,
			String commodity,
			LocalDate priceDate,
			int page,
			int size) {
		Pageable pageable = PageRequest.of(
				Math.max(page, 0),
				Math.min(Math.max(size, 1), 50),
				Sort.by(Sort.Order.desc("priceDate"), Sort.Order.desc("sourceUpdatedAt"))
		);
		return marketPriceRepository.searchMarketPrices(
				trimOrNull(state), trimOrNull(district), marketId, trimOrNull(commodity), priceDate, pageable)
				.map(this::toDetailDto);
	}

	@Override
	@Transactional(readOnly = true)
	public List<MarketPriceDetailDto> compareMarketsForCommodity(String commodity, String state) {
		if (!StringUtils.hasText(commodity)) {
			return List.of();
		}
		return marketPriceRepository.findForMarketComparison(
				commodity.trim(), trimOrNull(state), PageRequest.of(0, 12))
				.stream()
				.map(this::toDetailDto)
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<MarketPriceDetailDto> getPriceHistory(String commodity, String state, int days) {
		int boundedDays = Math.min(Math.max(days, 7), 90);
		LocalDate toDate = DateTimeUtils.todayIst();
		LocalDate fromDate = toDate.minusDays(boundedDays - 1L);
		return marketPriceRepository.findPriceHistory(
				trimOrNull(commodity), trimOrNull(state), fromDate, toDate)
				.stream()
				.map(this::toDetailDto)
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public MarketPriceFilterOptionsDto getFilterOptions(String state, String district) {
		List<String> states = marketLocationRepository.findDistinctActiveStates();
		List<String> districts = marketLocationRepository.findDistinctDistrictsByState(trimOrNull(state));
		List<MarketPriceFilterOptionsDto.MarketOption> markets = marketLocationRepository
				.findMarketsByStateAndDistrict(trimOrNull(state), trimOrNull(district))
				.stream()
				.map(m -> new MarketPriceFilterOptionsDto.MarketOption(
						m.getId(), m.getMarketName(), m.getDistrict(), m.getState()))
				.toList();
		List<String> commodities = commodityRepository.findAllByOrderByNameEnAsc().stream()
				.filter(Commodity::isActive)
				.map(Commodity::getNameEn)
				.toList();
		return new MarketPriceFilterOptionsDto(states, districts, markets, commodities);
	}

	private String buildSourceKey(Long locationId, Long commodityId, String variety, String grade, LocalDate priceDate) {
		String raw = locationId + "|" + commodityId + "|"
				+ (variety == null ? "" : variety.trim().toLowerCase()) + "|"
				+ (grade == null ? "" : grade.trim().toLowerCase()) + "|"
				+ priceDate;
		return TokenHashUtils.sha256Hex(raw);
	}

	private boolean isPriceStale(LocalDate priceDate) {
		if (priceDate == null) {
			return true;
		}
		int staleDays = appProperties.getIntegrations().getMarketStaleDays();
		return priceDate.isBefore(DateTimeUtils.todayIst().minusDays(staleDays));
	}

	private MarketPriceDetailDto toDetailDto(MarketPrice mp) {
		boolean stale = isPriceStale(mp.getPriceDate());
		String freshness = stale ? "STALE" : "FRESH";
		return new MarketPriceDetailDto(
				mp.getId(),
				mp.getMarketLocation().getState(),
				mp.getMarketLocation().getDistrict(),
				mp.getMarketLocation().getId(),
				mp.getMarketLocation().getMarketName(),
				mp.getCommodity().getNameEn(),
				mp.getCommodity().getNameKn(),
				mp.getVariety(),
				mp.getGrade(),
				mp.getPriceDate(),
				mp.getMinPrice(),
				mp.getMaxPrice(),
				mp.getModalPrice(),
				mp.getArrivalQuantity(),
				mp.getOriginalUnit(),
				mp.getNormalizedUnit(),
				mp.getDataSource(),
				mp.getSourceUpdatedAt(),
				mp.getRetrievedAt(),
				freshness,
				stale
		);
	}

	private String trimOrNull(String value) {
		return StringUtils.hasText(value) ? value.trim() : null;
	}
}
