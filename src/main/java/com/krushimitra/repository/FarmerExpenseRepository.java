package com.krushimitra.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.entity.FarmerExpense;

public interface FarmerExpenseRepository extends JpaRepository<FarmerExpense, Long> {

	List<FarmerExpense> findTop15ByTenantIdAndFarmerIdOrderByTransactionDateDescCreatedAtDesc(
			Long tenantId, Long farmerId);

	List<FarmerExpense> findAllByTenantIdAndFarmerIdOrderByTransactionDateDesc(Long tenantId, Long farmerId);

	List<FarmerExpense> findAllByTenantIdAndFarmerIdAndFarmIdOrderByTransactionDateDesc(
			Long tenantId, Long farmerId, Long farmId);

	List<FarmerExpense> findAllByTenantIdAndFarmerIdAndCropCycleIdOrderByTransactionDateDesc(
			Long tenantId, Long farmerId, Long cropCycleId);

	Optional<FarmerExpense> findByIdAndTenantIdAndFarmerId(Long id, Long tenantId, Long farmerId);

	@Query("""
			SELECT e FROM FarmerExpense e
			LEFT JOIN FETCH e.farm f
			LEFT JOIN FETCH e.field fld
			LEFT JOIN FETCH e.cropCycle cc
			LEFT JOIN FETCH cc.crop c
			WHERE e.tenantId = :tenantId
			  AND e.farmer.id = :farmerId
			  AND (:entryType IS NULL OR :entryType = '' OR e.entryType = :entryType)
			  AND (:category IS NULL OR :category = '' OR UPPER(e.category) = UPPER(:category))
			  AND (:farmId IS NULL OR f.id = :farmId)
			  AND (:cropCycleId IS NULL OR cc.id = :cropCycleId)
			  AND (:fromDate IS NULL OR e.transactionDate >= :fromDate)
			  AND (:toDate IS NULL OR e.transactionDate <= :toDate)
			  AND (:search IS NULL OR :search = ''
			       OR LOWER(COALESCE(e.description, '')) LIKE LOWER(CONCAT('%', :search, '%'))
			       OR LOWER(e.category) LIKE LOWER(CONCAT('%', :search, '%'))
			       OR LOWER(COALESCE(e.counterpartyName, '')) LIKE LOWER(CONCAT('%', :search, '%')))
			ORDER BY e.transactionDate DESC, e.createdAt DESC
			""")
	List<FarmerExpense> findFilteredTransactions(
			@Param("tenantId") Long tenantId,
			@Param("farmerId") Long farmerId,
			@Param("entryType") String entryType,
			@Param("category") String category,
			@Param("farmId") Long farmId,
			@Param("cropCycleId") Long cropCycleId,
			@Param("fromDate") LocalDate fromDate,
			@Param("toDate") LocalDate toDate,
			@Param("search") String search
	);

	@Query("""
			SELECT COALESCE(SUM(e.amount), 0) FROM FarmerExpense e
			WHERE e.tenantId = :tenantId AND e.farmer.id = :farmerId AND e.entryType = :entryType
			""")
	BigDecimal sumByTenantAndFarmerAndEntryType(
			@Param("tenantId") Long tenantId,
			@Param("farmerId") Long farmerId,
			@Param("entryType") String entryType
	);
}
