package com.ritanson.repository;

import com.ritanson.entity.Banner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BannerRepository extends JpaRepository<Banner, Long> {
    List<Banner> findAllByStatusOrderBySortOrderAsc(Integer status);
}
