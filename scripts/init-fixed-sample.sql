USE ritanson;

-- 示例奖品（若已存在可忽略重复报错）
INSERT INTO prize (name, type_id, rarity, icon_url, created_at, updated_at)
VALUES
('刀皮A赏', 3, 'legendary', NULL, NOW(), NOW()),
('刀皮B赏', 3, 'epic', NULL, NOW(), NOW()),
('游戏币100', 1, 'common', NULL, NOW(), NOW())
ON DUPLICATE KEY UPDATE updated_at = NOW();

-- 取一个一番赏池作为示例
SET @poolId = (SELECT id FROM pool WHERE type = 'fanfare' ORDER BY id ASC LIMIT 1);

-- 初始化一番赏库存
INSERT INTO pool_prize_fixed (pool_id, prize_id, grade, stock_total, stock_left, sort_order, created_at, updated_at)
SELECT @poolId, p.id,
       CASE p.name WHEN '刀皮A赏' THEN 'A' WHEN '刀皮B赏' THEN 'B' ELSE 'C' END AS grade,
       CASE p.name WHEN '刀皮A赏' THEN 1 WHEN '刀皮B赏' THEN 5 ELSE 50 END AS stock_total,
       CASE p.name WHEN '刀皮A赏' THEN 1 WHEN '刀皮B赏' THEN 5 ELSE 50 END AS stock_left,
       0, NOW(), NOW()
FROM prize p
WHERE p.name IN ('刀皮A赏','刀皮B赏','游戏币100');

SELECT 'Initialized fixed pool sample data' AS message, @poolId AS pool_id;


