package com.ritanson.repository;

import com.ritanson.entity.RedeemRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RedeemRequestRepository extends JpaRepository<RedeemRequest, Long> {
    List<RedeemRequest> findAllByUserIdOrderByCreatedAtDesc(Long userId);
}

