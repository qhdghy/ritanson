-- 快速修复首页图片配置
-- 如果配置不存在则插入，如果存在但未选中则更新为选中

-- 排行榜（rank）
INSERT INTO home_image_config (category, image_url, selected, sort_order)
VALUES ('rank', '/assets/images/home/paihangbang1.png', 1, 1)
ON DUPLICATE KEY UPDATE selected = 1;

-- 如果上面的语句因为缺少唯一索引而失败，使用下面的方式：
-- 先删除再插入（安全方式）
DELETE FROM home_image_config WHERE category = 'rank' AND image_url = '/assets/images/home/paihangbang1.png';
INSERT INTO home_image_config (category, image_url, selected, sort_order)
VALUES ('rank', '/assets/images/home/paihangbang1.png', 1, 1);

-- 一番赏（fanfare）
DELETE FROM home_image_config WHERE category = 'fanfare' AND image_url = '/assets/images/home/yifanshang1.png';
INSERT INTO home_image_config (category, image_url, selected, sort_order)
VALUES ('fanfare', '/assets/images/home/yifanshang1.png', 1, 1);

-- 福利中心（welfare）
DELETE FROM home_image_config WHERE category = 'welfare' AND image_url = '/assets/images/home/fulizhongxin1.png';
INSERT INTO home_image_config (category, image_url, selected, sort_order)
VALUES ('welfare', '/assets/images/home/fulizhongxin1.png', 1, 1);

-- 验证：查询所有配置
SELECT category, image_url, selected, sort_order 
FROM home_image_config 
WHERE category IN ('rank', 'fanfare', 'welfare')
ORDER BY category, sort_order;

