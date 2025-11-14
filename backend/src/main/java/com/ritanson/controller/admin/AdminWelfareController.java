package com.ritanson.controller.admin;

import com.ritanson.entity.WelfareActivity;
import com.ritanson.entity.WelfareItem;
import com.ritanson.entity.WelfareMallItem;
import com.ritanson.repository.WelfareActivityRepository;
import com.ritanson.repository.WelfareItemRepository;
import com.ritanson.repository.WelfareMallItemRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin/welfare")
public class AdminWelfareController {

    private final WelfareActivityRepository activityRepository;
    private final WelfareItemRepository itemRepository;
    private final WelfareMallItemRepository mallItemRepository;

    public AdminWelfareController(
            WelfareActivityRepository activityRepository,
            WelfareItemRepository itemRepository,
            WelfareMallItemRepository mallItemRepository) {
        this.activityRepository = activityRepository;
        this.itemRepository = itemRepository;
        this.mallItemRepository = mallItemRepository;
    }

    // ========== 福利活动管理 ==========
    @GetMapping("/activities")
    public Page<WelfareActivity> listActivities(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Integer status) {
        PageRequest pageable = PageRequest.of(page, size);
        Page<WelfareActivity> all = activityRepository.findAll(pageable);
        List<WelfareActivity> filtered = all.getContent().stream()
                .filter(a -> {
                    if (q != null && !q.isBlank() && 
                        (a.getTitle() == null || !a.getTitle().toLowerCase().contains(q.toLowerCase()))) {
                        return false;
                    }
                    if (type != null && !type.isBlank() && !type.equals(a.getType())) {
                        return false;
                    }
                    if (status != null && !status.equals(a.getStatus())) {
                        return false;
                    }
                    return true;
                })
                .collect(Collectors.toList());
        return new PageImpl<>(filtered, pageable, filtered.size());
    }

    @GetMapping("/activities/{id}")
    public WelfareActivity getActivity(@PathVariable Long id) {
        return activityRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("活动不存在"));
    }

    @PostMapping("/activities")
    public WelfareActivity createActivity(@RequestBody WelfareActivity body) {
        if (body.getStatus() == null) body.setStatus(1);
        if (body.getSortOrder() == null) body.setSortOrder(0);
        return activityRepository.save(body);
    }

    @PutMapping("/activities/{id}")
    public WelfareActivity updateActivity(@PathVariable Long id, @RequestBody WelfareActivity body) {
        WelfareActivity existing = activityRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("活动不存在"));
        existing.setTitle(body.getTitle());
        existing.setType(body.getType());
        existing.setDescription(body.getDescription());
        existing.setRuleConfig(body.getRuleConfig());
        existing.setCoverImage(body.getCoverImage());
        existing.setStatus(body.getStatus());
        existing.setStartTime(body.getStartTime());
        existing.setEndTime(body.getEndTime());
        existing.setSortOrder(body.getSortOrder());
        existing.setUpdatedAt(LocalDateTime.now());
        return activityRepository.save(existing);
    }

    @DeleteMapping("/activities/{id}")
    public ResponseEntity<?> deleteActivity(@PathVariable Long id) {
        activityRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    // ========== 福利活动奖品管理 ==========
    @GetMapping("/activities/{activityId}/items")
    public List<WelfareItem> listItems(@PathVariable Long activityId) {
        return itemRepository.findByActivityIdOrderBySortOrderAsc(activityId);
    }

    @PostMapping("/activities/{activityId}/items")
    public WelfareItem createItem(@PathVariable Long activityId, @RequestBody WelfareItem body) {
        body.setActivityId(activityId);
        if (body.getSortOrder() == null) body.setSortOrder(0);
        if (body.getClaimedQuantity() == null) body.setClaimedQuantity(0);
        return itemRepository.save(body);
    }

    @PutMapping("/items/{id}")
    public WelfareItem updateItem(@PathVariable Long id, @RequestBody WelfareItem body) {
        WelfareItem existing = itemRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("奖品不存在"));
        existing.setItemName(body.getItemName());
        existing.setItemImage(body.getItemImage());
        existing.setItemType(body.getItemType());
        existing.setItemValue(body.getItemValue());
        existing.setTotalQuantity(body.getTotalQuantity());
        existing.setSortOrder(body.getSortOrder());
        existing.setUpdatedAt(LocalDateTime.now());
        return itemRepository.save(existing);
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<?> deleteItem(@PathVariable Long id) {
        itemRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    // ========== 福利商城管理 ==========
    @GetMapping("/mall-items/{id}")
    public WelfareMallItem getMallItem(@PathVariable Long id) {
        return mallItemRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("商品不存在"));
    }

    @GetMapping("/mall-items")
    public Page<WelfareMallItem> listMallItems(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Integer status) {
        PageRequest pageable = PageRequest.of(page, size);
        if (status != null) {
            return new PageImpl<>(mallItemRepository.findByStatusOrderBySortOrderAsc(status), pageable, 
                    mallItemRepository.findByStatusOrderBySortOrderAsc(status).size());
        }
        Page<WelfareMallItem> all = mallItemRepository.findAll(pageable);
        if (q == null || q.isBlank()) return all;
        List<WelfareMallItem> filtered = all.getContent().stream()
                .filter(m -> m.getName() != null && m.getName().toLowerCase().contains(q.toLowerCase()))
                .collect(Collectors.toList());
        return new PageImpl<>(filtered, pageable, filtered.size());
    }

    @PostMapping("/mall-items")
    public WelfareMallItem createMallItem(@RequestBody WelfareMallItem body) {
        if (body.getStatus() == null) body.setStatus(1);
        if (body.getPriceCoin() == null) body.setPriceCoin(0L);
        if (body.getPricePoints() == null) body.setPricePoints(0L);
        if (body.getStock() == null) body.setStock(0);
        if (body.getSoldCount() == null) body.setSoldCount(0);
        if (body.getSortOrder() == null) body.setSortOrder(0);
        return mallItemRepository.save(body);
    }

    @PutMapping("/mall-items/{id}")
    public WelfareMallItem updateMallItem(@PathVariable Long id, @RequestBody WelfareMallItem body) {
        WelfareMallItem existing = mallItemRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("商品不存在"));
        existing.setName(body.getName());
        existing.setDescription(body.getDescription());
        existing.setImageUrl(body.getImageUrl());
        existing.setPriceCoin(body.getPriceCoin());
        existing.setPricePoints(body.getPricePoints());
        existing.setStock(body.getStock());
        existing.setStatus(body.getStatus());
        existing.setSortOrder(body.getSortOrder());
        existing.setUpdatedAt(LocalDateTime.now());
        return mallItemRepository.save(existing);
    }

    @DeleteMapping("/mall-items/{id}")
    public ResponseEntity<?> deleteMallItem(@PathVariable Long id) {
        mallItemRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }
}

