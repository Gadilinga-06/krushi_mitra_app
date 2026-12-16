package com.krushimitra.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.krushimitra.entity.MarketPriceAlert;

public interface MarketPriceAlertRepository extends JpaRepository<MarketPriceAlert, Long> {

	List<MarketPriceAlert> findAllByTenantIdAndFarmerIdOrderByCreatedAtDesc(Long tenantId, Long farmerId);

	Optional<MarketPriceAlert> findByIdAndTenantIdAndFarmerId(Long id, Long tenantId, Long farmerId);

	@Query("""
			SELECT a FROM MarketPriceAlert a
			JOIN FETCH a.farmer
			LEFT JOIN FETCH a.marketLocation
			WHERE a.active = true
			""")
	List<MarketPriceAlert> findAllActiveAlertsWithFarmerAndMarket();
}
