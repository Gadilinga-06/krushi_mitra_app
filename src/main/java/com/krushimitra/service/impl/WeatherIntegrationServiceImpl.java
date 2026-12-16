package com.krushimitra.service.impl;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.krushimitra.config.AppProperties;
import com.krushimitra.dto.ExternalWeatherDto;
import com.krushimitra.dto.WeatherDashboardDto;
import com.krushimitra.dto.WeatherForecastItemDto;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmerProfile;
import com.krushimitra.entity.WeatherRecord;
import com.krushimitra.integration.WeatherProviderAdapter;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerProfileRepository;
import com.krushimitra.repository.WeatherRecordRepository;
import com.krushimitra.service.WeatherIntegrationService;
import com.krushimitra.utils.DateTimeUtils;
import com.krushimitra.utils.IndianDistrictGeoRegistry;

@Service
public class WeatherIntegrationServiceImpl implements WeatherIntegrationService {

	private static final Logger log = LoggerFactory.getLogger(WeatherIntegrationServiceImpl.class);
	private static final Duration MANUAL_REFRESH_COOLDOWN = Duration.ofMinutes(5);

	private final List<WeatherProviderAdapter> weatherAdapters;
	private final WeatherRecordRepository weatherRecordRepository;
	private final FarmRepository farmRepository;
	private final FarmerProfileRepository farmerProfileRepository;
	private final TenantIsolationGuard tenantIsolationGuard;
	private final AppProperties appProperties;
	private final Map<String, Instant> lastRefreshCache = new ConcurrentHashMap<>();

	public WeatherIntegrationServiceImpl(
			List<WeatherProviderAdapter> weatherAdapters,
			WeatherRecordRepository weatherRecordRepository,
			FarmRepository farmRepository,
			FarmerProfileRepository farmerProfileRepository,
			TenantIsolationGuard tenantIsolationGuard,
			AppProperties appProperties) {
		this.weatherAdapters = weatherAdapters;
		this.weatherRecordRepository = weatherRecordRepository;
		this.farmRepository = farmRepository;
		this.farmerProfileRepository = farmerProfileRepository;
		this.tenantIsolationGuard = tenantIsolationGuard;
		this.appProperties = appProperties;
	}

	@Override
	public boolean isAnyProviderEnabled() {
		return weatherAdapters.stream().anyMatch(WeatherProviderAdapter::isEnabled);
	}

	@Override
	@Transactional
	public int syncLocation(String state, String district, BigDecimal latitude, BigDecimal longitude) {
		WeatherProviderAdapter adapter = weatherAdapters.stream()
				.filter(WeatherProviderAdapter::isEnabled)
				.findFirst()
				.orElse(null);
		if (adapter == null) {
			return 0;
		}
		List<ExternalWeatherDto> fetched = adapter.fetchWeather(state, district, latitude, longitude);
		int upserted = 0;
		Instant now = Instant.now();

		for (ExternalWeatherDto item : fetched) {
			LocalDate effectiveDate = item.forecastDate() != null ? item.forecastDate() : DateTimeUtils.todayIst();
			WeatherRecord entity = weatherRecordRepository
					.findBySourceProviderAndLocationKeyAndRecordTypeAndForecastDate(
							item.sourceProvider(), item.locationKey(), item.recordType(), effectiveDate)
					.orElseGet(WeatherRecord::new);

			entity.setLocationKey(item.locationKey());
			entity.setState(item.state());
			entity.setDistrict(item.district());
			entity.setLatitude(item.latitude());
			entity.setLongitude(item.longitude());
			entity.setRecordType(item.recordType());
			entity.setRecordedAt(item.recordedAt());
			entity.setForecastDate(effectiveDate);
			entity.setTemperatureCelsius(item.temperatureCelsius());
			entity.setMinTempCelsius(item.minTempCelsius());
			entity.setMaxTempCelsius(item.maxTempCelsius());
			entity.setHumidityPercent(item.humidityPercent());
			entity.setRainfallMm(item.rainfallMm());
			entity.setWindSpeedKmh(item.windSpeedKmh());
			entity.setWindDirection(item.windDirection());
			entity.setWeatherCondition(item.weatherCondition());
			entity.setAdvisoryMessage(item.advisoryMessage());
			entity.setAlert(item.alert());
			entity.setWarningLevel(item.warningLevel());
			entity.setSourceProvider(item.sourceProvider());
			entity.setSourceIdentifier(item.sourceIdentifier());
			entity.setRetrievedAt(now);
			entity.setFreshnessStatus("FRESH");

			weatherRecordRepository.save(entity);
			upserted++;
		}
		return upserted;
	}

	@Override
	@Transactional
	public WeatherDashboardDto getFarmerWeather(
			Long farmerId,
			String stateOverride,
			String districtOverride,
			BigDecimal latitudeOverride,
			BigDecimal longitudeOverride,
			boolean forceRefresh) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		ResolvedLocation loc = resolveFarmerLocation(
				tenantId, farmerId, stateOverride, districtOverride, latitudeOverride, longitudeOverride);

		boolean providerEnabled = isAnyProviderEnabled();
		LocalDate today = DateTimeUtils.todayIst();

		WeatherRecord observationEntity = weatherRecordRepository
				.findTopByStateIgnoreCaseAndDistrictIgnoreCaseAndRecordTypeOrderByRecordedAtDesc(
						loc.state(), loc.district(), "OBSERVATION")
				.orElse(null);

		boolean isMissingOrStale = observationEntity == null || isStale(observationEntity.getRetrievedAt());
		if (providerEnabled && (forceRefresh || isMissingOrStale)) {
			String cacheKey = (loc.state() + "|" + loc.district()).toLowerCase();
			Instant lastAttempt = lastRefreshCache.get(cacheKey);
			if (lastAttempt == null || Duration.between(lastAttempt, Instant.now()).compareTo(MANUAL_REFRESH_COOLDOWN) >= 0) {
				lastRefreshCache.put(cacheKey, Instant.now());
				try {
					syncLocation(loc.state(), loc.district(), loc.latitude(), loc.longitude());
					observationEntity = weatherRecordRepository
							.findTopByStateIgnoreCaseAndDistrictIgnoreCaseAndRecordTypeOrderByRecordedAtDesc(
									loc.state(), loc.district(), "OBSERVATION")
							.orElse(observationEntity);
				} catch (Exception ex) {
					log.warn("Weather sync skipped/failed for {}, {}: {}", loc.district(), loc.state(), ex.getMessage());
				}
			}
		}

		List<WeatherForecastItemDto> forecast = weatherRecordRepository
				.findAllByStateIgnoreCaseAndDistrictIgnoreCaseAndRecordTypeAndForecastDateGreaterThanEqualOrderByForecastDateAsc(
						loc.state(), loc.district(), "FORECAST", today)
				.stream()
				.limit(7)
				.map(this::toItemDto)
				.toList();

		List<WeatherForecastItemDto> warnings = weatherRecordRepository
				.findTop5ByStateIgnoreCaseAndDistrictIgnoreCaseAndAlertTrueAndForecastDateGreaterThanEqualOrderByRecordedAtDesc(
						loc.state(), loc.district(), today)
				.stream()
				.map(this::toItemDto)
				.toList();

		if (observationEntity == null && forecast.isEmpty()) {
			String msg = providerEnabled
					? "Weather data could not be retrieved right now for " + loc.district() + ", " + loc.state() + "."
					: "Live weather provider is disabled until official API credentials/permissions are configured.";
			return new WeatherDashboardDto(
					loc.state(), loc.district(), false, providerEnabled, msg, null, "UNAVAILABLE",
					null, List.of(), List.of());
		}

		WeatherForecastItemDto obsDto = observationEntity != null ? toItemDto(observationEntity) : null;
		String freshness = obsDto != null ? obsDto.freshnessStatus() : "FRESH";
		String provider = obsDto != null ? obsDto.sourceProvider() : forecast.get(0).sourceProvider();
		String statusMessage = "STALE".equals(freshness)
				? "Showing last synced weather observation (may be older than "
						+ appProperties.getIntegrations().getWeatherStaleHours() + " hours)."
				: "Weather synced from " + provider + ".";

		return new WeatherDashboardDto(
				loc.state(), loc.district(), true, providerEnabled, statusMessage, provider, freshness,
				obsDto, forecast, warnings);
	}

	@Override
	@Transactional(readOnly = true)
	public List<WeatherForecastItemDto> getWeatherHistory(
			Long farmerId,
			String stateOverride,
			String districtOverride) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		ResolvedLocation loc = resolveFarmerLocation(
				tenantId, farmerId, stateOverride, districtOverride, null, null);
		return weatherRecordRepository
				.findTop30ByStateIgnoreCaseAndDistrictIgnoreCaseOrderByRecordedAtDesc(loc.state(), loc.district())
				.stream()
				.map(this::toItemDto)
				.toList();
	}

	private ResolvedLocation resolveFarmerLocation(
			Long tenantId,
			Long farmerId,
			String stateOverride,
			String districtOverride,
			BigDecimal latOverride,
			BigDecimal lonOverride) {
		if (latOverride != null && lonOverride != null) {
			String st = StringUtils.hasText(stateOverride) ? stateOverride.trim() : "Karnataka";
			String dt = StringUtils.hasText(districtOverride) ? districtOverride.trim() : "GPS Location";
			return new ResolvedLocation(st, dt, latOverride, lonOverride);
		}
		if (StringUtils.hasText(districtOverride)) {
			var coord = IndianDistrictGeoRegistry.findOrDefault(stateOverride, districtOverride);
			return new ResolvedLocation(
					StringUtils.hasText(stateOverride) ? stateOverride.trim() : coord.state(),
					districtOverride.trim(), coord.latitude(), coord.longitude());
		}
		List<Farm> farms = farmRepository.findAllByTenantIdAndFarmerIdAndArchivedFalseOrderByCreatedAtDesc(
				tenantId, farmerId);
		if (!farms.isEmpty()) {
			Farm primary = farms.get(0);
			if (primary.getLatitude() != null && primary.getLongitude() != null) {
				return new ResolvedLocation(primary.getState(), primary.getDistrict(),
						primary.getLatitude(), primary.getLongitude());
			}
			var coord = IndianDistrictGeoRegistry.findOrDefault(primary.getState(), primary.getDistrict());
			return new ResolvedLocation(primary.getState(), primary.getDistrict(),
					coord.latitude(), coord.longitude());
		}
		FarmerProfile profile = farmerProfileRepository.findByUserIdAndTenantId(farmerId, tenantId).orElse(null);
		if (profile != null && StringUtils.hasText(profile.getDistrict())) {
			var coord = IndianDistrictGeoRegistry.findOrDefault(profile.getState(), profile.getDistrict());
			return new ResolvedLocation(profile.getState(), profile.getDistrict(),
					coord.latitude(), coord.longitude());
		}
		var fallback = IndianDistrictGeoRegistry.findOrDefault("Karnataka", "Mandya");
		return new ResolvedLocation(fallback.state(), fallback.district(), fallback.latitude(), fallback.longitude());
	}

	private boolean isStale(Instant retrievedAt) {
		if (retrievedAt == null) {
			return true;
		}
		long staleHours = appProperties.getIntegrations().getWeatherStaleHours();
		return retrievedAt.isBefore(Instant.now().minus(Duration.ofHours(staleHours)));
	}

	private WeatherForecastItemDto toItemDto(WeatherRecord r) {
		String freshness = isStale(r.getRetrievedAt()) ? "STALE" : "FRESH";
		return new WeatherForecastItemDto(
				r.getForecastDate(), r.getRecordType(), r.getTemperatureCelsius(),
				r.getMinTempCelsius(), r.getMaxTempCelsius(), r.getHumidityPercent(),
				r.getRainfallMm(), r.getWindSpeedKmh(), r.getWindDirection(),
				r.getWeatherCondition(), r.getAdvisoryMessage(), r.isAlert(),
				r.getWarningLevel(), r.getSourceProvider(), r.getRecordedAt(),
				r.getRetrievedAt(), freshness
		);
	}

	private record ResolvedLocation(String state, String district, BigDecimal latitude, BigDecimal longitude) {
	}
}
