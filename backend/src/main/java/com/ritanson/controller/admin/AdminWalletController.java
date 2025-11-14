package com.ritanson.controller.admin;

import com.ritanson.entity.WalletLedger;
import com.ritanson.repository.WalletLedgerRepository;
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
@RequestMapping("/admin/wallet-ledgers")
public class AdminWalletController {
    private final WalletLedgerRepository walletLedgerRepository;
    private final com.ritanson.service.WalletLedgerService walletLedgerService;
    private final com.ritanson.repository.AuditLogRepository auditLogRepository;

    public AdminWalletController(WalletLedgerRepository walletLedgerRepository,
                                 com.ritanson.service.WalletLedgerService walletLedgerService,
                                 com.ritanson.repository.AuditLogRepository auditLogRepository) {
        this.walletLedgerRepository = walletLedgerRepository;
        this.walletLedgerService = walletLedgerService;
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping
    public Page<WalletLedger> list(@RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size,
                                   @RequestParam(required = false) Long userId,
                                   @RequestParam(required = false) String type,
                                   @RequestParam(required = false) Integer status,
                                   @RequestParam(required = false) String orderNo,
                                   @RequestParam(required = false) String from,
                                   @RequestParam(required = false) String to) {
        List<WalletLedger> all = walletLedgerRepository.findAll();
        if (userId != null) all = all.stream().filter(x -> Objects.equals(x.getUserId(), userId)).collect(Collectors.toList());
        if (type != null && !type.isBlank()) all = all.stream().filter(x -> type.equalsIgnoreCase(x.getType())).collect(Collectors.toList());
        if (status != null) all = all.stream().filter(x -> Objects.equals(x.getStatus(), status)).collect(Collectors.toList());
        if (orderNo != null && !orderNo.isBlank()) all = all.stream().filter(x -> orderNo.equalsIgnoreCase(x.getOrderNo())).collect(Collectors.toList());

        LocalDateTime parsedFrom = null, parsedTo = null;
        try { if (from != null && !from.isBlank()) parsedFrom = LocalDateTime.parse(from); } catch (DateTimeParseException ignored) {}
        try { if (to != null && !to.isBlank()) parsedTo = LocalDateTime.parse(to); } catch (DateTimeParseException ignored) {}
        final LocalDateTime fromTime = parsedFrom;
        final LocalDateTime toTime = parsedTo;
        if (fromTime != null) all = all.stream().filter(x -> x.getCreatedAt()!=null && !x.getCreatedAt().isBefore(fromTime)).collect(Collectors.toList());
        if (toTime != null) all = all.stream().filter(x -> x.getCreatedAt()!=null && !x.getCreatedAt().isAfter(toTime)).collect(Collectors.toList());

        // 时间倒序
        all = all.stream().sorted((a,b)->{
            LocalDateTime aa=a.getCreatedAt(), bb=b.getCreatedAt();
            if (aa==null && bb==null) return 0; if (aa==null) return 1; if (bb==null) return -1; return bb.compareTo(aa);
        }).collect(Collectors.toList());

        int total = all.size();
        int fromIdx = Math.min(page * size, total);
        int toIdx = Math.min(fromIdx + size, total);
        List<WalletLedger> content = all.subList(fromIdx, toIdx);
        return new PageImpl<>(content, PageRequest.of(page, size), total);
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) Long userId,
                                         @RequestParam(required = false) String type,
                                         @RequestParam(required = false) Integer status,
                                         @RequestParam(required = false) String orderNo,
                                         @RequestParam(required = false) String from,
                                         @RequestParam(required = false) String to) {
        Page<WalletLedger> page = list(0, Integer.MAX_VALUE/4, userId, type, status, orderNo, from, to);
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("id,user_id,change_amount,type,status,order_no,order_id,remark,created_at\n");
        for (WalletLedger w : page.getContent()) {
            sb.append(w.getId()).append(',')
              .append(w.getUserId()).append(',')
              .append(w.getChangeAmount()).append(',')
              .append(s(w.getType())).append(',')
              .append(w.getStatus()).append(',')
              .append(s(w.getOrderNo())).append(',')
              .append(w.getOrderId()==null?"":w.getOrderId()).append(',')
              .append(s(w.getRemark())).append(',')
              .append(w.getCreatedAt()==null?"":w.getCreatedAt()).append('\n');
        }
        byte[] data = sb.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok().header("Content-Disposition", "attachment; filename=wallet_ledgers.csv").body(data);
    }

    private static String s(String v){ return v==null?"":v.replace(","," "); }

    @PostMapping("/{orderNo}/refund")
    public ResponseEntity<?> refund(@PathVariable String orderNo, @RequestParam(defaultValue = "管理员操作") String reason) {
        if (orderNo == null || orderNo.isBlank()) {
            return ResponseEntity.badRequest().body(java.util.Map.of("code", 4001, "msg", "缺少订单号"));
        }
        walletLedgerService.refundByOrderNo(orderNo, reason);
        com.ritanson.entity.AuditLog log = new com.ritanson.entity.AuditLog();
        log.setUserId(null);
        log.setAction("ADMIN_REFUND");
        log.setEntity("wallet_ledger");
        log.setEntityId(null);
        log.setAfterData("{\"order_no\":\"" + orderNo + "\",\"reason\":\"" + reason + "\"}");
        log.setCreatedAt(java.time.LocalDateTime.now());
        auditLogRepository.save(log);
        return ResponseEntity.ok(java.util.Map.of("code", 0, "msg", "success"));
    }
}
