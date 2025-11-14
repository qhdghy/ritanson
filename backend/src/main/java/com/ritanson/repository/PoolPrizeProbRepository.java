package com.ritanson.repository;

import com.ritanson.entity.PoolPrizeProb;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PoolPrizeProbRepository extends JpaRepository<PoolPrizeProb, Long> {
    List<PoolPrizeProb> findAllByPoolIdAndIsActiveOrderByIdAsc(Long poolId, Integer isActive);
}


