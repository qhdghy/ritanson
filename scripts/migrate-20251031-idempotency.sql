USE ritanson;

-- 为抽奖订单增加幂等键并建立唯一索引（若已存在则忽略错误）
ALTER TABLE draw_order
    ADD COLUMN IF NOT EXISTS idempotency_key VARCHAR(100) NULL AFTER order_no;

-- MySQL 8 不支持 IF NOT EXISTS 于索引，先判断后创建（需要在客户端执行或忽略错误）
CREATE UNIQUE INDEX idx_draw_order_idem ON draw_order(idempotency_key);


