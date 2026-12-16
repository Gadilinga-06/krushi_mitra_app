package com.krushimitra.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.entity.SubscriptionPlan;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, Long> {

	List<SubscriptionPlan> findAllByOrderByMonthlyPriceAsc();

	List<SubscriptionPlan> findAllByActiveTrueOrderByMonthlyPriceAsc();

	Optional<SubscriptionPlan> findByCodeIgnoreCase(String code);

	boolean existsByCodeIgnoreCase(String code);
}
