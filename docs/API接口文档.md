# 三角洲抽奖平台 —— API接口文档

## 1. 基础说明

### 1.1 接口规范
- **基础URL**: `https://your-domain.com/api`
- **协议**: HTTPS
- **数据格式**: JSON
- **字符编码**: UTF-8

### 1.2 通用响应格式

#### 成功响应
```json
{
  "code": 0,
  "msg": "success",
  "data": {},
  "timestamp": 1704067200000
}
```

#### 错误响应
```json
{
  "code": 1001,
  "msg": "参数错误",
  "data": null,
  "timestamp": 1704067200000
}
```

### 1.3 错误码定义

| 错误码 | 说明 |
|--------|------|
| 0 | 成功 |
| 1000-1999 | 用户相关错误 |
| 2000-2999 | 业务逻辑错误 |
| 3000-3999 | 系统错误 |
| 4000-4999 | 参数错误 |

#### 详细错误码

**用户相关 (1000-1999)**
- 1001: 未登录
- 1002: 登录已过期
- 1003: 权限不足
- 1004: 账户被封禁
- 1005: 余额不足

**业务逻辑 (2000-2999)**
- 2001: 奖池不存在
- 2002: 奖池未开启
- 2003: 奖池已售罄
- 2004: 库存不足
- 2005: 已达到每日抽奖上限
- 2006: 抽奖频率过快

**系统错误 (3000-3999)**
- 3001: 系统繁忙
- 3002: 数据库错误
- 3003: 缓存错误
- 3004: 第三方服务异常

**参数错误 (4000-4999)**
- 4001: 缺少必要参数
- 4002: 参数类型错误
- 4003: 参数格式错误

### 1.4 认证方式

所有需要认证的接口需在请求头中携带 Token:

```
Authorization: Bearer <token>
```

## 2. 用户认证接口

### 2.1 微信登录
**接口**: `POST /auth/login/wechat`

**请求参数**:
```json
{
  "code": "微信授权code"
}
```

**响应数据**:
```json
{
  "token": "JWT Token",
  "user": {
    "id": 1,
    "nickname": "用户昵称",
    "avatar": "头像URL",
    "level": 1
  }
}
```

### 2.2 刷新Token
**接口**: `POST /auth/refresh`

**请求头**:
```
Authorization: Bearer <refresh_token>
```

**响应数据**:
```json
{
  "token": "新的JWT Token"
}
```

## 3. 用户信息接口

### 3.1 获取用户信息
**接口**: `GET /user/info`

**响应数据**:
```json
{
  "id": 1,
  "nickname": "用户昵称",
  "avatar": "头像URL",
  "level": 1,
  "experience": 1000,
  "wallet": {
    "balance_coin": 10000,
    "points": 500
  }
}
```

### 3.2 更新用户信息
**接口**: `PUT /user/info`

**请求参数**:
```json
{
  "nickname": "新昵称",
  "game_account": "游戏账号"
}
```

## 4. 充值接口

### 4.1 创建充值订单
**接口**: `POST /recharge/create`

**请求参数**:
```json
{
  "amount": 100  // 充值金额（元）
}
```

**响应数据**:
```json
{
  "order_no": "R202312010001",
  "pay_info": {
    "prepay_id": "wx_prepay_id",
    "sign": "签名",
    "timestamp": "时间戳",
    "nonce_str": "随机字符串"
  }
}
```

### 4.2 支付回调
**接口**: `POST /recharge/notify`

**说明**: 微信支付回调接口，由微信服务器调用

### 4.3 查询充值订单
**接口**: `GET /recharge/orders`

**请求参数**:
```
page: 页码
page_size: 每页数量
```

**响应数据**:
```json
{
  "list": [
    {
      "order_no": "R202312010001",
      "amount": 100,
      "coins": 1000,
      "status": 1,
      "created_at": "2023-12-01 10:00:00"
    }
  ],
  "total": 100,
  "page": 1,
  "page_size": 20
}
```

## 5. 奖池接口

### 5.1 获取奖池列表
**接口**: `GET /pools`

**请求参数**:
```
type: 奖池类型 (fanfare/infinite/wish)
status: 状态 (1=进行中, 2=已结束)
```

**响应数据**:
```json
{
  "list": [
    {
      "id": 1,
      "title": "刀皮一番赏",
      "type": "fanfare",
      "cover_image": "封面图URL",
      "status": 1,
      "total_count": 100,
      "left_count": 50
    }
  ]
}
```

### 5.2 获取奖池详情
**接口**: `GET /pools/{id}`

**响应数据**:
```json
{
  "id": 1,
  "title": "刀皮一番赏",
  "description": "奖池描述",
  "type": "fanfare",
  "cover_image": "封面图URL",
  "start_time": "2023-12-01 10:00:00",
  "end_time": "2023-12-31 23:59:59",
  "prizes": [
    {
      "id": 1,
      "name": "刀皮A赏",
      "rarity": "legendary",
      "icon_url": "图标URL",
      "grade": "A",
      "stock_left": 1,
      "prob": 0.01
    }
  ],
  "draw_prices": {
    "single": 10,
    "five": 45,
    "ten": 85
  }
}
```

### 5.3 获取抽奖记录
**接口**: `GET /pools/{id}/records`

**请求参数**:
```
limit: 获取数量（默认20）
```

**响应数据**:
```json
{
  "list": [
    {
      "user_id": 1,
      "nickname": "用户A",
      "prize_name": "刀皮A赏",
      "grade": "A",
      "created_at": "2023-12-01 10:00:00"
    }
  ]
}
```

## 6. 抽奖接口

### 6.1 抽奖
**接口**: `POST /draw`

**请求参数**:
```json
{
  "pool_id": 1,
  "count": 10,  // 抽奖次数: 1, 5, 10, 或指定数量（ALL IN）
  "skip_animation": false  // 是否跳过动画
}
```

**响应数据**:
```json
{
  "order_no": "D202312010001",
  "results": [
    {
      "prize_id": 1,
      "prize_name": "刀皮A赏",
      "rarity": "legendary",
      "grade": "A",
      "icon_url": "图标URL"
    }
  ],
  "pool_info": {
    "left_count": 49
  }
}
```

## 7. 背包接口

### 7.1 获取背包列表
**接口**: `GET /inventory`

**请求参数**:
```
status: 状态筛选 (1=库存中, 2=申请发放中, 3=已发放, 4=已分解)
rarity: 稀有度筛选
type_id: 类型筛选
page: 页码
page_size: 每页数量
```

**响应数据**:
```json
{
  "list": [
    {
      "id": 1,
      "prize_id": 1,
      "prize_name": "刀皮A赏",
      "rarity": "legendary",
      "icon_url": "图标URL",
      "quantity": 1,
      "status": 1,
      "created_at": "2023-12-01 10:00:00"
    }
  ],
  "total": 100,
  "page": 1,
  "page_size": 20
}
```

### 7.2 批量分解
**接口**: `POST /inventory/dismantle`

**请求参数**:
```json
{
  "inventory_ids": [1, 2, 3]  // 库存ID数组
}
```

**响应数据**:
```json
{
  "points_gained": 500  // 获得的积分
}
```

## 8. 兑换接口

### 8.1 申请兑换
**接口**: `POST /redeem/apply`

**请求参数**:
```json
{
  "inventory_ids": [1],
  "game_account": "游戏账号",
  "remark": "备注"
}
```

**响应数据**:
```json
{
  "request_no": "RE202312010001",
  "status": "pending"
}
```

### 8.2 查询兑换记录
**接口**: `GET /redeem/requests`

**请求参数**:
```
status: 状态筛选
page: 页码
page_size: 每页数量
```

**响应数据**:
```json
{
  "list": [
    {
      "request_no": "RE202312010001",
      "prizes": [
        {
          "prize_name": "刀皮A赏",
          "quantity": 1
        }
      ],
      "status": 1,
      "created_at": "2023-12-01 10:00:00"
    }
  ],
  "total": 10
}
```

## 9. 许愿赏屋接口

### 9.1 获取赏屋列表
**接口**: `GET /wish/houses`

**响应数据**:
```json
{
  "list": [
    {
      "id": 1,
      "title": "1K福利屋",
      "tier": "1K",
      "cover_image": "封面图URL",
      "participation_count": 100,
      "prizes": [
        {
          "prize_id": 1,
          "prize_name": "刀皮A赏"
        }
      ]
    }
  ]
}
```

### 9.2 获取赏屋详情
**接口**: `GET /wish/houses/{id}`

**响应数据**:
```json
{
  "id": 1,
  "title": "1K福利屋",
  "description": "描述",
  "tier": "1K",
  "participation_count": 100,
  "prizes": [
    {
      "prize_id": 1,
      "prize_name": "刀皮A赏",
      "prob": 0.01
    }
  ]
}
```

### 9.3 参与赏屋
**接口**: `POST /wish/participate`

**请求参数**:
```json
{
  "house_id": 1
}
```

## 10. 排行榜接口

### 10.1 获取排行榜
**接口**: `GET /ranking`

**请求参数**:
```
type: 排行类型 (draws=抽奖次数, consumption=消费金额)
period: 周期 (day/week/month/all)
```

**响应数据**:
```json
{
  "my_rank": 10,
  "list": [
    {
      "rank": 1,
      "user_id": 1,
      "nickname": "用户A",
      "avatar": "头像URL",
      "value": 1000
    }
  ]
}
```

## 11. 公告接口

### 11.1 获取公告列表
**接口**: `GET /banners`

**响应数据**:
```json
{
  "list": [
    {
      "id": 1,
      "title": "活动公告",
      "image_url": "图片URL",
      "link_type": "image",
      "click_action": "show_image"
    }
  ]
}
```

## 12. 统计接口（管理端）

### 12.1 数据概览
**接口**: `GET /admin/stats/overview`

**请求参数**:
```
start_date: 开始日期
end_date: 结束日期
```

**响应数据**:
```json
{
  "total_users": 10000,
  "total_recharge": 1000000,
  "total_consumption": 900000,
  "total_draws": 50000,
  "total_prizes": 45000
}
```

### 12.2 奖池统计
**接口**: `GET /admin/stats/pools/{id}`

**响应数据**:
```json
{
  "pool_id": 1,
  "participant_count": 1000,
  "total_draws": 5000,
  "total_consumption": 50000,
  "prize_distribution": {
    "A": 10,
    "B": 50,
    "C": 200
  }
}
```

## 13. 管理后台接口

### 13.1 奖池管理

#### 创建奖池
**接口**: `POST /admin/pools`

**请求参数**:
```json
{
  "title": "奖池标题",
  "type": "fanfare",
  "prizes": [
    {
      "prize_id": 1,
      "stock": 10,
      "grade": "A"
    }
  ]
}
```

#### 更新奖池
**接口**: `PUT /admin/pools/{id}`

#### 删除奖池
**接口**: `DELETE /admin/pools/{id}`

### 13.2 奖品管理

#### 创建奖品
**接口**: `POST /admin/prizes`

**请求参数**:
```json
{
  "name": "奖品名称",
  "type_id": 1,
  "rarity": "legendary",
  "icon_url": "图标URL",
  "game_item_id": "item_001"
}
```

### 13.3 用户管理

#### 获取用户列表
**接口**: `GET /admin/users`

#### 封禁用户
**接口**: `POST /admin/users/{id}/ban`

**请求参数**:
```json
{
  "reason": "违规原因",
  "until": "2024-12-31 23:59:59"  // null为永久
}
```

## 14. 安全接口

### 14.1 上传图片
**接口**: `POST /upload/image`

**请求参数**:
```
file: 图片文件（multipart/form-data）
```

**响应数据**:
```json
{
  "url": "图片URL"
}
```

### 14.2 获取配置
**接口**: `GET /config`

**响应数据**:
```json
{
  "exchange_rate": 10,
  "draw_prices": {
    "single": 10,
    "five": 45,
    "ten": 85
  }
}
```

## 15. WebSocket接口（实时推送）

### 15.1 连接地址
```
wss://your-domain.com/ws
```

### 15.2 消息类型

#### 中奖通知
```json
{
  "type": "prize_notification",
  "data": {
    "prize_name": "刀皮A赏",
    "rarity": "legendary"
  }
}
```

#### 系统通知
```json
{
  "type": "system_notification",
  "data": {
    "title": "系统维护",
    "content": "将于今晚进行系统维护"
  }
}
```

---

**注意**: 本接口文档为初始版本，后续可能根据开发进展进行调整和完善。

