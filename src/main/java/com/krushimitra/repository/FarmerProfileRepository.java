package com.krushimitra.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.entity.FarmerProfile;

public interface FarmerProfileRepository extends JpaRepository<FarmerProfile, Long> {

	Optional<FarmerProfile> findByUserIdAndTenantId(Long userId, Long tenantId);
}
