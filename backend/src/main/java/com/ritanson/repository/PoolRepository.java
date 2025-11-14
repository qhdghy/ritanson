package com.ritanson.repository;

import com.ritanson.entity.Pool;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PoolRepository extends JpaRepository<Pool, Long> {
    List<Pool> findAllByTypeAndStatusOrderBySortOrderAsc(String type, Integer status);
}
