package com.ritanson.repository;

import com.ritanson.entity.WalletLedger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WalletLedgerRepository extends JpaRepository<WalletLedger, Long>, JpaSpecificationExecutor<WalletLedger> {
    Optional<WalletLedger> findByOrderNo(String orderNo);
}


