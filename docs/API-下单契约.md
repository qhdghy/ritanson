# 抽奖下单接口契约（v1）

目标：统一“一番赏/无限赏”下单流程，保障幂等、安全与可观测。

## 1. 路由
- 创建订单（统一）：`POST /api/draw/orders`
- 查询订单：`GET /api/draw/orders/{orderId}`
- 查询结果（可选）：`GET /api/draw/orders/{orderId}/result`

## 2. 认证
- Header: `Authorization: Bearer <JWT>`（后续接入）

## 3. 请求（Create）
```json
POST /api/draw/orders
{
  "poolId": 1,
  "mode": "fanfare", // fanfare | infinite
  "count": 3,         // 随机数量；无限赏/一番赏随机均可；与 numbers 二选一
  "numbers": [12, 33],// 一番赏指定编号；与 count 二选一
  "clientOrderId": "clt-1700000000000" // 可选，客户端幂等键
}
```

约束：
- `mode=fanfare`：`numbers` 有值时按指定编号；仅 `count` 有值时随机抽 `count` 个未售编号
- `mode=infinite`：仅使用 `count`
- 单次最大数量：`count <= 10`（可配）

## 4. 响应（Create）
```json
200 OK
{
  "orderId": "DR20251031-000001",
  "poolId": 1,
  "mode": "fanfare",
  "count": 3,
  "numbers": [12,33,77],        // 实际锁定的编号（fanfare 随机时返回）
  "status": "created",         // created | paying | success | failed | canceled
  "pay": {                      // 若接入支付
    "enable": false,
    "channel": "wxpay",
    "payload": {}
  },
  "expiresAt": 1700003600000    // 订单过期时间（ms）
}
```

## 5. 错误码
- 4001 参数不合法（poolId/mode/count/numbers 校验失败）
- 4002 编号已售或超出可用范围（fanfare）
- 4003 随机数量超过剩余库存
- 4004 池已关闭/未开始
- 4005 用户余额不足/未充值
- 4090 幂等冲突（clientOrderId 已使用）
- 4290 频率限制（风控）
- 5000 系统错误

示例：
```json
409 CONFLICT
{ "code": 4090, "msg": "Idempotency conflict" }
```

## 6. 状态流转
- created → paying（需要支付）→ success | failed
- created → success（内部扣费/免支付）
- created → canceled（超时或用户取消）
- 任一失败均写审计日志并可重试

## 7. 幂等
- `clientOrderId` + 用户ID 唯一，重复请求返回同一订单
- 服务端也生成全局 `orderId`（雪花/时间序列）

## 8. 事务与并发（关键）
- 一番赏：
  - 使用 Redis 分布式锁或 Lua 脚本对编号库存做原子校验与扣减
  - 先锁定编号（状态：locked），支付成功后转为 sold；超时自动释放
- 无限赏：
  - 概率采样采用版本化权重表；订单持久化采样结果

## 9. 风控
- 用户日限/分钟速率限制
- IP/设备黑名单
- 同池并发抽取限流（保护库存热位）

## 10. 观测
- 重要日志：下单、扣费、采样、扣库存、失败原因
- 指标：成功率、失败率、库存超卖率、延迟P95/P99

## 11. 示例（fanfare 指定编号）
```json
POST /api/draw/orders
{
  "poolId": 1,
  "mode": "fanfare",
  "numbers": [1,2,3],
  "clientOrderId": "clt-1700000001000"
}
```

## 12. 示例（infinite 随机10）
```json
POST /api/draw/orders
{
  "poolId": 2,
  "mode": "infinite",
  "count": 10
}
```

---
后续会基于本契约实现后端真实流程，并逐步替换前端占位调用。
