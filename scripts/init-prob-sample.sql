USE ritanson;

-- 选择一个无限赏奖池（若不存在则创建）
SET @poolId = (SELECT id FROM pool WHERE type = 'infinite' ORDER BY id ASC LIMIT 1);

INSERT INTO pool (title, description, type, cover_image, start_time, end_time, status, sort_order)
SELECT '无限赏·示例池', '示例概率奖池', 'infinite', NULL, NOW(), NULL, 1, 1
WHERE @poolId IS NULL;

SET @poolId = COALESCE(@poolId, LAST_INSERT_ID());

-- 插入示例奖品（若不存在）
INSERT INTO prize (name, type_id, rarity, icon_url, created_at, updated_at)
VALUES
('稀有皮肤', 3, 'epic', NULL, NOW(), NOW()),
('常见皮肤', 3, 'common', NULL, NOW(), NOW())
ON DUPLICATE KEY UPDATE updated_at = NOW();

SET @pid1 = (SELECT id FROM prize WHERE name = '稀有皮肤' LIMIT 1);
SET @pid2 = (SELECT id FROM prize WHERE name = '常见皮肤' LIMIT 1);

-- 概率配置（active=1）
INSERT INTO pool_prize_prob (pool_id, prize_id, weight, rarity, version, is_active, created_at, updated_at)
VALUES
(@poolId, @pid1, 1, 'epic', 1, 1, NOW(), NOW()),
(@poolId, @pid2, 9, 'common', 1, 1, NOW(), NOW());

SELECT 'Initialized infinite pool prob data' AS message, @poolId AS pool_id;


