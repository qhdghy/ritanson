# 三角洲定制抽奖小程序

基于《三角洲》游戏的抽奖系统，支持"一番赏"、"无限赏"、"许愿赏屋"等多种抽奖模式。

## 项目简介

本项目是一款微信小程序抽奖系统，通过"一番赏""无限赏"两种模式为玩家提供抽取游戏内道具（游戏币、枪皮、刀皮等）的功能，增强玩家粘性。

## 核心功能

- ✅ **一番赏**: 固定数量奖池，抽完即止
- ✅ **无限赏**: 概率奖池，无限抽取
- ✅ **许愿赏屋**: 官方福利屋，不同档位奖励
- ✅ **虚拟币系统**: 妖气币充值（1元=1币）
- ✅ **背包系统**: 奖品管理、批量分解、兑换申请
- ✅ **人工发放**: 审核后发放至游戏账号
- ✅ **风控系统**: 黑名单、频控、每日限制
- ✅ **后台管理**: 奖池、奖品、概率、库存管理

## 技术栈

### 前端
- 微信小程序原生框架
- TypeScript
- TDesign 组件库

### 后端
- **Java (Spring Boot)** ✅
- MySQL 8.0+
- Redis
- Maven 或 Gradle

### 部署
- 微信云托管
- 微信云数据库

## 项目结构

```
ritanson/
├── docs/                     # 文档目录
│   ├── 功能描述.txt          # 业务需求
│   ├── 详细设计.md           # 详细设计文档
│   ├── 开发计划与进度跟踪.md  # 开发计划
│   ├── 测试用例.md           # 测试用例
│   ├── 项目架构.md           # 技术架构
│   ├── 系统配置说明.md       # 配置说明
│   ├── API接口文档.md        # 接口文档
│   ├── 用户协议.md           # 用户协议
│   └── 隐私政策.md           # 隐私政策
├── scripts/                  # 脚本目录
│   └── init-db.sql          # 数据库初始化脚本
├── resource/                 # 资源目录
│   └── pic/                 # 参考图片
├── miniprogram/             # 小程序端（待开发）
├── backend/                 # 后端服务（待开发）
└── admin/                   # 管理后台（待开发）
```

## 快速开始

### 环境要求

**后端开发**
- **Java >= 17**
- **Maven >= 3.6** 或 **Gradle >= 7.0**
- MySQL >= 8.0
- Redis >= 6.0

**小程序开发**
- Node.js >= 16.0
- npm >= 8.0
- 微信开发者工具

### 安装步骤

1. **克隆项目**
```bash
git clone <repository-url>
cd ritanson
```

2. **初始化数据库**
```bash
mysql -u root -p < scripts/init-db.sql
```

3. **配置环境变量**
```bash
# Spring Boot 配置文件（推荐）
cp backend/application.yml.example backend/src/main/resources/application.yml
# 编辑 application.yml，填入实际配置

# 或使用环境变量（可选，用于覆盖配置）
cp env.example .env
# 编辑 .env 文件，填入相应配置
```

4. **安装依赖**
```bash
# 后端服务（Spring Boot - Maven）
cd backend
mvn clean install

# 小程序端（Node.js）
cd miniprogram
npm install
```

5. **启动开发服务器**
```bash
# 后端（Spring Boot）
cd backend
mvn spring-boot:run
# 默认端口: 8080
# 健康检查: http://localhost:8080/api/actuator/health

# 小程序
# 使用微信开发者工具打开 miniprogram 目录
```

**环境检查**
```bash
# Linux/macOS
bash scripts/check-env.sh

# Windows
scripts\check-env.bat
```

## 文档说明

### 核心文档

- [功能描述.txt](docs/功能描述.txt) - 业务需求文档
- [详细设计.md](docs/详细设计.md) - 包含功能模块、页面设计、技术架构、数据库设计
- [开发计划与进度跟踪.md](docs/开发计划与进度跟踪.md) - 6周开发计划与里程碑
- [测试用例.md](docs/测试用例.md) - 完整测试用例集合
- [项目架构.md](docs/项目架构.md) - 技术栈、目录结构、模块设计
- [系统配置说明.md](docs/系统配置说明.md) - 虚拟币、抽奖、风控等配置
- [API接口文档.md](docs/API接口文档.md) - 完整接口文档
- [用户协议.md](docs/用户协议.md) - 用户协议范本
- [隐私政策.md](docs/隐私政策.md) - 隐私政策范本
- [页面及功能补充介绍](docs/页面及功能补充介绍.md) - 从 docx 自动生成的页面说明与图片资源索引
 - [管理端操作手册](backend/docs/管理端操作手册.md) - 管理端使用说明与操作指引
 - [错误码对照表](backend/docs/错误码对照表.md) - 标准化错误码与处理建议

### 环境准备文档

- [环境准备指南.md](docs/环境准备指南.md) - 详细环境搭建指南（包含 Spring Boot 配置）
- [环境准备清单.md](docs/环境准备清单.md) - 环境准备检查清单
- [项目进度总结.md](docs/项目进度总结.md) - 项目当前进度和下一步计划

## 主要特性

### 虚拟币系统
- 妖气币充值，1元人民币 = 1妖气币
- 支持单抽、5连、10连、ALL IN
- 虚拟币不可兑换回人民币

### 抽奖系统
- **一番赏**: 固定数量库存，实时扣减
- **无限赏**: 概率配置，支持灰度发布和版本回溯
- **许愿赏屋**: 官方福利，展示参与人数和中奖记录

### 风控系统
- 黑名单管理
- 每日抽奖上限
- 突发频控
- 抽奖日志审计

### 发放系统
- 人工审核发放
- 发放记录追踪
- 支持重试机制

## 开发规范

### 代码规范
- 使用 TypeScript
- 遵循 ESLint 规范
- 使用 Prettier 格式化

### Git 提交规范
```
feat: 新功能
fix: 修复bug
docs: 文档更新
style: 代码格式调整
refactor: 重构
test: 测试
chore: 构建/工具相关
```

### 分支管理
- `main`: 主分支
- `dev`: 开发分支
- `feature/*`: 功能分支
- `hotfix/*`: 热修复分支

## 里程碑

- **M0** 需求基线（本周）
- **M1** 架构与底座（第1周）
- **M2** 抽奖核心（第2周）
- **M3** 前端主要页面（第3周）
- **M4** 后台管理（第4周）
- **M5** 联调与优化（第5周）
- **M6** 预发布与灰度（第6周）

## 贡献指南

1. Fork 本项目
2. 创建特性分支 (`git checkout -b feature/AmazingFeature`)
3. 提交改动 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 创建 Pull Request

## 许可证

本项目为内部项目，版权所有。

## 联系方式

如有问题，请联系开发团队。

---

**更新时间**: 2024年12月

