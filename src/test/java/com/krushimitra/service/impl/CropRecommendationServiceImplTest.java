package com.krushimitra.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.krushimitra.entity.Crop;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmerProfile;
import com.krushimitra.entity.WeatherRecord;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.CropRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerProfileRepository;
import com.krushimitra.repository.WeatherRecordRepository;

@ExtendWith(MockitoExtension.class)
class CropRecommendationServiceImplTest {

	@Mock private CropRepository cropRepository;
	@Mock private FarmerProfileRepository farmerProfileRepository;
	@Mock private FarmRepository farmRepository;
	@Mock private WeatherRecordRepository weatherRecordRepository;
	@Mock private TenantIsolationGuard tenantIsolationGuard;

	private CropRecommendationServiceImpl service;

	@BeforeEach
	void setUp() {
		when(tenantIsolationGuard.requireCurrentTenantId()).thenReturn(1L);
		service = new CropRecommendationServiceImpl(
				cropRepository,
				farmerProfileRepository,
				farmRepository,
				weatherRecordRepository,
				tenantIsolationGuard
		);
	}

	@Test
	void ranksMatchingSoilWaterSeasonAndTemperatureHighest() {
		FarmerProfile profile = new FarmerProfile();
		profile.setDistrict("Mandya");
		profile.setState("Karnataka");
		profile.setPrimarySoilType("Red Loam");
		profile.setIrrigationAccess(false);

		WeatherRecord weather = new WeatherRecord();
		weather.setTemperatureCelsius(new BigDecimal("28.0"));

		Crop ragi = buildCrop(1L, "Ragi (Finger Millet)", "Kharif", "Red Loam, Sandy Loam", "Low to Medium", 20, 34);
		Crop paddy = buildCrop(2L, "Paddy (Rice)", "Kharif", "Clay Loam, Alluvial", "High", 22, 36);
		Crop jowar = buildCrop(3L, "Jowar (Sorghum)", "Rabi", "Black Cotton, Medium Loam", "Low", 18, 35);

		when(farmerProfileRepository.findByUserIdAndTenantId(10L, 1L)).thenReturn(Optional.of(profile));
		when(farmRepository.findAllByTenantIdAndFarmerIdAndArchivedFalseOrderByCreatedAtDesc(1L, 10L))
				.thenReturn(List.of());
		when(weatherRecordRepository.findTopByStateIgnoreCaseAndDistrictIgnoreCaseOrderByRecordedAtDesc("Karnataka", "Mandya"))
				.thenReturn(Optional.of(weather));
		when(cropRepository.findAvailableCropsForTenant(1L)).thenReturn(List.of(paddy, jowar, ragi));

		var result = service.getRecommendations(10L, "Kharif", null, null);

		assertThat(result.soilTypeUsed()).isEqualTo("Red Loam");
		assertThat(result.irrigationAvailable()).isFalse();
		assertThat(result.recommendations()).hasSize(3);
		assertThat(result.recommendations().get(0).nameEn()).isEqualTo("Ragi (Finger Millet)");
		assertThat(result.recommendations().get(0).matchScore()).isEqualTo(100);
		assertThat(result.recommendations().get(0).matchLevel()).isEqualTo("HIGH");
	}

	@Test
	void handlesNullProfileAndNullWeatherGracefullyUsingFarmContext() {
		Farm farm = new Farm();
		farm.setDistrict("Belagavi");
		farm.setState("Karnataka");
		farm.setSoilType("Black Cotton");
		farm.setWaterSource("Borewell");

		Crop tur = buildCrop(4L, "Tur", "Kharif", "Black Cotton, Red Loam", "Low", 20, 35);

		when(farmerProfileRepository.findByUserIdAndTenantId(10L, 1L)).thenReturn(Optional.empty());
		when(farmRepository.findAllByTenantIdAndFarmerIdAndArchivedFalseOrderByCreatedAtDesc(1L, 10L))
				.thenReturn(List.of(farm));
		when(weatherRecordRepository.findTopByStateIgnoreCaseAndDistrictIgnoreCaseOrderByRecordedAtDesc(anyString(), anyString()))
				.thenReturn(Optional.empty());
		when(cropRepository.findAvailableCropsForTenant(1L)).thenReturn(List.of(tur));

		var result = service.getRecommendations(10L, "Kharif", null, null);

		assertThat(result.soilTypeUsed()).isEqualTo("Black Cotton");
		assertThat(result.irrigationAvailable()).isTrue();
		assertThat(result.observedTempCelsius()).isNull();
		assertThat(result.recommendations()).hasSize(1);
		assertThat(result.recommendations().get(0).matchScore()).isGreaterThanOrEqualTo(75);
	}

	private Crop buildCrop(
			Long id, String name, String season, String soils, String water, Integer minT, Integer maxT) {
		Crop c = new Crop();
		c.setId(id);
		c.setNameEn(name);
		c.setCategory("Grain");
		c.setSeason(season);
		c.setDurationDays(115);
		c.setSuitableSoilTypes(soils);
		c.setWaterRequirement(water);
		c.setMinTempCelsius(minT);
		c.setMaxTempCelsius(maxT);
		return c;
	}
}
