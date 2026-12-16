package com.krushimitra.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.entity.MarketPrice;

public interface MarketPriceRepository extends JpaRepository<MarketPrice, Long> {

	List<MarketPrice> findByMarketLocationStateIgnoreCaseOrderByPriceDateDescSourceUpdatedAtDesc(
			String state, Pageable pageable);

	List<MarketPrice> findAllByOrderByPriceDateDescSourceUpdatedAtDesc(Pageable pageable);

	Optional<MarketPrice> findBySourceRecordKey(String sourceRecordKey);

	@Query(
			value = """
					SELECT mp FROM MarketPrice mp
					JOIN FETCH mp.marketLocation ml
					JOIN FETCH mp.commodity c
					WHERE (:state IS NULL OR :state = '' OR LOWER(ml.state) = LOWER(:state))
					  AND (:district IS NULL OR :district = '' OR LOWER(ml.district) = LOWER(:district))
					  AND (:marketId IS NULL OR ml.id = :marketId)
					  AND (:commodity IS NULL OR :commodity = ''
					       OR LOWER(c.nameEn) LIKE LOWER(CONCAT('%', :commodity, '%'))
					       OR LOWER(COALESCE(c.nameKn, '')) LIKE LOWER(CONCAT('%', :commodity, '%')))
					  AND (:priceDate IS NULL OR mp.priceDate = :priceDate)
					""",
			countQuery = """
					SELECT COUNT(mp) FROM MarketPrice mp
					JOIN mp.marketLocation ml
					JOIN mp.commodity c
					WHERE (:state IS NULL OR :state = '' OR LOWER(ml.state) = LOWER(:state))
					  AND (:district IS NULL OR :district = '' OR LOWER(ml.district) = LOWER(:district))
					  AND (:marketId IS NULL OR ml.id = :marketId)
					  AND (:commodity IS NULL OR :commodity = ''
					       OR LOWER(c.nameEn) LIKE LOWER(CONCAT('%', :commodity, '%'))
					       OR LOWER(COALESCE(c.nameKn, '')) LIKE LOWER(CONCAT('%', :commodity, '%')))
					  AND (:priceDate IS NULL OR mp.priceDate = :priceDate)
					"""
	)
	Page<MarketPrice> searchMarketPrices(
			@Param("state") String state,
			@Param("district") String district,
			@Param("marketId") Long marketId,
			@Param("commodity") String commodity,
			@Param("priceDate") LocalDate priceDate,
			Pageable pageable
	);

	@Query("""
			SELECT mp FROM MarketPrice mp
			JOIN FETCH mp.marketLocation ml
			JOIN FETCH mp.commodity c
			WHERE LOWER(c.nameEn) LIKE LOWER(CONCAT('%', :commodity, '%'))
			  AND (:state IS NULL OR :state = '' OR LOWER(ml.state) = LOWER(:state))
			ORDER BY mp.priceDate DESC, mp.modalPrice DESC
			""")
	List<MarketPrice> findForMarketComparison(
			@Param("commodity") String commodity,
			@Param("state") String state,
			Pageable pageable
	);

	@Query("""
			SELECT mp FROM MarketPrice mp
			JOIN FETCH mp.marketLocation ml
			JOIN FETCH mp.commodity c
			WHERE (:commodity IS NULL OR :commodity = ''
			       OR LOWER(c.nameEn) LIKE LOWER(CONCAT('%', :commodity, '%')))
			  AND (:state IS NULL OR :state = '' OR LOWER(ml.state) = LOWER(:state))
			  AND mp.priceDate >= :fromDate
			  AND mp.priceDate <= :toDate
			ORDER BY mp.priceDate ASC, mp.modalPrice DESC
			""")
	List<MarketPrice> findPriceHistory(
			@Param("commodity") String commodity,
			@Param("state") String state,
			@Param("fromDate") LocalDate fromDate,
			@Param("toDate") LocalDate toDate
	);
}
