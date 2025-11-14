package com.ritanson.repository;

import com.ritanson.entity.DrawResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DrawResultRepository extends JpaRepository<DrawResult, Long>, JpaSpecificationExecutor<DrawResult> {
    List<DrawResult> findAllByOrderId(Long orderId);
    List<DrawResult> findAllByUserIdOrderByCreatedAtDesc(Long userId);
    List<DrawResult> findTop10ByPoolIdOrderByCreatedAtDesc(Long poolId);
    List<DrawResult> findTop10ByOrderByCreatedAtDesc();
}


