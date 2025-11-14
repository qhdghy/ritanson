package com.ritanson.controller.admin;

import com.ritanson.entity.AuditLog;
import com.ritanson.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin/audits")
public class AdminAuditController {
    private final AuditLogRepository auditLogRepository;

    public AdminAuditController(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping
    public Page<AuditLog> list(@RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "20") int size,
                               @RequestParam(required = false) Long userId,
                               @RequestParam(required = false) String entity,
                               @RequestParam(required = false) Long entityId,
                               @RequestParam(required = false) String action,
                               @RequestParam(required = false) String from,
                               @RequestParam(required = false) String to,
                               @RequestParam(required = false) String q) {
        List<AuditLog> all = auditLogRepository.findAll();
        // 过滤
        if (userId != null) all = all.stream().filter(x -> Objects.equals(x.getUserId(), userId)).collect(Collectors.toList());
        if (entity != null && !entity.isBlank()) all = all.stream().filter(x -> entity.equalsIgnoreCase(x.getEntity())).collect(Collectors.toList());
        if (entityId != null) all = all.stream().filter(x -> Objects.equals(x.getEntityId(), entityId)).collect(Collectors.toList());
        if (action != null && !action.isBlank()) all = all.stream().filter(x -> action.equalsIgnoreCase(x.getAction())).collect(Collectors.toList());
        LocalDateTime parsedFrom = null, parsedTo = null;
        try { if (from != null && !from.isBlank()) parsedFrom = LocalDateTime.parse(from); } catch (DateTimeParseException ignored) {}
        try { if (to != null && !to.isBlank()) parsedTo = LocalDateTime.parse(to); } catch (DateTimeParseException ignored) {}
        final LocalDateTime fromTime = parsedFrom;
        final LocalDateTime toTime = parsedTo;
        if (fromTime != null) all = all.stream().filter(x -> x.getCreatedAt() != null && !x.getCreatedAt().isBefore(fromTime)).collect(Collectors.toList());
        if (toTime != null) all = all.stream().filter(x -> x.getCreatedAt() != null && !x.getCreatedAt().isAfter(toTime)).collect(Collectors.toList());
        if (q != null && !q.isBlank()) {
            String s = q.toLowerCase();
            all = all.stream().filter(x ->
                    (x.getBeforeData()!=null && x.getBeforeData().toLowerCase().contains(s)) ||
                    (x.getAfterData()!=null && x.getAfterData().toLowerCase().contains(s))
            ).collect(Collectors.toList());
        }
        // 简单按时间倒序
        all = all.stream().sorted((a,b)->{
            LocalDateTime aa = a.getCreatedAt(); LocalDateTime bb = b.getCreatedAt();
            if (aa==null && bb==null) return 0; if (aa==null) return 1; if (bb==null) return -1; return bb.compareTo(aa);
        }).collect(Collectors.toList());

        int total = all.size();
        int fromIdx = Math.min(page * size, total);
        int toIdx = Math.min(fromIdx + size, total);
        List<AuditLog> content = all.subList(fromIdx, toIdx);
        return new PageImpl<>(content, PageRequest.of(page, size), total);
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) Long userId,
                                         @RequestParam(required = false) String entity,
                                         @RequestParam(required = false) Long entityId,
                                         @RequestParam(required = false) String action,
                                         @RequestParam(required = false) String from,
                                         @RequestParam(required = false) String to,
                                         @RequestParam(required = false) String q) {
        // 复用 list 的过滤逻辑（不分页）
        Page<AuditLog> page = list(0, Integer.MAX_VALUE/4, userId, entity, entityId, action, from, to, q);
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("id,user_id,action,entity,entity_id,created_at,before,after\n");
        for (AuditLog a : page.getContent()) {
            sb.append(a.getId()).append(',')
              .append(a.getUserId()==null?"":a.getUserId()).append(',')
              .append(s(a.getAction())).append(',')
              .append(s(a.getEntity())).append(',')
              .append(a.getEntityId()==null?"":a.getEntityId()).append(',')
              .append(a.getCreatedAt()==null?"":a.getCreatedAt()).append(',')
              .append(s(a.getBeforeData())).append(',')
              .append(s(a.getAfterData())).append('\n');
        }
        byte[] data = sb.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok().header("Content-Disposition", "attachment; filename=audits.csv").body(data);
    }

    private static String s(String v){ return v==null?"":v.replace(","," "); }
}


