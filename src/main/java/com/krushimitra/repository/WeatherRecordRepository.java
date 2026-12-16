package com.krushimitra.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.entity.WeatherRecord;

public interface WeatherRecordRepository extends JpaRepository<WeatherRecord, Long> {

	Optional<WeatherRecord> findTopByStateIgnoreCaseAndDistrictIgnoreCaseOrderByRecordedAtDesc(
			String state, String district);

	Optional<WeatherRecord> findTopByOrderByRecordedAtDesc();

	Optional<WeatherRecord> findTopByStateIgnoreCaseAndDistrictIgnoreCaseAndRecordTypeOrderByRecordedAtDesc(
			String state, String district, String recordType);

	List<WeatherRecord> findAllByStateIgnoreCaseAndDistrictIgnoreCaseAndRecordTypeAndForecastDateGreaterThanEqualOrderByForecastDateAsc(
			String state, String district, String recordType, LocalDate fromDate);

	List<WeatherRecord> findTop5ByStateIgnoreCaseAndDistrictIgnoreCaseAndAlertTrueAndForecastDateGreaterThanEqualOrderByRecordedAtDesc(
			String state, String district, LocalDate fromDate);

	Optional<WeatherRecord> findBySourceProviderAndLocationKeyAndRecordTypeAndForecastDate(
			String sourceProvider, String locationKey, String recordType, LocalDate forecastDate);

	List<WeatherRecord> findTop30ByStateIgnoreCaseAndDistrictIgnoreCaseOrderByRecordedAtDesc(
			String state, String district);
}
