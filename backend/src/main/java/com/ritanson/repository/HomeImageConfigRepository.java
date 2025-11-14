package com.ritanson.repository;

import com.ritanson.entity.HomeImageConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HomeImageConfigRepository extends JpaRepository<HomeImageConfig, Long> {
    List<HomeImageConfig> findAllByCategoryOrderBySortOrderAsc(String category);
    List<HomeImageConfig> findAllByCategoryAndSelectedOrderBySortOrderAsc(String category, Integer selected);
    HomeImageConfig findByCategoryAndImageUrl(String category, String imageUrl);
}

