# 图片加载问题诊断指南

## 步骤1：检查API响应

在浏览器中访问以下URL，检查API是否返回正确的数据：

### 1. 检查排行榜图片配置
```
https://springboot-4uje-prod-2g7n9rxrf49014b1.sh.run.tcloudbase.com/api/home-images?category=rank
```

**期望响应**：
```json
{
  "code": 0,
  "data": {
    "id": 1,
    "url": "/assets/images/home/paihangbang1.png",
    "sortOrder": 1
  }
}
```

### 2. 检查一番赏图片配置
```
https://springboot-4uje-prod-2g7n9rxrf49014b1.sh.run.tcloudbase.com/api/home-images?category=fanfare
```

**期望响应**：
```json
{
  "code": 0,
  "data": {
    "id": 1,
    "url": "/assets/images/home/yifanshang1.png",
    "sortOrder": 1
  }
}
```

### 3. 检查福利中心图片配置
```
https://springboot-4uje-prod-2g7n9rxrf49014b1.sh.run.tcloudbase.com/api/home-images?category=welfare
```

## 步骤2：检查图片文件是否存在

访问以下URL，检查图片文件是否能直接访问：

### 排行榜图片
```
https://springboot-4uje-prod-2g7n9rxrf49014b1.sh.run.tcloudbase.com/api/assets/images/home/paihangbang1.png
```

### 一番赏图片
```
https://springboot-4uje-prod-2g7n9rxrf49014b1.sh.run.tcloudbase.com/api/assets/images/home/yifanshang1.png
```

### 福利中心图片
```
https://springboot-4uje-prod-2g7n9rxrf49014b1.sh.run.tcloudbase.com/api/assets/images/home/fulizhongxin1.png
```

**如果返回404**：说明图片文件不存在于Docker容器中，需要检查部署包是否包含这些文件。

## 步骤3：检查数据库配置

在云托管MySQL中执行以下SQL，检查配置是否正确：

```sql
-- 检查排行榜配置
SELECT * FROM home_image_config WHERE category = 'rank' AND selected = 1;

-- 检查一番赏配置
SELECT * FROM home_image_config WHERE category = 'fanfare' AND selected = 1;

-- 检查福利中心配置
SELECT * FROM home_image_config WHERE category = 'welfare' AND selected = 1;
```

**期望结果**：每个分类应该至少有一条记录，且 `selected = 1`。

## 步骤4：检查图片URL格式

如果API返回的数据中，`url` 字段的格式不正确，可能导致图片无法加载。

**正确的URL格式应该是**：
- `/assets/images/home/paihangbang1.png`（相对路径）
- 或者 `https://...`（完整URL）

**错误的URL格式**：
- `assets/images/home/paihangbang1.png`（缺少前导斜杠）
- `../assets/images/home/paihangbang1.png`（相对路径不正确）

## 常见问题排查

### 问题1：API返回 `{"code": 0, "data": null}`
**原因**：数据库中没有该分类的选中图片配置
**解决**：在管理后台选择该分类的图片并设置为"选中"状态

### 问题2：API返回正确的URL，但图片404
**原因**：图片文件不存在于Docker容器中
**解决**：
1. 检查 `backend/miniprogram/assets/images/home/` 目录中是否有对应的图片文件
2. 重新执行 `scripts/create-deploy-package.bat` 创建部署包
3. 重新部署到云托管

### 问题3：小程序中图片URL不正确
**原因**：URL拼接逻辑有问题
**解决**：检查小程序代码中的 `processImageUrl` 函数是否正确处理URL

## 快速修复SQL

如果数据库配置缺失，执行以下SQL：

```sql
-- 确保排行榜配置存在
INSERT INTO home_image_config (category, image_url, selected, sort_order)
SELECT 'rank', '/assets/images/home/paihangbang1.png', 1, 1
WHERE NOT EXISTS (
  SELECT 1 FROM home_image_config 
  WHERE category = 'rank' AND image_url = '/assets/images/home/paihangbang1.png'
);

-- 确保一番赏配置存在
INSERT INTO home_image_config (category, image_url, selected, sort_order)
SELECT 'fanfare', '/assets/images/home/yifanshang1.png', 1, 1
WHERE NOT EXISTS (
  SELECT 1 FROM home_image_config 
  WHERE category = 'fanfare' AND image_url = '/assets/images/home/yifanshang1.png'
);

-- 确保福利中心配置存在
INSERT INTO home_image_config (category, image_url, selected, sort_order)
SELECT 'welfare', '/assets/images/home/fulizhongxin1.png', 1, 1
WHERE NOT EXISTS (
  SELECT 1 FROM home_image_config 
  WHERE category = 'welfare' AND image_url = '/assets/images/home/fulizhongxin1.png'
);
```

