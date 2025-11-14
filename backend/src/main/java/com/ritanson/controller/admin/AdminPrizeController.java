package com.ritanson.controller.admin;

import com.ritanson.entity.Prize;
import com.ritanson.repository.PrizeRepository;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin/prizes")
public class AdminPrizeController {

    private final PrizeRepository prizeRepository;

    public AdminPrizeController(PrizeRepository prizeRepository) {
        this.prizeRepository = prizeRepository;
    }

    @GetMapping
    public Page<Prize> list(@RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "20") int size,
                            @RequestParam(required = false) String q) {
        Page<Prize> p = prizeRepository.findAll(PageRequest.of(page, size));
        if (q == null || q.isBlank()) return p;
        List<Prize> filtered = p.getContent().stream()
                .filter(x -> (x.getName() != null && x.getName().toLowerCase().contains(q.toLowerCase())))
                .collect(Collectors.toList());
        return new PageImpl<>(filtered, p.getPageable(), filtered.size());
    }

    @PostMapping
    public Prize create(@RequestBody Prize body) {
        if (body.getTypeId() == null) body.setTypeId(3);
        if (body.getCreatedAt() == null) body.setCreatedAt(java.time.LocalDateTime.now());
        body.setUpdatedAt(java.time.LocalDateTime.now());
        validatePrize(body);
        return prizeRepository.save(body);
    }

    @PutMapping("/{id}")
    public Prize update(@PathVariable Long id, @RequestBody Prize body) {
        body.setId(id);
        Prize origin = prizeRepository.findById(id).orElse(null);
        // 兼容部分更新：未传字段沿用原值
        if (origin != null) {
            if (body.getName() == null) body.setName(origin.getName());
            if (body.getRarity() == null) body.setRarity(origin.getRarity());
            if (body.getIconUrl() == null) body.setIconUrl(origin.getIconUrl());
            if (body.getCreatedAt() == null) body.setCreatedAt(origin.getCreatedAt());
            if (body.getTypeId() == null) body.setTypeId(origin.getTypeId());
        }
        body.setUpdatedAt(java.time.LocalDateTime.now());
        validatePrize(body);
        return prizeRepository.save(body);
    }

    private void validatePrize(Prize p) {
        if (p.getName() == null || p.getName().trim().isEmpty()) {
            throw new com.ritanson.common.BusinessException(4001, "奖品名称不能为空");
        }
        if (p.getName().length() > 100) {
            throw new com.ritanson.common.BusinessException(4002, "奖品名称长度不能超过100字符");
        }
        if (p.getRarity() == null || !java.util.Arrays.asList("legendary", "epic", "rare", "common").contains(p.getRarity())) {
            throw new com.ritanson.common.BusinessException(4003, "稀有度必须是 legendary/epic/rare/common 之一");
        }
        if (p.getIconUrl() != null && !p.getIconUrl().isEmpty()) {
            if (p.getIconUrl().length() > 500) {
                throw new com.ritanson.common.BusinessException(4004, "图标URL长度不能超过500字符");
            }
            if (!p.getIconUrl().matches("^https?://.*")) {
                throw new com.ritanson.common.BusinessException(4005, "图标URL必须是 http(s) 协议");
            }
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        prizeRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> exportCsv() {
        List<Prize> list = prizeRepository.findAll();
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("id,name,rarity,icon_url\n");
        for (Prize p : list) {
            sb.append(p.getId()==null?"":p.getId()).append(',')
              .append(safe(p.getName())).append(',')
              .append(safe(p.getRarity())).append(',')
              .append(safe(p.getIconUrl())).append('\n');
        }
        byte[] data = sb.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=prizes.csv")
                .body(data);
    }

    @PostMapping(value = "/import/preview", consumes = "text/plain")
    public ResponseEntity<?> importPreview(@RequestBody String content) {
        if (content == null || content.isBlank()) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", "内容为空"));
        }
        String[] lines = content.split("\r?\n");
        int start = 0;
        if (lines.length > 0 && lines[0].toLowerCase().contains("name")) start = 1;
        java.util.List<java.util.Map<String, Object>> items = new java.util.ArrayList<>();
        for (int i = start; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            String[] cols = line.split(",");
            java.util.Map<String, Object> item = new java.util.HashMap<>();
            item.put("row", i + 1);
            java.util.List<String> errors = new java.util.ArrayList<>();
            if (cols.length < 2 || (cols[1] == null || cols[1].trim().isEmpty())) {
                errors.add("名称不能为空");
            } else if (cols[1].length() > 100) {
                errors.add("名称长度超过100字符");
            }
            if (cols.length >= 3 && cols[2] != null && !cols[2].isEmpty()) {
                if (!java.util.Arrays.asList("legendary", "epic", "rare", "common").contains(cols[2])) {
                    errors.add("稀有度必须是 legendary/epic/rare/common");
                }
            } else {
                errors.add("稀有度不能为空");
            }
            if (cols.length >= 4 && cols[3] != null && !cols[3].isEmpty()) {
                if (cols[3].length() > 500) {
                    errors.add("图标URL长度超过500字符");
                }
                if (!cols[3].matches("^https?://.*")) {
                    errors.add("图标URL必须是 http(s) 协议");
                }
            }
            item.put("errors", errors);
            item.put("data", java.util.Map.of(
                "id", cols.length >= 1 && isNum(cols[0]) ? cols[0] : "",
                "name", cols.length >= 2 ? cols[1] : "",
                "rarity", cols.length >= 3 ? cols[2] : "",
                "iconUrl", cols.length >= 4 ? cols[3] : ""
            ));
            items.add(item);
        }
        return ResponseEntity.ok(java.util.Map.of("items", items));
    }

    @PostMapping(value = "/import", consumes = "text/plain")
    public ResponseEntity<?> importCsv(@RequestBody String content) {
        if (content == null || content.isBlank()) return ResponseEntity.badRequest().build();
        String[] lines = content.split("\r?\n");
        int start = 0;
        if (lines.length>0 && lines[0].toLowerCase().contains("name")) start = 1; // 跳过表头
        for (int i=start;i<lines.length;i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            String[] cols = line.split(",");
            Prize p = new Prize();
            if (cols.length>=1 && isNum(cols[0])) p.setId(Long.valueOf(cols[0]));
            if (cols.length>=2) p.setName(cols[1]);
            if (cols.length>=3) p.setRarity(cols[2]);
            if (cols.length>=4) p.setIconUrl(cols[3]);
            try {
                validatePrize(p);
                prizeRepository.save(p);
            } catch (com.ritanson.common.BusinessException e) {
                throw new com.ritanson.common.BusinessException(e.getCode(), String.format("第%d行: %s", i+1, e.getMessage()));
            }
        }
        return ResponseEntity.ok().build();
    }

    private static boolean isNum(String s){ try { Long.parseLong(s); return true; } catch(Exception e){ return false; } }
    private static String safe(String s){ return s==null?"":s.replace(","," "); }
}


