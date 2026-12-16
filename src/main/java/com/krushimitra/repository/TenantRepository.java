package com.krushimitra.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.constants.TenantStatus;
import com.krushimitra.entity.Tenant;

public interface TenantRepository extends JpaRepository<Tenant, Long> {

	Optional<Tenant> findByCodeIgnoreCase(String code);

	boolean existsByCodeIgnoreCase(String code);

	long countByStatus(TenantStatus status);

	Page<Tenant> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
