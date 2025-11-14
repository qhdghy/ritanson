-- 初始化公告数据
USE ritanson;

-- 清空现有数据（可选）
DELETE FROM banner;

-- 插入公告示例数据
INSERT INTO `banner` (`title`, `image_url`, `link_type`, `link_url`, `click_action`, `sort_order`, `status`)
VALUES
('开服公告', 'https://example.com/banner1.jpg', 'url', 'https://example.com', 'jump_url', 1, 1),
('版本更新', 'https://example.com/banner2.jpg', 'none', NULL, 'show_image', 2, 1);

-- 验证数据
SELECT COUNT(*) AS banner_count FROM banner;

