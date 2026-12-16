package com.krushimitra.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.entity.AiProviderConfig;

public interface AiProviderConfigRepository extends JpaRepository<AiProviderConfig, Long> {

	Optional<AiProviderConfig> findFirstByTenantIdOrderByIdDesc(Long tenantId);

	Optional<AiProviderConfig> findFirstByTenantIdIsNullOrderByIdDesc();
}
