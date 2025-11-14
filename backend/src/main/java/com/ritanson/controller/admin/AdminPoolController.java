package com.ritanson.controller.admin;

import com.ritanson.entity.Pool;
import com.ritanson.entity.PoolPrizeFixed;
import com.ritanson.entity.PoolPrizeProb;
import com.ritanson.repository.PrizeRepository;
import com.ritanson.repository.PoolPrizeFixedRepository;
import com.ritanson.repository.PoolPrizeProbRepository;
import com.ritanson.repository.PoolRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin/pools")
public class AdminPoolController {

    private final PoolRepository poolRepository;
    private final PoolPrizeFixedRepository fixedRepository;
    private final PoolPrizeProbRepository probRepository;
    private final PrizeRepository prizeRepository;

    public AdminPoolController(PoolRepository poolRepository, PoolPrizeFixedRepository fixedRepository, PoolPrizeProbRepository probRepository, PrizeRepository prizeRepository) {
        this.poolRepository = poolRepository;
        this.fixedRepository = fixedRepository;
        this.probRepository = probRepository;
        this.prizeRepository = prizeRepository;
    }

    // Pool CRUD
    @GetMapping
    public Page<Pool> list(@RequestParam(defaultValue = "0") int page,
                           @RequestParam(defaultValue = "20") int size,
                           @RequestParam(required = false) String q,
                           @RequestParam(required = false) String type,
                           @RequestParam(required = false) Integer status) {
        Page<Pool> p = poolRepository.findAll(PageRequest.of(page, size));
        List<Pool> list = p.getContent();
        if (q != null && !q.isBlank()) {
            list = list.stream().filter(x-> x.getTitle()!=null && x.getTitle().toLowerCase().contains(q.toLowerCase())).collect(Collectors.toList());
        }
        if (type != null && !type.isBlank()) {
            list = list.stream().filter(x-> type.equalsIgnoreCase(x.getType())).collect(Collectors.toList());
        }
        if (status != null) {
            list = list.stream().filter(x-> status.equals(x.getStatus())).collect(Collectors.toList());
        }
        return new PageImpl<>(list, p.getPageable(), list.size());
    }

    @GetMapping("/{id}")
    public Pool getOne(@PathVariable Long id) {
        return poolRepository.findById(id).orElseThrow(() -> new com.ritanson.common.BusinessException(4005, "奖池不存在"));
    }

    @PostMapping
    public Pool create(@RequestBody Pool body) {
        if (body.getCreatedAt() == null) body.setCreatedAt(java.time.LocalDateTime.now());
        body.setUpdatedAt(java.time.LocalDateTime.now());
        validatePool(body);
        return poolRepository.save(body);
    }

    @PutMapping("/{id}")
    public Pool update(@PathVariable Long id, @RequestBody Pool body) {
        body.setId(id);
        Pool origin = poolRepository.findById(id).orElse(null);
        if (origin != null) {
            if (body.getTitle() == null) body.setTitle(origin.getTitle());
            if (body.getDescription() == null) body.setDescription(origin.getDescription());
            if (body.getType() == null) body.setType(origin.getType());
            if (body.getCoverImage() == null) body.setCoverImage(origin.getCoverImage());
            if (body.getStartTime() == null) body.setStartTime(origin.getStartTime());
            if (body.getEndTime() == null) body.setEndTime(origin.getEndTime());
            if (body.getStatus() == null) body.setStatus(origin.getStatus());
            if (body.getSortOrder() == null) body.setSortOrder(origin.getSortOrder());
            if (body.getCreatedAt() == null) body.setCreatedAt(origin.getCreatedAt());

            // 状态切换校验：已关闭(3)不可回到进行中(1)，结束(2)不可直接回到进行中(1)
            if (!origin.getStatus().equals(body.getStatus())) {
                Integer from = origin.getStatus();
                Integer to = body.getStatus();
                if ((from == 3 && to == 1) || (from == 2 && to == 1)) {
                    throw new com.ritanson.common.BusinessException(4011, "状态切换不允许：不可从已结束/已关闭切回进行中");
                }
            }
        }
        body.setUpdatedAt(java.time.LocalDateTime.now());
        validatePool(body);
        return poolRepository.save(body);
    }

    private void validatePool(Pool p) {
        if (p.getTitle() == null || p.getTitle().trim().isEmpty()) {
            throw new com.ritanson.common.BusinessException(4001, "奖池标题不能为空");
        }
        if (p.getTitle().length() > 200) {
            throw new com.ritanson.common.BusinessException(4002, "奖池标题长度不能超过200字符");
        }
        if (p.getType() == null || !java.util.Arrays.asList("fanfare", "infinite", "wish").contains(p.getType())) {
            throw new com.ritanson.common.BusinessException(4003, "类型必须是 fanfare/infinite/wish 之一");
        }
        if (p.getStatus() == null || p.getStatus() < 1 || p.getStatus() > 3) {
            throw new com.ritanson.common.BusinessException(4004, "状态必须是 1(进行中)/2(已结束)/3(已关闭)");
        }
        // 清理无效的coverImage：如果为空或不符合URL格式，设置为null
        if (p.getCoverImage() != null) {
            String cover = p.getCoverImage().trim();
            if (cover.isBlank() || !cover.matches("^https?://.*")) {
                p.setCoverImage(null);
            } else if (cover.length() > 500) {
                throw new com.ritanson.common.BusinessException(4005, "封面URL长度不能超过500字符");
            }
        }
        if (p.getStartTime() != null && p.getEndTime() != null) {
            if (p.getEndTime().isBefore(p.getStartTime())) {
                throw new com.ritanson.common.BusinessException(4008, "结束时间必须晚于开始时间");
            }
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) { poolRepository.deleteById(id); return ResponseEntity.ok().build(); }

    // Fixed inventory config (fanfare)
    @GetMapping("/{poolId}/fixed")
    public List<PoolPrizeFixed> fixedList(@PathVariable Long poolId) {
        return fixedRepository.findAll().stream().filter(f -> f.getPoolId().equals(poolId)).toList();
    }
    @GetMapping("/{poolId}/fixed/list")
    public ResponseEntity<java.util.Map<String, Object>> fixedListPaged(@PathVariable Long poolId,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "10") int size,
                                                              @RequestParam(required = false) Long prizeId,
                                                              @RequestParam(required = false) String grade) {
        List<PoolPrizeFixed> all = fixedRepository.findAll().stream().filter(f -> f.getPoolId().equals(poolId)).toList();
        if (prizeId != null) {
            all = all.stream().filter(x -> prizeId.equals(x.getPrizeId())).toList();
        }
        if (grade != null && !grade.isBlank()) {
            all = all.stream().filter(x -> grade.equalsIgnoreCase(x.getGrade())).toList();
        }
        int total = all.size();
        int from = Math.min(page * size, total);
        int to = Math.min(from + size, total);
        List<PoolPrizeFixed> content = all.subList(from, to);
        java.util.Map<String, Object> body = new java.util.HashMap<>();
        body.put("content", content);
        body.put("totalElements", total);
        return ResponseEntity.ok(body);
    }

    @PostMapping("/{poolId}/fixed")
    public PoolPrizeFixed fixedCreate(@PathVariable Long poolId, @RequestBody PoolPrizeFixed body) {
        // 业务存在性校验，避免外键错误
        if (!poolRepository.existsById(poolId)) {
            throw new com.ritanson.common.BusinessException(4005, "奖池不存在");
        }
        if (body.getPrizeId() != null && !prizeRepository.existsById(body.getPrizeId())) {
            throw new com.ritanson.common.BusinessException(4006, "奖品ID不存在");
        }
        if (body.getPrizeId() == null) {
            throw new com.ritanson.common.BusinessException(4001, "奖品ID不能为空");
        }
        if (body.getGrade() == null || body.getGrade().trim().isEmpty()) {
            throw new com.ritanson.common.BusinessException(4002, "等级不能为空");
        }
        if (body.getStockTotal() == null || body.getStockTotal() < 0) {
            throw new com.ritanson.common.BusinessException(4003, "总库存必须是有效数字");
        }
        if (body.getStockLeft() == null || body.getStockLeft() < 0) {
            throw new com.ritanson.common.BusinessException(4004, "剩余库存必须是有效数字");
        }
        body.setPoolId(poolId);
        body.setGrade(body.getGrade().trim());
        if (body.getCreatedAt() == null) body.setCreatedAt(java.time.LocalDateTime.now());
        body.setUpdatedAt(java.time.LocalDateTime.now());
        return fixedRepository.save(body);
    }

    @PutMapping("/{poolId}/fixed/{id}")
    public PoolPrizeFixed fixedUpdate(@PathVariable Long poolId, @PathVariable Long id, @RequestBody PoolPrizeFixed body) {
        body.setId(id);
        body.setPoolId(poolId);
        PoolPrizeFixed origin = fixedRepository.findById(id).orElse(null);
        if (origin != null) {
            if (body.getPrizeId() == null) body.setPrizeId(origin.getPrizeId());
            if (body.getGrade() == null) body.setGrade(origin.getGrade());
            if (body.getStockTotal() == null) body.setStockTotal(origin.getStockTotal());
            if (body.getStockLeft() == null) body.setStockLeft(origin.getStockLeft());
            if (body.getCreatedAt() == null) body.setCreatedAt(origin.getCreatedAt());
        }
        // 校验变更后的 prizeId 存在性
        if (body.getPrizeId() == null) {
            throw new com.ritanson.common.BusinessException(4001, "奖品ID不能为空");
        }
        if (!prizeRepository.existsById(body.getPrizeId())) {
            throw new com.ritanson.common.BusinessException(4006, "奖品ID不存在");
        }
        body.setUpdatedAt(java.time.LocalDateTime.now());
        return fixedRepository.save(body);
    }

    @DeleteMapping("/{poolId}/fixed/{id}")
    public ResponseEntity<?> fixedDelete(@PathVariable Long poolId, @PathVariable Long id) {
        fixedRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping(value = "/{poolId}/fixed/export", produces = "text/csv")
    public ResponseEntity<byte[]> fixedExport(@PathVariable Long poolId) {
        List<PoolPrizeFixed> list = fixedList(poolId);
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("id,prize_id,grade,stock_total,stock_left\n");
        for (PoolPrizeFixed f : list) {
            sb.append(f.getId()).append(',')
              .append(f.getPrizeId()).append(',')
              .append(f.getGrade()).append(',')
              .append(f.getStockTotal()).append(',')
              .append(f.getStockLeft()).append('\n');
        }
        byte[] data = sb.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok().header("Content-Disposition", "attachment; filename=fixed_"+poolId+".csv").body(data);
    }

    @PostMapping(value = "/{poolId}/fixed/import", consumes = "text/plain")
    public ResponseEntity<?> fixedImport(@PathVariable Long poolId, @RequestBody String content) {
        if (content == null || content.isBlank()) return ResponseEntity.badRequest().build();
        String[] lines = content.split("\r?\n");
        int start = 0; if (lines.length>0 && lines[0].toLowerCase().contains("prize_id")) start = 1;
        for (int i=start;i<lines.length;i++) {
            String[] c = lines[i].split(","); if (c.length<4) continue;
            PoolPrizeFixed f = new PoolPrizeFixed();
            f.setPoolId(poolId);
            f.setPrizeId(Long.valueOf(c[0]));
            f.setGrade(c[1]);
            f.setStockTotal(Integer.parseInt(c[2]));
            f.setStockLeft(Integer.parseInt(c[3]));
            fixedRepository.save(f);
        }
        return ResponseEntity.ok().build();
    }
    @PostMapping(value = "/{poolId}/fixed/import/preview", consumes = "text/plain")
    public ResponseEntity<?> fixedImportPreview(@PathVariable Long poolId, @RequestBody String content) {
        if (content == null || content.isBlank()) return ResponseEntity.badRequest().body(java.util.Map.of("error","内容为空"));
        String[] lines = content.split("\r?\n");
        int start = 0; if (lines.length>0 && lines[0].toLowerCase().contains("prize_id")) start = 1;
        java.util.List<java.util.Map<String,Object>> items = new java.util.ArrayList<>();
        for (int i=start;i<lines.length;i++) {
            String line = lines[i].trim(); if (line.isEmpty()) continue;
            String[] c = line.split(",");
            java.util.List<String> errs = new java.util.ArrayList<>();
            Long prizeId = null; Integer stockTotal = null; Integer stockLeft = null; String grade = null;
            try { prizeId = Long.valueOf(c[0]); } catch(Exception e){ errs.add("奖品ID无效"); }
            grade = c.length>1?c[1]:null; if (grade==null || grade.isBlank()) errs.add("等级不能为空");
            try { stockTotal = Integer.parseInt(c.length>2?c[2]:"-1"); if (stockTotal<0) errs.add("总库存必须>=0"); } catch(Exception e){ errs.add("总库存无效"); }
            try { stockLeft = Integer.parseInt(c.length>3?c[3]:"-1"); if (stockLeft<0) errs.add("剩余库存必须>=0"); } catch(Exception e){ errs.add("剩余库存无效"); }
            if (prizeId!=null && !prizeRepository.existsById(prizeId)) errs.add("奖品ID不存在");
            java.util.Map<String,Object> one = new java.util.HashMap<>();
            one.put("row", i+1); one.put("errors", errs);
            one.put("data", java.util.Map.of("prizeId", prizeId==null?"":prizeId, "grade", grade==null?"":grade, "stockTotal", stockTotal==null?"":stockTotal, "stockLeft", stockLeft==null?"":stockLeft));
            items.add(one);
        }
        return ResponseEntity.ok(java.util.Map.of("items", items));
    }

    // Probability config (infinite)
    @GetMapping("/{poolId}/prob")
    public List<PoolPrizeProb> probList(@PathVariable Long poolId) {
        return probRepository.findAllByPoolIdAndIsActiveOrderByIdAsc(poolId, 1);
    }
    @GetMapping("/{poolId}/prob/list")
    public ResponseEntity<java.util.Map<String, Object>> probListPaged(@PathVariable Long poolId,
                                                             @RequestParam(defaultValue = "0") int page,
                                                             @RequestParam(defaultValue = "10") int size,
                                                             @RequestParam(required = false) Long prizeId,
                                                             @RequestParam(required = false) String rarity) {
        List<PoolPrizeProb> all = probRepository.findAllByPoolIdAndIsActiveOrderByIdAsc(poolId, 1);
        if (prizeId != null) all = all.stream().filter(x -> prizeId.equals(x.getPrizeId())).toList();
        if (rarity != null && !rarity.isBlank()) all = all.stream().filter(x -> rarity.equalsIgnoreCase(x.getRarity())).toList();
        int total = all.size();
        int from = Math.min(page * size, total);
        int to = Math.min(from + size, total);
        List<PoolPrizeProb> content = all.subList(from, to);
        java.util.Map<String, Object> body = new java.util.HashMap<>();
        body.put("content", content);
        body.put("totalElements", total);
        return ResponseEntity.ok(body);
    }

    @PostMapping("/{poolId}/prob")
    public PoolPrizeProb probCreate(@PathVariable Long poolId, @RequestBody PoolPrizeProb body) {
        if (!poolRepository.existsById(poolId)) {
            throw new com.ritanson.common.BusinessException(4005, "奖池不存在");
        }
        if (body.getPrizeId() != null && !prizeRepository.existsById(body.getPrizeId())) {
            throw new com.ritanson.common.BusinessException(4006, "奖品ID不存在");
        }
        if (body.getPrizeId() == null) {
            throw new com.ritanson.common.BusinessException(4001, "奖品ID不能为空");
        }
        if (body.getWeight() == null || body.getWeight() < 0) {
            throw new com.ritanson.common.BusinessException(4002, "权重必须是有效数字");
        }
        body.setPoolId(poolId);
        if (body.getVersion() == null) body.setVersion(1);
        if (body.getIsActive() == null) body.setIsActive(1);
        if (body.getCreatedAt() == null) body.setCreatedAt(java.time.LocalDateTime.now());
        body.setUpdatedAt(java.time.LocalDateTime.now());
        return probRepository.save(body);
    }

    @PutMapping("/{poolId}/prob/{id}")
    public PoolPrizeProb probUpdate(@PathVariable Long poolId, @PathVariable Long id, @RequestBody PoolPrizeProb body) {
        body.setId(id);
        body.setPoolId(poolId);
        PoolPrizeProb origin = probRepository.findById(id).orElse(null);
        if (origin != null) {
            if (body.getPrizeId() == null) body.setPrizeId(origin.getPrizeId());
            if (body.getWeight() == null) body.setWeight(origin.getWeight());
            if (body.getRarity() == null) body.setRarity(origin.getRarity());
            if (body.getVersion() == null) body.setVersion(origin.getVersion());
            if (body.getIsActive() == null) body.setIsActive(origin.getIsActive());
            if (body.getCreatedAt() == null) body.setCreatedAt(origin.getCreatedAt());
        }
        if (body.getPrizeId() == null) {
            throw new com.ritanson.common.BusinessException(4001, "奖品ID不能为空");
        }
        if (!prizeRepository.existsById(body.getPrizeId())) {
            throw new com.ritanson.common.BusinessException(4006, "奖品ID不存在");
        }
        body.setUpdatedAt(java.time.LocalDateTime.now());
        return probRepository.save(body);
    }

    @DeleteMapping("/{poolId}/prob/{id}")
    public ResponseEntity<?> probDelete(@PathVariable Long poolId, @PathVariable Long id) {
        probRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping(value = "/{poolId}/prob/export", produces = "text/csv")
    public ResponseEntity<byte[]> probExport(@PathVariable Long poolId) {
        List<PoolPrizeProb> list = probList(poolId);
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("id,prize_id,weight,rarity,version\n");
        for (PoolPrizeProb p : list) {
            sb.append(p.getId()).append(',')
              .append(p.getPrizeId()).append(',')
              .append(p.getWeight()).append(',')
              .append(p.getRarity()==null?"":p.getRarity()).append(',')
              .append(p.getVersion()).append('\n');
        }
        byte[] data = sb.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok().header("Content-Disposition", "attachment; filename=prob_"+poolId+".csv").body(data);
    }

    @PostMapping(value = "/{poolId}/prob/import", consumes = "text/plain")
    public ResponseEntity<?> probImport(@PathVariable Long poolId, @RequestBody String content) {
        if (content == null || content.isBlank()) return ResponseEntity.badRequest().build();
        String[] lines = content.split("\r?\n");
        int start = 0; if (lines.length>0 && lines[0].toLowerCase().contains("prize_id")) start = 1;
        for (int i=start;i<lines.length;i++) {
            String[] c = lines[i].split(","); if (c.length<3) continue;
            PoolPrizeProb p = new PoolPrizeProb();
            p.setPoolId(poolId);
            p.setPrizeId(Long.valueOf(c[0]));
            p.setWeight(Integer.parseInt(c[1]));
            p.setRarity(c.length>=3?c[2]:null);
            p.setVersion(1); p.setIsActive(1);
            probRepository.save(p);
        }
        return ResponseEntity.ok().build();
    }
    @PostMapping(value = "/{poolId}/prob/import/preview", consumes = "text/plain")
    public ResponseEntity<?> probImportPreview(@PathVariable Long poolId, @RequestBody String content) {
        if (content == null || content.isBlank()) return ResponseEntity.badRequest().body(java.util.Map.of("error","内容为空"));
        String[] lines = content.split("\r?\n");
        int start = 0; if (lines.length>0 && lines[0].toLowerCase().contains("prize_id")) start = 1;
        java.util.List<java.util.Map<String,Object>> items = new java.util.ArrayList<>();
        for (int i=start;i<lines.length;i++) {
            String line = lines[i].trim(); if (line.isEmpty()) continue;
            String[] c = line.split(",");
            java.util.List<String> errs = new java.util.ArrayList<>();
            Long prizeId = null; Integer weight = null; String rarity = null;
            try { prizeId = Long.valueOf(c[0]); } catch(Exception e){ errs.add("奖品ID无效"); }
            try { weight = Integer.parseInt(c.length>1?c[1]:"-1"); if (weight<0) errs.add("权重必须>=0"); } catch(Exception e){ errs.add("权重无效"); }
            rarity = c.length>2?c[2]:null; if (rarity!=null && !java.util.Arrays.asList("legendary","epic","rare","common").contains(rarity)) errs.add("稀有度无效");
            if (prizeId!=null && !prizeRepository.existsById(prizeId)) errs.add("奖品ID不存在");
            java.util.Map<String,Object> one = new java.util.HashMap<>();
            one.put("row", i+1); one.put("errors", errs);
            one.put("data", java.util.Map.of("prizeId", prizeId==null?"":prizeId, "weight", weight==null?"":weight, "rarity", rarity==null?"":rarity));
            items.add(one);
        }
        return ResponseEntity.ok(java.util.Map.of("items", items));
    }
}


