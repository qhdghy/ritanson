package com.ritanson.controller;

import com.ritanson.entity.Prize;
import com.ritanson.repository.PrizeRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/prizes")
public class PrizeController {

    private final PrizeRepository prizeRepository;

    public PrizeController(PrizeRepository prizeRepository) {
        this.prizeRepository = prizeRepository;
    }

    @GetMapping("/byIds")
    public Map<String, Object> byIds(@RequestParam String ids) {
        List<Long> idList = Arrays.stream(ids.split(","))
                .filter(s -> !s.isBlank())
                .map(Long::valueOf)
                .collect(Collectors.toList());
        List<Prize> prizes = prizeRepository.findAllById(idList);
        Map<Long, Map<String, Object>> map = new HashMap<>();
        for (Prize p : prizes) {
            Map<String, Object> v = new HashMap<>();
            v.put("id", p.getId());
            v.put("name", p.getName());
            v.put("icon_url", p.getIconUrl());
            v.put("rarity", p.getRarity());
            map.put(p.getId(), v);
        }
        return Map.of("code", 0, "msg", "success", "data", map);
    }
}


