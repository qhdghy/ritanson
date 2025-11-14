package com.ritanson.repository;

import com.ritanson.entity.WelfareActivity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface WelfareActivityRepository extends JpaRepository<WelfareActivity, Long> {
    List<WelfareActivity> findByStatusOrderBySortOrderAsc(Integer status);
    List<WelfareActivity> findByTypeAndStatusOrderBySortOrderAsc(String type, Integer status);
    
    @Query("SELECT w FROM WelfareActivity w WHERE w.status = 1 AND (w.startTime IS NULL OR w.startTime <= :now) AND (w.endTime IS NULL OR w.endTime >= :now) ORDER BY w.sortOrder ASC")
    List<WelfareActivity> findActiveActivities(LocalDateTime now);
}

