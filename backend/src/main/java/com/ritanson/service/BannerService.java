package com.ritanson.service;

import com.ritanson.entity.Banner;
import com.ritanson.repository.BannerRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BannerService {
    private final BannerRepository bannerRepository;

    public BannerService(BannerRepository bannerRepository) {
        this.bannerRepository = bannerRepository;
    }

    public List<Banner> listActiveBanners() {
        return bannerRepository.findAllByStatusOrderBySortOrderAsc(1);
    }
}
