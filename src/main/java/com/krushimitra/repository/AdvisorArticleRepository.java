package com.krushimitra.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.entity.AdvisorArticle;

public interface AdvisorArticleRepository extends JpaRepository<AdvisorArticle, Long> {

	Page<AdvisorArticle> findAllByTenantIdAndAdvisorIdOrderByCreatedAtDesc(
			Long tenantId, Long advisorId, Pageable pageable);

	List<AdvisorArticle> findTop5ByTenantIdAndPublishedTrueOrderByPublishedAtDesc(Long tenantId);
}
