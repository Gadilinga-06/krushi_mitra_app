package com.krushimitra.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.entity.CropActivity;

public interface CropActivityRepository extends JpaRepository<CropActivity, Long> {

	@Query("""
			SELECT a FROM CropActivity a
			WHERE a.tenantId = :tenantId
			  AND a.cropCycle.farmer.id = :farmerId
			  AND a.status = 'PENDING'
			  AND a.scheduledDate >= :fromDate
			ORDER BY a.scheduledDate ASC
			""")
	List<CropActivity> findUpcomingActivitiesForFarmer(
			@Param("tenantId") Long tenantId,
			@Param("farmerId") Long farmerId,
			@Param("fromDate") LocalDate fromDate
	);

	List<CropActivity> findAllByTenantIdAndCropCycleIdOrderByScheduledDateAscCreatedAtAsc(
			Long tenantId, Long cropCycleId);

	Optional<CropActivity> findByIdAndTenantIdAndCropCycleFarmerId(
			Long id, Long tenantId, Long farmerId);

	@Query("""
			SELECT a FROM CropActivity a
			JOIN FETCH a.cropCycle cc
			JOIN FETCH cc.farmer
			JOIN FETCH cc.crop
			WHERE a.status = 'PENDING'
			  AND a.reminderEnabled = true
			  AND a.reminderSent = false
			  AND a.scheduledDate <= :dueDate
			""")
	List<CropActivity> findDueReminders(@Param("dueDate") LocalDate dueDate);
}
