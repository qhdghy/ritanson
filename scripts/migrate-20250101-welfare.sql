USE ritanson;

-- 福利活动表
CREATE TABLE IF NOT EXISTS `welfare_activity` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '活动ID',
  `title` VARCHAR(100) NOT NULL COMMENT '活动标题',
  `type` VARCHAR(30) NOT NULL COMMENT '活动类型: recharge(充值满额), invite(邀请福利)',
  `description` TEXT COMMENT '活动描述/规则',
  `rule_config` TEXT COMMENT '规则配置JSON: {threshold: 100, inviteCount: 3}',
  `cover_image` VARCHAR(500) DEFAULT NULL COMMENT '封面图片URL',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 0=已结束,1=进行中,2=已关闭',
  `start_time` DATETIME DEFAULT NULL COMMENT '开始时间',
  `end_time` DATETIME DEFAULT NULL COMMENT '结束时间',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_status_type` (`status`, `type`),
  KEY `idx_time` (`start_time`, `end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='福利活动表';

-- 福利活动奖品表
CREATE TABLE IF NOT EXISTS `welfare_item` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '奖品ID',
  `activity_id` BIGINT UNSIGNED NOT NULL COMMENT '活动ID',
  `prize_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '关联奖品ID（可选）',
  `item_name` VARCHAR(100) NOT NULL COMMENT '奖品名称',
  `item_image` VARCHAR(500) DEFAULT NULL COMMENT '奖品图片URL',
  `item_type` VARCHAR(30) NOT NULL DEFAULT 'prize' COMMENT '奖品类型: prize(实物奖品), coin(妖气币), ticket(抽奖券)',
  `item_value` BIGINT DEFAULT 0 COMMENT '奖品价值（币/券数量）',
  `total_quantity` INT UNSIGNED DEFAULT 0 COMMENT '总数量（0表示不限）',
  `claimed_quantity` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '已领取数量',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_activity_id` (`activity_id`),
  CONSTRAINT `fk_welfare_item_activity` FOREIGN KEY (`activity_id`) REFERENCES `welfare_activity` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_welfare_item_prize` FOREIGN KEY (`prize_id`) REFERENCES `prize` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='福利活动奖品表';

-- 福利活动参与记录表
CREATE TABLE IF NOT EXISTS `welfare_participant` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `activity_id` BIGINT UNSIGNED NOT NULL COMMENT '活动ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态: 0=已参与,1=已中奖,2=已领取',
  `item_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '中奖奖品ID',
  `participated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '参与时间',
  `won_at` DATETIME DEFAULT NULL COMMENT '中奖时间',
  `claimed_at` DATETIME DEFAULT NULL COMMENT '领取时间',
  `remark` VARCHAR(200) DEFAULT NULL COMMENT '备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_activity_user` (`activity_id`, `user_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`),
  CONSTRAINT `fk_welfare_participant_activity` FOREIGN KEY (`activity_id`) REFERENCES `welfare_activity` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_welfare_participant_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_welfare_participant_item` FOREIGN KEY (`item_id`) REFERENCES `welfare_item` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='福利活动参与记录表';

-- 邀请记录表
CREATE TABLE IF NOT EXISTS `invite_record` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `inviter_id` BIGINT UNSIGNED NOT NULL COMMENT '邀请人用户ID',
  `invitee_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '被邀请人用户ID（登录后填写）',
  `invite_code` VARCHAR(32) NOT NULL COMMENT '邀请码（唯一）',
  `invitee_openid` VARCHAR(100) DEFAULT NULL COMMENT '被邀请人微信openid（登录前）',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态: 0=已分享未登录,1=已登录成功,2=已发放奖励',
  `reward_type` VARCHAR(30) DEFAULT NULL COMMENT '奖励类型: coin(妖气币), ticket(抽奖券)',
  `reward_amount` BIGINT DEFAULT 0 COMMENT '奖励数量',
  `shared_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '分享时间',
  `logged_in_at` DATETIME DEFAULT NULL COMMENT '被邀请人登录时间',
  `rewarded_at` DATETIME DEFAULT NULL COMMENT '奖励发放时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_invite_code` (`invite_code`),
  KEY `idx_inviter_id` (`inviter_id`),
  KEY `idx_invitee_id` (`invitee_id`),
  KEY `idx_status` (`status`),
  CONSTRAINT `fk_invite_inviter` FOREIGN KEY (`inviter_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_invite_invitee` FOREIGN KEY (`invitee_id`) REFERENCES `user` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='邀请记录表';

-- 福利商城商品表
CREATE TABLE IF NOT EXISTS `welfare_mall_item` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '商品ID',
  `name` VARCHAR(100) NOT NULL COMMENT '商品名称',
  `description` TEXT COMMENT '商品描述',
  `image_url` VARCHAR(500) DEFAULT NULL COMMENT '商品图片URL',
  `price_coin` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '价格（妖气币）',
  `price_points` BIGINT UNSIGNED DEFAULT 0 COMMENT '价格（积分）',
  `stock` INT UNSIGNED DEFAULT 0 COMMENT '库存（0表示不限）',
  `sold_count` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '已售数量',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 0=下架,1=上架',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='福利商城商品表';

