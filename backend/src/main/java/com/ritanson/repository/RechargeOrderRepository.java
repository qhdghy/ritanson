package com.ritanson.repository;

import com.ritanson.entity.RechargeOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RechargeOrderRepository extends JpaRepository<RechargeOrder, Long> {
    Optional<RechargeOrder> findByOrderNo(String orderNo);
    Optional<RechargeOrder> findByTransactionId(String transactionId);
}

