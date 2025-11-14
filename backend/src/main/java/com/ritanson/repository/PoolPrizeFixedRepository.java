package com.ritanson.repository;

import com.ritanson.entity.PoolPrizeFixed;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PoolPrizeFixedRepository extends JpaRepository<PoolPrizeFixed, Long> {

    List<PoolPrizeFixed> findAllByPoolIdAndStockLeftGreaterThanOrderByIdAsc(Long poolId, Integer stockLeft);

    @Modifying
    @Query("update PoolPrizeFixed p set p.stockLeft = p.stockLeft - 1 where p.id = :id and p.stockLeft > 0")
    int decrementStockSafely(@Param("id") Long id);
}


