package com.ritanson.service;

import com.ritanson.common.BusinessException;
import com.ritanson.entity.*;
import com.ritanson.repository.WelfareActivityRepository;
import com.ritanson.repository.WelfareItemRepository;
import com.ritanson.repository.WelfareParticipantRepository;
import com.ritanson.repository.WalletRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class WelfareService {

    private final WelfareActivityRepository activityRepository;
    private final WelfareItemRepository itemRepository;
    private final WelfareParticipantRepository participantRepository;
    private final WalletRepository walletRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public WelfareService(
            WelfareActivityRepository activityRepository,
            WelfareItemRepository itemRepository,
            WelfareParticipantRepository participantRepository,
            WalletRepository walletRepository) {
        this.activityRepository = activityRepository;
        this.itemRepository = itemRepository;
        this.participantRepository = participantRepository;
        this.walletRepository = walletRepository;
    }

    /**
     * 获取所有进行中的福利活动
     */
    public List<WelfareActivity> getActiveActivities() {
        return activityRepository.findActiveActivities(LocalDateTime.now());
    }

    /**
     * 获取福利活动详情（包含奖品列表）
     */
    public Map<String, Object> getActivityDetail(Long activityId) {
        WelfareActivity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new BusinessException(4001, "活动不存在"));
        
        List<WelfareItem> items = itemRepository.findByActivityIdOrderBySortOrderAsc(activityId);
        List<WelfareParticipant> participants = participantRepository.findByActivityIdOrderByParticipatedAtDesc(activityId);
        List<WelfareParticipant> winners = participantRepository.findByActivityIdAndStatusOrderByWonAtDesc(activityId, 1);
        
        Map<String, Object> result = new HashMap<>();
        result.put("activity", activity);
        result.put("items", items);
        result.put("participants", participants);
        result.put("winners", winners);
        result.put("participantCount", participants.size());
        
        return result;
    }

    /**
     * 检查用户是否可以参与活动（充值满额/邀请人数达标）
     */
    public boolean canParticipate(Long userId, Long activityId) {
        WelfareActivity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new BusinessException(4001, "活动不存在"));
        
        // 检查是否已参与
        Optional<WelfareParticipant> existing = participantRepository.findByActivityIdAndUserId(activityId, userId);
        if (existing.isPresent()) {
            return false; // 已参与
        }

        // 检查活动状态
        if (activity.getStatus() != 1) {
            return false; // 活动未进行中
        }

        // 根据活动类型检查条件
        if ("recharge".equals(activity.getType())) {
            // 充值满额检查
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> ruleConfig = objectMapper.readValue(
                        activity.getRuleConfig() != null ? activity.getRuleConfig() : "{}",
                        Map.class);
                Long threshold = ruleConfig.containsKey("threshold") ? 
                        ((Number) ruleConfig.get("threshold")).longValue() : 0L;
                
                Wallet wallet = walletRepository.findByUserId(userId)
                        .orElseThrow(() -> new BusinessException(1001, "未登录或钱包不存在"));
                
                // 检查累计充值是否满足条件（单位：分，threshold也是分）
                return wallet.getTotalRecharge() >= threshold;
            } catch (Exception e) {
                return false;
            }
        } else if ("invite".equals(activity.getType())) {
            // 邀请人数检查（需要从InviteRecord检查）
            // TODO: 从InviteRecordRepository获取用户的邀请成功数量
            // try {
            //     @SuppressWarnings("unchecked")
            //     Map<String, Object> ruleConfig = objectMapper.readValue(
            //             activity.getRuleConfig() != null ? activity.getRuleConfig() : "{}",
            //             Map.class);
            //     Integer inviteCount = ruleConfig.containsKey("inviteCount") ? 
            //             ((Number) ruleConfig.get("inviteCount")).intValue() : 0;
            //     long actualInviteCount = inviteRecordRepository.countByInviterIdAndStatus(userId, 1);
            //     return actualInviteCount >= inviteCount;
            // } catch (Exception e) {
            //     return false;
            // }
            return true; // 暂时返回true，后续实现
        }
        
        return false;
    }

    /**
     * 参与福利活动
     */
    @Transactional
    public Map<String, Object> participate(Long userId, Long activityId) {
        if (!canParticipate(userId, activityId)) {
            throw new BusinessException(4002, "不符合参与条件或已参与");
        }

        // 验证活动存在
        activityRepository.findById(activityId)
                .orElseThrow(() -> new BusinessException(4001, "活动不存在"));

        // 创建参与记录
        WelfareParticipant participant = new WelfareParticipant();
        participant.setActivityId(activityId);
        participant.setUserId(userId);
        participant.setStatus(0); // 已参与
        participant.setParticipatedAt(LocalDateTime.now());
        participant = participantRepository.save(participant);

        // TODO: 根据活动规则决定是否立即中奖或抽奖
        
        Map<String, Object> result = new HashMap<>();
        result.put("participant", participant);
        result.put("message", "参与成功");
        
        return result;
    }
}

