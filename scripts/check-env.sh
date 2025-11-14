#!/bin/bash

# ==========================================
# 三角洲抽奖小程序 - 环境检查脚本
# ==========================================
# 用于检查开发环境是否准备就绪

echo "=========================================="
echo "三角洲抽奖小程序 - 环境检查"
echo "=========================================="
echo ""

ERROR_COUNT=0
WARNING_COUNT=0

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 检查函数
check_command() {
    if command -v $1 &> /dev/null; then
        VERSION=$($1 --version 2>&1 | head -n 1)
        echo -e "${GREEN}✓${NC} $1: $VERSION"
        return 0
    else
        echo -e "${RED}✗${NC} $1: 未安装"
        ERROR_COUNT=$((ERROR_COUNT + 1))
        return 1
    fi
}

check_java() {
    if command -v java &> /dev/null; then
        VERSION=$(java -version 2>&1 | head -n 1 | awk -F '"' '{print $2}')
        MAJOR_VERSION=$(echo $VERSION | cut -d'.' -f1)
        if [ "$MAJOR_VERSION" -ge 17 ]; then
            echo -e "${GREEN}✓${NC} Java: $VERSION (>= 17)"
        else
            echo -e "${RED}✗${NC} Java: $VERSION (需要 >= 17)"
            ERROR_COUNT=$((ERROR_COUNT + 1))
        fi
    else
        echo -e "${RED}✗${NC} Java: 未安装"
        ERROR_COUNT=$((ERROR_COUNT + 1))
    fi
}

check_file() {
    if [ -f "$1" ]; then
        echo -e "${GREEN}✓${NC} $2: 已创建"
        return 0
    else
        echo -e "${YELLOW}⚠${NC} $2: 未创建 (可选)"
        WARNING_COUNT=$((WARNING_COUNT + 1))
        return 1
    fi
}

# 1. 检查 Java 环境
echo "1. Java 环境检查"
echo "----------------------------------------"
check_java
if command -v mvn &> /dev/null; then
    MVN_VERSION=$(mvn -version 2>&1 | head -n 1)
    echo -e "${GREEN}✓${NC} Maven: $MVN_VERSION"
elif command -v gradle &> /dev/null; then
    GRADLE_VERSION=$(gradle -version 2>&1 | head -n 1)
    echo -e "${GREEN}✓${NC} Gradle: $GRADLE_VERSION"
else
    echo -e "${YELLOW}⚠${NC} Maven 或 Gradle: 未安装（至少需要其中一个）"
    WARNING_COUNT=$((WARNING_COUNT + 1))
fi
echo ""

# 2. 检查 Node.js 环境（小程序开发需要）
echo "2. Node.js 环境检查（小程序开发）"
echo "----------------------------------------"
if command -v node &> /dev/null; then
    NODE_VERSION=$(node -v)
    NODE_MAJOR=$(echo $NODE_VERSION | cut -d'v' -f2 | cut -d'.' -f1)
    if [ "$NODE_MAJOR" -ge 16 ]; then
        echo -e "${GREEN}✓${NC} Node.js: $NODE_VERSION (>= 16)"
    else
        echo -e "${YELLOW}⚠${NC} Node.js: $NODE_VERSION (推荐 >= 16)"
        WARNING_COUNT=$((WARNING_COUNT + 1))
    fi
    check_command npm
else
    echo -e "${YELLOW}⚠${NC} Node.js: 未安装（小程序开发需要）"
    WARNING_COUNT=$((WARNING_COUNT + 1))
fi
echo ""

# 3. 检查数据库环境
echo "3. 数据库环境检查"
echo "----------------------------------------"
check_command mysql
if command -v mysql &> /dev/null; then
    # 尝试连接数据库
    if mysql -u root -p -e "SELECT 1" &> /dev/null 2>&1; then
        echo -e "${GREEN}✓${NC} MySQL: 可以连接"
    else
        echo -e "${YELLOW}⚠${NC} MySQL: 无法连接（可能需要输入密码或未启动）"
        WARNING_COUNT=$((WARNING_COUNT + 1))
    fi
fi
echo ""

# 4. 检查 Redis 环境
echo "4. Redis 环境检查"
echo "----------------------------------------"
if command -v redis-cli &> /dev/null; then
    if redis-cli ping &> /dev/null 2>&1; then
        echo -e "${GREEN}✓${NC} Redis: 已启动并可连接"
    else
        echo -e "${YELLOW}⚠${NC} Redis: 未启动或无法连接"
        WARNING_COUNT=$((WARNING_COUNT + 1))
    fi
else
    echo -e "${YELLOW}⚠${NC} Redis: 未安装或未在 PATH 中"
    WARNING_COUNT=$((WARNING_COUNT + 1))
fi
echo ""

# 5. 检查 Git
echo "5. Git 环境检查"
echo "----------------------------------------"
check_command git
echo ""

# 6. 检查配置文件
echo "6. 配置文件检查"
echo "----------------------------------------"
check_file "backend/src/main/resources/application.yml" "Spring Boot 配置文件"
check_file ".env" "环境变量文件"
check_file "scripts/init-db.sql" "数据库初始化脚本"
echo ""

# 7. 检查微信开发者工具
echo "7. 微信开发者工具检查"
echo "----------------------------------------"
if [ -d "/Applications/wechatwebdevtools.app" ] || [ -f "$HOME/.wechat_dev_tools" ]; then
    echo -e "${GREEN}✓${NC} 微信开发者工具: 可能已安装"
else
    echo -e "${YELLOW}⚠${NC} 微信开发者工具: 未检测到（请手动检查）"
    WARNING_COUNT=$((WARNING_COUNT + 1))
fi
echo ""

# 总结
echo "=========================================="
echo "检查完成"
echo "=========================================="
if [ $ERROR_COUNT -eq 0 ] && [ $WARNING_COUNT -eq 0 ]; then
    echo -e "${GREEN}✓ 所有检查通过！环境准备完成。${NC}"
    exit 0
elif [ $ERROR_COUNT -eq 0 ]; then
    echo -e "${YELLOW}⚠ 有 $WARNING_COUNT 个警告，但可以继续开发。${NC}"
    exit 0
else
    echo -e "${RED}✗ 有 $ERROR_COUNT 个错误，$WARNING_COUNT 个警告，请先解决错误。${NC}"
    exit 1
fi

