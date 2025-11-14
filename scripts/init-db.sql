-- 三角洲抽奖平台 - 数据库初始化脚本
-- 数据库版本: MySQL 8.0+
-- 字符集: utf8mb4

-- ============================================
-- 1. 创建数据库
-- ============================================
CREATE DATABASE IF NOT EXISTS `ritanson` 
DEFAULT CHARACTER SET utf8mb4 
COLLATE utf8mb4_unicode_ci;

USE `ritanson`;

-- ============================================
-- 2. 用户与账户相关表
-- ============================================

-- 用户表
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `openid` VARCHAR(100) NOT NULL COMMENT '微信OpenID',
  `unionid` VARCHAR(100) DEFAULT NULL COMMENT '微信UnionID',
  `nickname` VARCHAR(100) DEFAULT NULL COMMENT '昵称',
  `avatar` VARCHAR(500) DEFAULT NULL COMMENT '头像URL',
  `level` INT UNSIGNED DEFAULT 1 COMMENT '等级',
  `experience` BIGINT UNSIGNED DEFAULT 0 COMMENT '经验值',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1=正常, 2=封禁, 3=注销',
  `game_account` VARCHAR(100) DEFAULT NULL COMMENT '绑定的游戏账号',
  `blacklist_reason` VARCHAR(500) DEFAULT NULL COMMENT '黑名单原因',
  `blacklist_until` DATETIME DEFAULT NULL COMMENT '封禁截止时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_openid` (`openid`),
  KEY `idx_unionid` (`unionid`),
  KEY `idx_status` (`status`),
  KEY `idx_game_account` (`game_account`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- 钱包表
DROP TABLE IF EXISTS `wallet`;
CREATE TABLE `wallet` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '钱包ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `balance_coin` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '妖气币余额（单位：币）',
  `total_recharge` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '累计充值（单位：分，人民币）',
  `total_consumption` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '累计消费（单位：币）',
  `points` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '积分',
  `version` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_user_id` (`user_id`),
  CONSTRAINT `fk_wallet_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='钱包表';

-- 充值记录表
DROP TABLE IF EXISTS `recharge_order`;
CREATE TABLE `recharge_order` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  `order_no` VARCHAR(64) NOT NULL COMMENT '订单号',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `amount` BIGINT UNSIGNED NOT NULL COMMENT '充值金额（单位：分）',
  `coins` BIGINT UNSIGNED NOT NULL COMMENT '获得妖气币数量（单位：币）',
  `pay_type` VARCHAR(20) NOT NULL DEFAULT 'wxpay' COMMENT '支付方式',
  `transaction_id` VARCHAR(100) DEFAULT NULL COMMENT '第三方交易号',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态: 0=待支付, 1=支付成功, 2=支付失败, 3=已取消',
  `notify_data` TEXT COMMENT '支付回调数据（JSON）',
  `paid_at` DATETIME DEFAULT NULL COMMENT '支付完成时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_order_no` (`order_no`),
  UNIQUE KEY `idx_transaction_id` (`transaction_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`),
  KEY `idx_created_at` (`created_at`),
  CONSTRAINT `fk_recharge_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='充值订单表';

-- ============================================
-- 3. 奖品相关表
-- ============================================

-- 奖品类型表
DROP TABLE IF EXISTS `prize_type`;
CREATE TABLE `prize_type` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '奖品类型ID',
  `name` VARCHAR(50) NOT NULL COMMENT '类型名称',
  `code` VARCHAR(30) NOT NULL COMMENT '类型代码',
  `display_style` VARCHAR(20) DEFAULT NULL COMMENT '展示风格',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='奖品类型表';

-- 奖品表
DROP TABLE IF EXISTS `prize`;
CREATE TABLE `prize` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '奖品ID',
  `name` VARCHAR(100) NOT NULL COMMENT '奖品名称',
  `type_id` INT UNSIGNED NOT NULL COMMENT '奖品类型ID',
  `rarity` VARCHAR(20) NOT NULL COMMENT '稀有度: common, rare, epic, legendary',
  `icon_url` VARCHAR(500) DEFAULT NULL COMMENT '图标URL',
  `image_url` VARCHAR(500) DEFAULT NULL COMMENT '图片URL',
  `description` TEXT COMMENT '描述',
  `game_item_id` VARCHAR(100) DEFAULT NULL COMMENT '游戏道具ID',
  `game_item_code` VARCHAR(100) DEFAULT NULL COMMENT '游戏道具代码',
  `value` INT DEFAULT NULL COMMENT '价值（如游戏币数量）',
  `is_limited` TINYINT NOT NULL DEFAULT 0 COMMENT '是否限时',
  `start_time` DATETIME DEFAULT NULL COMMENT '开始时间',
  `end_time` DATETIME DEFAULT NULL COMMENT '结束时间',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1=上架, 2=下架',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_type_id` (`type_id`),
  KEY `idx_rarity` (`rarity`),
  KEY `idx_status` (`status`),
  KEY `idx_game_item_id` (`game_item_id`),
  CONSTRAINT `fk_prize_type` FOREIGN KEY (`type_id`) REFERENCES `prize_type` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='奖品表';

-- ============================================
-- 4. 奖池相关表
-- ============================================

-- 奖池表
DROP TABLE IF EXISTS `pool`;
CREATE TABLE `pool` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '奖池ID',
  `title` VARCHAR(100) NOT NULL COMMENT '奖池标题',
  `description` TEXT COMMENT '奖池描述',
  `type` VARCHAR(20) NOT NULL COMMENT '奖池类型: fanfare=一番赏, infinite=无限赏, wish=许愿赏屋',
  `cover_image` VARCHAR(500) DEFAULT NULL COMMENT '封面图',
  `start_time` DATETIME DEFAULT NULL COMMENT '开始时间',
  `end_time` DATETIME DEFAULT NULL COMMENT '结束时间',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1=进行中, 2=已结束, 3=已关闭',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_type` (`type`),
  KEY `idx_status` (`status`),
  KEY `idx_time` (`start_time`, `end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='奖池表';

-- 一番赏库存表
DROP TABLE IF EXISTS `pool_prize_fixed`;
CREATE TABLE `pool_prize_fixed` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `pool_id` BIGINT UNSIGNED NOT NULL COMMENT '奖池ID',
  `prize_id` BIGINT UNSIGNED NOT NULL COMMENT '奖品ID',
  `grade` VARCHAR(10) NOT NULL COMMENT '等级: A, B, C, 安慰奖等',
  `stock_total` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '总库存',
  `stock_left` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '剩余库存',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_pool_prize` (`pool_id`, `prize_id`, `grade`),
  KEY `idx_pool_id` (`pool_id`),
  KEY `idx_prize_id` (`prize_id`),
  CONSTRAINT `fk_fixed_pool` FOREIGN KEY (`pool_id`) REFERENCES `pool` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_fixed_prize` FOREIGN KEY (`prize_id`) REFERENCES `prize` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='一番赏库存表';

-- 无限赏概率表
DROP TABLE IF EXISTS `pool_prize_prob`;
CREATE TABLE `pool_prize_prob` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `pool_id` BIGINT UNSIGNED NOT NULL COMMENT '奖池ID',
  `prize_id` BIGINT UNSIGNED NOT NULL COMMENT '奖品ID',
  `weight` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '权重',
  `rarity` VARCHAR(20) DEFAULT NULL COMMENT '稀有度',
  `pity_mechanism` TEXT COMMENT '保底机制配置（JSON）',
  `version` INT UNSIGNED NOT NULL DEFAULT 1 COMMENT '版本号',
  `is_active` TINYINT NOT NULL DEFAULT 1 COMMENT '是否生效',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_pool_prize_version` (`pool_id`, `prize_id`, `version`),
  KEY `idx_pool_id` (`pool_id`),
  KEY `idx_prize_id` (`prize_id`),
  KEY `idx_version` (`version`),
  CONSTRAINT `fk_prob_pool` FOREIGN KEY (`pool_id`) REFERENCES `pool` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_prob_prize` FOREIGN KEY (`prize_id`) REFERENCES `prize` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='无限赏概率表';

-- ============================================
-- 5. 抽奖相关表
-- ============================================

-- 抽奖订单表
DROP TABLE IF EXISTS `draw_order`;
CREATE TABLE `draw_order` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  `order_no` VARCHAR(64) NOT NULL COMMENT '订单号',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `pool_id` BIGINT UNSIGNED NOT NULL COMMENT '奖池ID',
  `draw_type` VARCHAR(20) NOT NULL COMMENT '抽奖类型: fanfare, infinite, wish',
  `draw_count` INT UNSIGNED NOT NULL COMMENT '抽奖次数',
  `amount_coin` BIGINT UNSIGNED NOT NULL COMMENT '消耗妖气币（单位：币）',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1=成功, 2=失败, 3=部分成功',
  `fail_reason` VARCHAR(500) DEFAULT NULL COMMENT '失败原因',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_order_no` (`order_no`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_pool_id` (`pool_id`),
  KEY `idx_created_at` (`created_at`),
  CONSTRAINT `fk_draw_order_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
  CONSTRAINT `fk_draw_order_pool` FOREIGN KEY (`pool_id`) REFERENCES `pool` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='抽奖订单表';

-- 抽奖结果表
DROP TABLE IF EXISTS `draw_result`;
CREATE TABLE `draw_result` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '结果ID',
  `order_id` BIGINT UNSIGNED NOT NULL COMMENT '订单ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `pool_id` BIGINT UNSIGNED NOT NULL COMMENT '奖池ID',
  `prize_id` BIGINT UNSIGNED NOT NULL COMMENT '奖品ID',
  `grade` VARCHAR(10) DEFAULT NULL COMMENT '等级（一番赏）',
  `rarity` VARCHAR(20) DEFAULT NULL COMMENT '稀有度（无限赏）',
  `prob_version` INT DEFAULT NULL COMMENT '概率版本',
  `prob_weight` INT DEFAULT NULL COMMENT '命中权重',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_pool_id` (`pool_id`),
  KEY `idx_prize_id` (`prize_id`),
  KEY `idx_created_at` (`created_at`),
  CONSTRAINT `fk_result_order` FOREIGN KEY (`order_id`) REFERENCES `draw_order` (`id`),
  CONSTRAINT `fk_result_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
  CONSTRAINT `fk_result_pool` FOREIGN KEY (`pool_id`) REFERENCES `pool` (`id`),
  CONSTRAINT `fk_result_prize` FOREIGN KEY (`prize_id`) REFERENCES `prize` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='抽奖结果表';

-- ============================================
-- 6. 背包相关表
-- ============================================

-- 背包表（库存表）
DROP TABLE IF EXISTS `inventory`;
CREATE TABLE `inventory` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '库存ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `prize_id` BIGINT UNSIGNED NOT NULL COMMENT '奖品ID',
  `source_order_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '来源订单ID',
  `source_draw_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '来源抽奖结果ID',
  `quantity` INT NOT NULL DEFAULT 1 COMMENT '数量',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1=库存中, 2=申请发放中, 3=已发放, 4=已分解',
  `redeem_request_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '兑换申请ID',
  `redeemed_at` DATETIME DEFAULT NULL COMMENT '兑换时间',
  `expires_at` DATETIME DEFAULT NULL COMMENT '过期时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_prize_id` (`prize_id`),
  KEY `idx_status` (`status`),
  KEY `idx_source_order` (`source_order_id`),
  KEY `idx_source_draw` (`source_draw_id`),
  KEY `idx_expires_at` (`expires_at`),
  CONSTRAINT `fk_inventory_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
  CONSTRAINT `fk_inventory_prize` FOREIGN KEY (`prize_id`) REFERENCES `prize` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='背包表';

-- ============================================
-- 7. 兑换相关表
-- ============================================

-- 兑换申请表
DROP TABLE IF EXISTS `redeem_request`;
CREATE TABLE `redeem_request` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '申请ID',
  `request_no` VARCHAR(64) NOT NULL COMMENT '申请单号',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `inventory_id` BIGINT UNSIGNED NOT NULL COMMENT '库存ID',
  `prize_id` BIGINT UNSIGNED NOT NULL COMMENT '奖品ID',
  `quantity` INT NOT NULL DEFAULT 1 COMMENT '数量',
  `game_account` VARCHAR(100) DEFAULT NULL COMMENT '游戏账号',
  `contact_channel` VARCHAR(50) DEFAULT NULL COMMENT '联系方式',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态: 0=待审核, 1=审核通过, 2=审核拒绝, 3=已发放',
  `reviewer_id` BIGINT DEFAULT NULL COMMENT '审核人ID',
  `reviewed_at` DATETIME DEFAULT NULL COMMENT '审核时间',
  `review_remark` VARCHAR(500) DEFAULT NULL COMMENT '审核备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_request_no` (`request_no`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_inventory_id` (`inventory_id`),
  KEY `idx_status` (`status`),
  CONSTRAINT `fk_redeem_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
  CONSTRAINT `fk_redeem_inventory` FOREIGN KEY (`inventory_id`) REFERENCES `inventory` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='兑换申请表';

-- 发放记录表
DROP TABLE IF EXISTS `shipment`;
CREATE TABLE `shipment` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '发放ID',
  `shipment_no` VARCHAR(64) NOT NULL COMMENT '发放单号',
  `inventory_id` BIGINT UNSIGNED NOT NULL COMMENT '库存ID',
  `redeem_request_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '兑换申请ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `prize_id` BIGINT UNSIGNED NOT NULL COMMENT '奖品ID',
  `operator_id` BIGINT DEFAULT NULL COMMENT '操作人ID',
  `game_item_id` VARCHAR(100) DEFAULT NULL COMMENT '游戏道具ID',
  `game_item_code` VARCHAR(100) DEFAULT NULL COMMENT '游戏道具代码',
  `payload` TEXT COMMENT '发放内容（JSON）',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1=发放成功, 2=发放失败, 3=待重试',
  `error_msg` VARCHAR(500) DEFAULT NULL COMMENT '错误信息',
  `try_count` INT DEFAULT 0 COMMENT '重试次数',
  `shipped_at` DATETIME DEFAULT NULL COMMENT '发放时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_shipment_no` (`shipment_no`),
  KEY `idx_inventory_id` (`inventory_id`),
  KEY `idx_redeem_request_id` (`redeem_request_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`),
  CONSTRAINT `fk_shipment_inventory` FOREIGN KEY (`inventory_id`) REFERENCES `inventory` (`id`),
  CONSTRAINT `fk_shipment_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='发放记录表';

-- ============================================
-- 8. 活动与运营相关表
-- ============================================

-- 公告表
DROP TABLE IF EXISTS `banner`;
CREATE TABLE `banner` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '公告ID',
  `title` VARCHAR(100) NOT NULL COMMENT '标题',
  `image_url` VARCHAR(500) NOT NULL COMMENT '图片URL',
  `link_type` VARCHAR(20) DEFAULT NULL COMMENT '链接类型: image, url, none',
  `link_url` VARCHAR(500) DEFAULT NULL COMMENT '链接地址',
  `click_action` VARCHAR(20) DEFAULT 'show_image' COMMENT '点击行为: show_image, jump_url',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `start_time` DATETIME DEFAULT NULL COMMENT '开始时间',
  `end_time` DATETIME DEFAULT NULL COMMENT '结束时间',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1=启用, 2=禁用',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_time` (`start_time`, `end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='公告表';

-- 许愿赏屋表
DROP TABLE IF EXISTS `wish_house`;
CREATE TABLE `wish_house` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '赏屋ID',
  `title` VARCHAR(100) NOT NULL COMMENT '标题',
  `tier` VARCHAR(50) NOT NULL COMMENT '档次: 1K, 3K, 5K等',
  `condition_type` VARCHAR(50) DEFAULT NULL COMMENT '条件类型: weekly_revenue等',
  `condition_value` VARCHAR(100) DEFAULT NULL COMMENT '条件值',
  `description` TEXT COMMENT '描述',
  `cover_image` VARCHAR(500) DEFAULT NULL COMMENT '封面图',
  `participation_count` INT UNSIGNED DEFAULT 0 COMMENT '参与人数',
  `start_time` DATETIME DEFAULT NULL COMMENT '开始时间',
  `end_time` DATETIME DEFAULT NULL COMMENT '结束时间',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1=进行中, 2=已结束, 3=已关闭',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_time` (`start_time`, `end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='许愿赏屋表';

-- 许愿赏屋奖品关联表
DROP TABLE IF EXISTS `wish_house_prize`;
CREATE TABLE `wish_house_prize` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `house_id` BIGINT UNSIGNED NOT NULL COMMENT '赏屋ID',
  `prize_id` BIGINT UNSIGNED NOT NULL COMMENT '奖品ID',
  `weight_or_stock` INT UNSIGNED DEFAULT 0 COMMENT '权重或库存',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_house_id` (`house_id`),
  KEY `idx_prize_id` (`prize_id`),
  CONSTRAINT `fk_wish_house` FOREIGN KEY (`house_id`) REFERENCES `wish_house` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_wish_prize` FOREIGN KEY (`prize_id`) REFERENCES `prize` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='许愿赏屋奖品关联表';

-- ============================================
-- 9. 审计与风控相关表
-- ============================================

-- 审计日志表
DROP TABLE IF EXISTS `audit_log`;
CREATE TABLE `audit_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `user_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '用户ID',
  `action` VARCHAR(50) NOT NULL COMMENT '操作类型',
  `entity` VARCHAR(50) NOT NULL COMMENT '实体类型',
  `entity_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '实体ID',
  `before_data` TEXT COMMENT '变更前数据（JSON）',
  `after_data` TEXT COMMENT '变更后数据（JSON）',
  `diff` TEXT COMMENT '差异（JSON）',
  `ip_address` VARCHAR(50) DEFAULT NULL COMMENT 'IP地址',
  `user_agent` VARCHAR(500) DEFAULT NULL COMMENT '用户代理',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_action` (`action`),
  KEY `idx_entity` (`entity`, `entity_id`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审计日志表';

-- 风控事件表
DROP TABLE IF EXISTS `risk_event`;
CREATE TABLE `risk_event` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '事件ID',
  `user_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '用户ID',
  `device_fingerprint` VARCHAR(100) DEFAULT NULL COMMENT '设备指纹',
  `event_type` VARCHAR(50) NOT NULL COMMENT '事件类型: fraud, abuse等',
  `event_detail` TEXT COMMENT '事件详情（JSON）',
  `severity` TINYINT DEFAULT 1 COMMENT '严重程度: 1=低, 2=中, 3=高',
  `is_resolved` TINYINT DEFAULT 0 COMMENT '是否已处理',
  `resolved_at` DATETIME DEFAULT NULL COMMENT '处理时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_event_type` (`event_type`),
  KEY `idx_is_resolved` (`is_resolved`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='风控事件表';

-- 黑名单表
DROP TABLE IF EXISTS `blacklist`;
CREATE TABLE `blacklist` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `user_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '用户ID',
  `openid` VARCHAR(100) DEFAULT NULL COMMENT 'OpenID',
  `ip_address` VARCHAR(50) DEFAULT NULL COMMENT 'IP地址',
  `device_id` VARCHAR(100) DEFAULT NULL COMMENT '设备ID',
  `reason` VARCHAR(500) NOT NULL COMMENT '原因',
  `type` VARCHAR(20) NOT NULL COMMENT '类型: user, ip, device',
  `until` DATETIME DEFAULT NULL COMMENT '封禁截止时间（NULL为永久）',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_openid` (`openid`),
  KEY `idx_ip` (`ip_address`),
  KEY `idx_device` (`device_id`),
  KEY `idx_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='黑名单表';

-- ============================================
-- 10. 初始化数据
-- ============================================

-- 插入奖品类型
INSERT INTO `prize_type` (`name`, `code`, `display_style`, `sort_order`) VALUES
('游戏币', 'game_coin', 'card', 1),
('枪皮', 'gun_skin', NULL, 2),
('刀皮', 'knife_skin', NULL, 3),
('其他', 'other', NULL, 99);

-- 插入公告示例数据
INSERT INTO `banner` (`title`, `image_url`, `link_type`, `link_url`, `click_action`, `sort_order`, `status`)
VALUES
('开服公告', 'https://example.com/banner1.jpg', 'url', 'https://example.com', 'jump_url', 1, 1),
('版本更新', 'https://example.com/banner2.jpg', 'none', NULL, 'show_image', 2, 1);

-- 插入奖池示例数据
INSERT INTO `pool` (`title`, `description`, `type`, `cover_image`, `start_time`, `end_time`, `status`, `sort_order`)
VALUES
('一番赏·新手入门', '新手福利奖池', 'fanfare', 'https://example.com/cover1.jpg', NOW(), NULL, 1, 1),
('无限赏·常驻池', '常驻抽奖池', 'infinite', 'https://example.com/cover2.jpg', NOW(), NULL, 1, 1);

-- 创建测试用户的钱包（示例，实际应该通过用户注册流程自动创建）
-- 注意：需要先有用户才能创建钱包

-- ============================================
-- 11. 创建视图（可选）
-- ============================================

-- 用户综合信息视图
CREATE OR REPLACE VIEW `v_user_summary` AS
SELECT 
  u.id,
  u.nickname,
  u.avatar,
  u.level,
  u.experience,
  u.status,
  w.balance_coin,
  w.points,
  w.total_recharge,
  w.total_consumption
FROM `user` u
LEFT JOIN `wallet` w ON u.id = w.user_id;

-- 奖池统计视图
CREATE OR REPLACE VIEW `v_pool_statistics` AS
SELECT 
  p.id AS pool_id,
  p.title,
  p.type,
  p.status,
  COUNT(DISTINCT do.user_id) AS participant_count,
  COUNT(do.id) AS total_draws,
  COUNT(dr.id) AS total_results,
  SUM(do.amount_coin) AS total_consumption
FROM `pool` p
LEFT JOIN `draw_order` do ON p.id = do.pool_id
LEFT JOIN `draw_result` dr ON do.id = dr.order_id
GROUP BY p.id, p.title, p.type, p.status;

-- ============================================
-- 完成
-- ============================================
SELECT 'Database initialization completed successfully!' AS message;

