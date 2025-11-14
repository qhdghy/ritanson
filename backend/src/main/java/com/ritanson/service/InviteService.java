package com.ritanson.service;

import com.ritanson.common.BusinessException;
import com.ritanson.entity.InviteRecord;
import com.ritanson.repository.InviteRecordRepository;
import com.ritanson.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class InviteService {

    private final InviteRecordRepository inviteRecordRepository;
    private final WalletService walletService;
    private final WalletRepository walletRepository;

    public InviteService(
            InviteRecordRepository inviteRecordRepository,
            WalletService walletService,
            WalletRepository walletRepository) {
        this.inviteRecordRepository = inviteRecordRepository;
        this.walletService = walletService;
        this.walletRepository = walletRepository;
    }

    /**
     * 生成邀请码
     */
    public String generateInviteCode(Long userId) {
        // 生成唯一邀请码：userId + 随机数
        String base = String.valueOf(userId);
        int random = ThreadLocalRandom.current().nextInt(1000, 9999);
        return base + random + System.currentTimeMillis() % 10000;
    }

    /**
     * 创建分享记录（生成邀请码）
     */
    @Transactional
    public Map<String, Object> createShare(Long userId) {
        String inviteCode = generateInviteCode(userId);
        
        // 检查邀请码是否已存在（极小概率）
        while (inviteRecordRepository.findByInviteCode(inviteCode).isPresent()) {
            inviteCode = generateInviteCode(userId);
        }

        InviteRecord record = new InviteRecord();
        record.setInviterId(userId);
        record.setInviteCode(inviteCode);
        record.setStatus(0); // 已分享未登录
        record.setSharedAt(LocalDateTime.now());
        record = inviteRecordRepository.save(record);

        Map<String, Object> result = new HashMap<>();
        result.put("inviteCode", inviteCode);
        result.put("shareUrl", "/pages/index/index?invite=" + inviteCode);
        result.put("record", record);
        
        return result;
    }

    /**
     * 处理被邀请人登录（通过邀请码）
     */
    @Transactional
    public void handleInviteeLogin(String inviteCode, Long inviteeId) {
        Optional<InviteRecord> recordOpt = inviteRecordRepository.findByInviteCode(inviteCode);
        if (!recordOpt.isPresent()) {
            return; // 邀请码不存在，忽略
        }

        InviteRecord record = recordOpt.get();
        
        // 检查是否已被使用
        if (record.getStatus() >= 1) {
            return; // 已经处理过
        }

        // 检查是否自己邀请自己
        if (record.getInviterId().equals(inviteeId)) {
            return; // 不能自己邀请自己
        }

        // 检查被邀请人是否已经通过其他邀请码注册过
        Optional<InviteRecord> existingInvitee = inviteRecordRepository.findByInviteeId(inviteeId);
        if (existingInvitee.isPresent()) {
            return; // 已经被其他人邀请过了
        }

        // 更新邀请记录
        record.setInviteeId(inviteeId);
        record.setStatus(1); // 已登录成功
        record.setLoggedInAt(LocalDateTime.now());
        inviteRecordRepository.save(record);

        // TODO: 触发邀请奖励发放（根据邀请数量发放奖励）
        // 这里可以根据业务规则决定奖励类型和数量
    }

    /**
     * 获取用户的邀请列表
     */
    public Map<String, Object> getInviteList(Long userId) {
        List<InviteRecord> allRecords = inviteRecordRepository.findByInviterIdOrderByCreatedAtDesc(userId);
        List<InviteRecord> successRecords = inviteRecordRepository.findByInviterIdAndStatusOrderByLoggedInAtDesc(userId, 1);
        long successCount = inviteRecordRepository.countByInviterIdAndStatus(userId, 1);

        Map<String, Object> result = new HashMap<>();
        result.put("allRecords", allRecords);
        result.put("successRecords", successRecords);
        result.put("successCount", successCount);
        result.put("totalCount", allRecords.size());

        return result;
    }

    /**
     * 发放邀请奖励
     */
    @Transactional
    public void grantInviteReward(Long inviterId, String rewardType, Long rewardAmount) {
        // 验证钱包存在
        walletRepository.findByUserId(inviterId)
                .orElseThrow(() -> new BusinessException(1001, "未登录或钱包不存在"));

        if ("coin".equals(rewardType)) {
            walletService.creditCoins(inviterId, rewardAmount);
        } else if ("ticket".equals(rewardType)) {
            // TODO: 发放抽奖券（需要创建抽奖券系统）
        }
    }
}

