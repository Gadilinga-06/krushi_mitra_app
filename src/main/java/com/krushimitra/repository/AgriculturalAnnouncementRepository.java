package com.krushimitra.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.krushimitra.entity.AgriculturalAnnouncement;

public interface AgriculturalAnnouncementRepository extends JpaRepository<AgriculturalAnnouncement, Long> {

	@Query("""
			SELECT a FROM AgriculturalAnnouncement a
			WHERE a.active = true AND (a.tenantId IS NULL OR a.tenantId = :tenantId)
			ORDER BY a.publishedAt DESC
			""")
	List<AgriculturalAnnouncement> findActiveForTenant(@Param("tenantId") Long tenantId, Pageable pageable);

	@Query("""
			SELECT a FROM AgriculturalAnnouncement a
			WHERE (a.tenantId IS NULL OR a.tenantId = :tenantId)
			ORDER BY a.publishedAt DESC
			""")
	Page<AgriculturalAnnouncement> findManageableForTenant(@Param("tenantId") Long tenantId, Pageable pageable);
}
