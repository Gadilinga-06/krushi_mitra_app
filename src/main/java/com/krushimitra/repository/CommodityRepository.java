package com.krushimitra.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.entity.Commodity;

public interface CommodityRepository extends JpaRepository<Commodity, Long> {

	List<Commodity> findAllByOrderByNameEnAsc();

	Optional<Commodity> findByNameEnIgnoreCase(String nameEn);

	boolean existsByNameEnIgnoreCase(String nameEn);
}
