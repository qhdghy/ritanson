-- 首页图片配置表
DROP TABLE IF EXISTS `home_image_config`;
CREATE TABLE `home_image_config` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `category` VARCHAR(50) NOT NULL COMMENT '分类: carousel(轮播), welfare(福利中心), rank(排行榜), fanfare(一番赏), nav_home_1(导航首页初始), nav_home_2(导航首页选中), nav_fanfare_1(导航一番赏初始), nav_fanfare_2(导航一番赏选中), nav_infinite_1(导航无限赏初始), nav_infinite_2(导航无限赏选中), nav_mine_1(导航我的初始), nav_mine_2(导航我的选中)',
  `image_url` VARCHAR(500) NOT NULL COMMENT '图片URL',
  `selected` TINYINT NOT NULL DEFAULT 0 COMMENT '是否选中: 0=未选中, 1=选中',
  `sort_order` INT DEFAULT 0 COMMENT '排序（轮播区使用）',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_category` (`category`),
  KEY `idx_selected` (`selected`),
  KEY `idx_category_selected` (`category`, `selected`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='首页图片配置表';

