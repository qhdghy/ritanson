package com.ritanson.repository;

import com.ritanson.entity.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryRepository extends JpaRepository<Inventory, Long> {
    List<Inventory> findAllByUserIdAndStatusOrderByCreatedAtDesc(Long userId, Integer status);
    List<Inventory> findAllByUserIdOrderByCreatedAtDesc(Long userId);
    List<Inventory> findAllBySourceDrawIdIn(List<Long> drawIds);
}

