package com.krushimitra.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.entity.MarketLocation;

public interface MarketLocationRepository extends JpaRepository<MarketLocation, Long> {

	Optional<MarketLocation> findByStateIgnoreCaseAndDistrictIgnoreCaseAndMarketNameIgnoreCase(
			String state, String district, String marketName);

	@Query("SELECT DISTINCT m.state FROM MarketLocation m WHERE m.active = true ORDER BY m.state ASC")
	List<String> findDistinctActiveStates();

	@Query("""
			SELECT DISTINCT m.district FROM MarketLocation m
			WHERE m.active = true AND (:state IS NULL OR :state = '' OR LOWER(m.state) = LOWER(:state))
			ORDER BY m.district ASC
			""")
	List<String> findDistinctDistrictsByState(@Param("state") String state);

	@Query("""
			SELECT m FROM MarketLocation m
			WHERE m.active = true
			  AND (:state IS NULL OR :state = '' OR LOWER(m.state) = LOWER(:state))
			  AND (:district IS NULL OR :district = '' OR LOWER(m.district) = LOWER(:district))
			ORDER BY m.marketName ASC
			""")
	List<MarketLocation> findMarketsByStateAndDistrict(
			@Param("state") String state,
			@Param("district") String district);
}
