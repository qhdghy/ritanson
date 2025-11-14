USE ritanson;

-- 钱包流水表（扣费占位/确认/回滚）
CREATE TABLE IF NOT EXISTS `wallet_ledger` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '流水ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `change_amount` BIGINT NOT NULL COMMENT '变动金额（正加负减，单位：分）',
  `type` VARCHAR(30) NOT NULL COMMENT '类型: draw, recharge, refund 等',
  `order_no` VARCHAR(64) DEFAULT NULL COMMENT '关联业务单号',
  `order_id` BIGINT DEFAULT NULL COMMENT '关联业务订单ID',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '0=待确认,1=已确认,2=已回滚',
  `remark` VARCHAR(200) DEFAULT NULL COMMENT '备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_order_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='钱包流水表';


