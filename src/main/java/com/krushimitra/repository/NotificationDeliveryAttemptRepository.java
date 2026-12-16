package com.krushimitra.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.entity.NotificationDeliveryAttempt;

public interface NotificationDeliveryAttemptRepository extends JpaRepository<NotificationDeliveryAttempt, Long> {

	@Query("""
			SELECT a FROM NotificationDeliveryAttempt a
			JOIN FETCH a.notification n
			JOIN FETCH n.user u
			WHERE a.status = 'FAILED'
			  AND a.attemptCount < a.maxAttempts
			  AND (a.nextRetryAt IS NULL OR a.nextRetryAt <= :now)
			""")
	List<NotificationDeliveryAttempt> findRetryableAttempts(@Param("now") Instant now);
}
