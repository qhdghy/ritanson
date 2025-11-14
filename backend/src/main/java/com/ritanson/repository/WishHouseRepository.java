package com.ritanson.repository;

import com.ritanson.entity.WishHouse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WishHouseRepository extends JpaRepository<WishHouse, Long> {
    List<WishHouse> findAllByStatusOrderByCreatedAtDesc(Integer status);
    List<WishHouse> findAllByStatusInOrderByCreatedAtDesc(List<Integer> statuses);
}

