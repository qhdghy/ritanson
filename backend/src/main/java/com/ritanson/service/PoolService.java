package com.ritanson.service;

import com.ritanson.entity.Pool;
import com.ritanson.repository.PoolRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PoolService {
    private final PoolRepository poolRepository;

    public PoolService(PoolRepository poolRepository) {
        this.poolRepository = poolRepository;
    }

    public List<Pool> listByType(String type) {
        return poolRepository.findAllByTypeAndStatusOrderBySortOrderAsc(type, 1);
    }
}
