package com.ritanson.repository;

import com.ritanson.entity.WelfareMallItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WelfareMallItemRepository extends JpaRepository<WelfareMallItem, Long> {
    List<WelfareMallItem> findByStatusOrderBySortOrderAsc(Integer status);
}

