USE ritanson;

-- 创建测试用户与钱包（如已存在将忽略或更新）
INSERT INTO `user` (openid, nickname, status, created_at, updated_at)
VALUES ('test-openid-1', '测试用户1', 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE nickname = VALUES(nickname), updated_at = NOW();

SET @uid = (SELECT id FROM `user` WHERE openid = 'test-openid-1' LIMIT 1);

INSERT INTO wallet (user_id, balance_coin, total_recharge, total_consumption, points, version, created_at, updated_at)
VALUES (@uid, 100000, 100000, 0, 0, 0, NOW(), NOW())
ON DUPLICATE KEY UPDATE balance_coin = 100000, updated_at = NOW();

SELECT 'Initialized test user and wallet' AS message, @uid AS user_id;


