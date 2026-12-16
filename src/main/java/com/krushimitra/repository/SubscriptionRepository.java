package com.krushimitra.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.constants.SubscriptionStatus;
import com.krushimitra.entity.Subscription;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

	long countByStatus(SubscriptionStatus status);

	long countByTenantIdAndStatus(Long tenantId, SubscriptionStatus status);

	@EntityGraph(attributePaths = { "tenant", "plan" })
	Page<Subscription> findAllByTenantIdOrderByEndDateAsc(Long tenantId, Pageable pageable);

	@EntityGraph(attributePaths = { "tenant", "plan" })
	Page<Subscription> findAllByOrderByEndDateAsc(Pageable pageable);

	@EntityGraph(attributePaths = { "tenant", "plan" })
	Optional<Subscription> findTopByTenantIdOrderByEndDateDescIdDesc(Long tenantId);

	Optional<Subscription> findTopByTenantIdAndStatusInOrderByEndDateDescIdDesc(
			Long tenantId, Collection<SubscriptionStatus> statuses);

	@EntityGraph(attributePaths = { "tenant", "plan" })
	List<Subscription> findAllByStatusInAndEndDateBefore(
			Collection<SubscriptionStatus> statuses, LocalDate date);

	@EntityGraph(attributePaths = { "tenant", "plan" })
	List<Subscription> findAllByStatusInAndEndDateBetweenAndExpiryReminderSentAtIsNull(
			Collection<SubscriptionStatus> statuses, LocalDate fromDate, LocalDate toDate);
}
