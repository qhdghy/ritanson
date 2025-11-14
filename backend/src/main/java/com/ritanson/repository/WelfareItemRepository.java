package com.ritanson.repository;

import com.ritanson.entity.WelfareItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WelfareItemRepository extends JpaRepository<WelfareItem, Long> {
    List<WelfareItem> findByActivityIdOrderBySortOrderAsc(Long activityId);
}

