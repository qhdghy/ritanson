package com.ritanson.repository;

import com.ritanson.entity.DrawOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.time.LocalDateTime;

@Repository
public interface DrawOrderRepository extends JpaRepository<DrawOrder, Long> {
    Optional<DrawOrder> findByOrderNo(String orderNo);
    Optional<DrawOrder> findByIdempotencyKey(String idempotencyKey);
    long countByUserIdAndCreatedAtAfter(Long userId, LocalDateTime start);
}


