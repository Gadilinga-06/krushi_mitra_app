package com.krushimitra.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

	List<Notification> findTop10ByTenantIdAndUserIdOrderByCreatedAtDesc(Long tenantId, Long userId);

	long countByTenantIdAndUserIdAndReadFalse(Long tenantId, Long userId);

	Optional<Notification> findByIdAndTenantIdAndUserId(Long id, Long tenantId, Long userId);

	boolean existsByTenantIdAndUserIdAndNotificationTypeAndTitleAndCreatedAtAfter(
			Long tenantId, Long userId, String notificationType, String title, Instant createdAfter);

	boolean existsByTenantIdAndUserIdAndNotificationTypeAndActionUrl(
			Long tenantId, Long userId, String notificationType, String actionUrl);

	@Query("""
			SELECT n FROM Notification n
			WHERE n.tenantId = :tenantId
			  AND n.user.id = :userId
			  AND (:category IS NULL OR :category = '' OR n.category = :category)
			  AND (:readFilter IS NULL OR n.read = :readFilter)
			  AND (:fromInstant IS NULL OR n.createdAt >= :fromInstant)
			  AND (:toInstant IS NULL OR n.createdAt <= :toInstant)
			ORDER BY n.createdAt DESC
			""")
	Page<Notification> findFilteredForUser(
			@Param("tenantId") Long tenantId,
			@Param("userId") Long userId,
			@Param("category") String category,
			@Param("readFilter") Boolean readFilter,
			@Param("fromInstant") Instant fromInstant,
			@Param("toInstant") Instant toInstant,
			Pageable pageable
	);

	@Modifying
	@Query("""
			UPDATE Notification n SET n.read = true
			WHERE n.tenantId = :tenantId AND n.user.id = :userId AND n.read = false
			""")
	int markAllReadForUser(@Param("tenantId") Long tenantId, @Param("userId") Long userId);
}
