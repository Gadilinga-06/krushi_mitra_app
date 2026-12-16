package com.krushimitra.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.entity.NotificationPreference;

public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, Long> {

	Optional<NotificationPreference> findByTenantIdAndUserId(Long tenantId, Long userId);
}
