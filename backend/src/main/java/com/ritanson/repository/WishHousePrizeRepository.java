package com.ritanson.repository;

import com.ritanson.entity.WishHousePrize;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WishHousePrizeRepository extends JpaRepository<WishHousePrize, Long> {
    List<WishHousePrize> findAllByHouseIdOrderBySortOrderAsc(Long houseId);
}

