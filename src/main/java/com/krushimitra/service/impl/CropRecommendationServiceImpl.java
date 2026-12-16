package com.krushimitra.service.impl;

import java.math.BigDecimal;
import java.time.Month;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.krushimitra.dto.CropRecommendationDto;
import com.krushimitra.dto.CropRecommendationResponseDto;
import com.krushimitra.entity.Crop;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmerProfile;
import com.krushimitra.entity.WeatherRecord;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.CropRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerProfileRepository;
import com.krushimitra.repository.WeatherRecordRepository;
import com.krushimitra.service.CropRecommendationService;
import com.krushimitra.utils.DateTimeUtils;

@Service
public class CropRecommendationServiceImpl implements CropRecommendationService {

	private final CropRepository cropRepository;
	private final FarmerProfileRepository farmerProfileRepository;
	private final FarmRepository farmRepository;
	private final WeatherRecordRepository weatherRecordRepository;
	private final TenantIsolationGuard tenantIsolationGuard;

	public CropRecommendationServiceImpl(
			CropRepository cropRepository,
			FarmerProfileRepository farmerProfileRepository,
			FarmRepository farmRepository,
			WeatherRecordRepository weatherRecordRepository,
			TenantIsolationGuard tenantIsolationGuard) {
		this.cropRepository = cropRepository;
		this.farmerProfileRepository = farmerProfileRepository;
		this.farmRepository = farmRepository;
		this.weatherRecordRepository = weatherRecordRepository;
		this.tenantIsolationGuard = tenantIsolationGuard;
	}

	@Override
	@Transactional(readOnly = true)
	public CropRecommendationResponseDto getRecommendations(
			Long farmerId,
			String seasonOverride,
			String soilOverride,
			Boolean irrigationOverride) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		FarmerProfile profile = farmerProfileRepository.findByUserIdAndTenantId(farmerId, tenantId).orElse(null);
		List<Farm> activeFarms = farmRepository
				.findAllByTenantIdAndFarmerIdAndArchivedFalseOrderByCreatedAtDesc(tenantId, farmerId);

		String soilUsed = resolveSoilType(soilOverride, activeFarms, profile);
		boolean irrigationUsed = resolveIrrigation(irrigationOverride, activeFarms, profile);
		String seasonUsed = resolveSeason(seasonOverride);
		LocationPair location = resolveLocation(activeFarms, profile);

		WeatherRecord latestWeather = null;
		if (StringUtils.hasText(location.state()) && StringUtils.hasText(location.district())) {
			latestWeather = weatherRecordRepository
					.findTopByStateIgnoreCaseAndDistrictIgnoreCaseOrderByRecordedAtDesc(
							location.state(), location.district())
					.orElse(null);
		}
		BigDecimal currentTemp = latestWeather != null ? latestWeather.getTemperatureCelsius() : null;

		List<Crop> crops = cropRepository.findAvailableCropsForTenant(tenantId);
		List<CropRecommendationDto> scored = new ArrayList<>(crops.size());
		for (Crop crop : crops) {
			scored.add(scoreCrop(crop, soilUsed, irrigationUsed, seasonUsed, currentTemp));
		}

		scored.sort(Comparator.comparingInt(CropRecommendationDto::matchScore).reversed()
				.thenComparing(CropRecommendationDto::nameEn, String.CASE_INSENSITIVE_ORDER));

		String locationLabel = StringUtils.hasText(location.district())
				? location.district() + ", " + location.state()
				: location.state();

		return new CropRecommendationResponseDto(
				seasonUsed,
				soilUsed,
				irrigationUsed,
				locationLabel,
				currentTemp,
				scored
		);
	}

	private CropRecommendationDto scoreCrop(
			Crop crop,
			String soilUsed,
			boolean irrigationAvailable,
			String seasonUsed,
			BigDecimal currentTemp) {
		int score = 0;
		List<String> reasons = new ArrayList<>();

		// 1. Soil suitability (up to 35 pts)
		if (!StringUtils.hasText(soilUsed)) {
			score += 15;
			reasons.add("Add soil type in your profile or farm for tighter soil matching");
		} else if (matchesSoil(crop.getSuitableSoilTypes(), soilUsed)) {
			score += 35;
			reasons.add("Matches " + soilUsed + " soil");
		} else {
			reasons.add("Typically prefers " + nonBlank(crop.getSuitableSoilTypes(), "well-drained") + " soil");
		}

		// 2. Water / irrigation fit (up to 25 pts)
		String waterReq = nonBlank(crop.getWaterRequirement(), "Medium").toLowerCase(Locale.ROOT);
		if (waterReq.contains("high")) {
			if (irrigationAvailable) {
				score += 25;
				reasons.add("Assured irrigation supports high water need");
			} else {
				score += 5;
				reasons.add("Caution: high water requirement without assured irrigation");
			}
		} else if (waterReq.contains("low")) {
			score += 25;
			reasons.add(irrigationAvailable
					? "Low water crop fits irrigated or rainfed plots"
					: "Well suited for rainfed / low-water conditions");
		} else {
			score += irrigationAvailable ? 25 : 15;
			reasons.add(irrigationAvailable
					? "Moderate water need fits irrigated plots"
					: "Moderate water need; protective irrigation recommended in dry spells");
		}

		// 3. Season fit (up to 25 pts)
		String cropSeason = nonBlank(crop.getSeason(), "Kharif");
		if (cropSeason.equalsIgnoreCase(seasonUsed) || "Annual".equalsIgnoreCase(cropSeason)) {
			score += 25;
			reasons.add("Suited for " + seasonUsed + " season");
		} else {
			score += 5;
			reasons.add("Best sown in " + cropSeason + " season");
		}

		// 4. Temperature fit (up to 15 pts)
		Integer minT = crop.getMinTempCelsius();
		Integer maxT = crop.getMaxTempCelsius();
		if (currentTemp == null || minT == null || maxT == null) {
			score += 8;
			if (minT != null && maxT != null) {
				reasons.add("Optimal temperature range: " + minT + "°C–" + maxT + "°C");
			}
		} else {
			double temp = currentTemp.doubleValue();
			if (temp >= minT && temp <= maxT) {
				score += 15;
				reasons.add("Current temperature (" + Math.round(temp) + "°C) fits " + minT + "–" + maxT + "°C range");
			} else if (temp >= minT - 3 && temp <= maxT + 3) {
				score += 8;
				reasons.add("Current temperature (" + Math.round(temp) + "°C) is near " + minT + "–" + maxT + "°C range");
			} else {
				reasons.add("Current temperature (" + Math.round(temp) + "°C) is outside ideal " + minT + "–" + maxT + "°C range");
			}
		}

		int boundedScore = Math.max(0, Math.min(100, score));
		String matchLevel = boundedScore >= 75 ? "HIGH" : (boundedScore >= 50 ? "MEDIUM" : "LOW");

		return new CropRecommendationDto(
				crop.getId(),
				crop.getNameEn(),
				crop.getNameKn(),
				crop.getCategory(),
				crop.getSeason(),
				crop.getDurationDays(),
				crop.getWaterRequirement(),
				crop.getSuitableSoilTypes(),
				crop.getMinTempCelsius(),
				crop.getMaxTempCelsius(),
				boundedScore,
				matchLevel,
				reasons,
				crop.getFertilizerGuidance(),
				crop.getIrrigationGuidance()
		);
	}

	private boolean matchesSoil(String suitableSoilTypes, String farmerSoil) {
		if (!StringUtils.hasText(suitableSoilTypes) || !StringUtils.hasText(farmerSoil)) {
			return false;
		}
		String target = farmerSoil.trim().toLowerCase(Locale.ROOT);
		String hay = suitableSoilTypes.toLowerCase(Locale.ROOT);
		if (hay.contains(target)) {
			return true;
		}
		String primaryWord = target.split("\\s+")[0];
		return primaryWord.length() >= 3 && hay.contains(primaryWord);
	}

	private String resolveSoilType(String override, List<Farm> farms, FarmerProfile profile) {
		if (StringUtils.hasText(override)) {
			return override.trim();
		}
		if (farms != null) {
			for (Farm f : farms) {
				if (StringUtils.hasText(f.getSoilType())) {
					return f.getSoilType().trim();
				}
			}
		}
		if (profile != null && StringUtils.hasText(profile.getPrimarySoilType())) {
			return profile.getPrimarySoilType().trim();
		}
		return null;
	}

	private boolean resolveIrrigation(Boolean override, List<Farm> farms, FarmerProfile profile) {
		if (override != null) {
			return override;
		}
		if (farms != null) {
			for (Farm f : farms) {
				if (StringUtils.hasText(f.getWaterSource())
						&& !"RAINFED".equalsIgnoreCase(f.getWaterSource().trim())) {
					return true;
				}
			}
		}
		return profile != null && profile.isIrrigationAccess();
	}

	private String resolveSeason(String override) {
		if (StringUtils.hasText(override)) {
			return override.trim();
		}
		Month m = DateTimeUtils.todayIst().getMonth();
		return switch (m) {
			case JUNE, JULY, AUGUST, SEPTEMBER, OCTOBER -> "Kharif";
			case NOVEMBER, DECEMBER, JANUARY, FEBRUARY -> "Rabi";
			case MARCH, APRIL, MAY -> "Summer";
		};
	}

	private LocationPair resolveLocation(List<Farm> farms, FarmerProfile profile) {
		if (profile != null && StringUtils.hasText(profile.getDistrict())) {
			String st = StringUtils.hasText(profile.getState()) ? profile.getState().trim() : "Karnataka";
			return new LocationPair(st, profile.getDistrict().trim());
		}
		if (farms != null) {
			for (Farm f : farms) {
				if (StringUtils.hasText(f.getDistrict())) {
					String st = StringUtils.hasText(f.getState()) ? f.getState().trim() : "Karnataka";
					return new LocationPair(st, f.getDistrict().trim());
				}
			}
		}
		String fallbackState = (profile != null && StringUtils.hasText(profile.getState()))
				? profile.getState().trim()
				: "Karnataka";
		return new LocationPair(fallbackState, null);
	}

	private String nonBlank(String val, String fallback) {
		return StringUtils.hasText(val) ? val.trim() : fallback;
	}

	private record LocationPair(String state, String district) {
	}
}
