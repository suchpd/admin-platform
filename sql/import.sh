#!/usr/bin/env bash
# =====================================================================
# 数据库初始化脚本（Ubuntu / Linux）
#
# 用法：
#   chmod +x import.sh
#   ./import.sh                                   # 交互输入密码，默认 root@127.0.0.1
#   ./import.sh -u root -h 127.0.0.1 -P 3306      # 指定账号、地址、端口
#   ./import.sh -f /opt/sql/init_database.sql     # 指定其他 SQL 文件
#
# 注意：本文件必须保持 LF 换行。若在 Windows 上编辑过，先执行
#       sed -i 's/\r$//' import.sh
# =====================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SQL_FILE="${SCRIPT_DIR}/init_database.sql"
DB_USER="root"
DB_HOST="127.0.0.1"
DB_PORT="3306"

while getopts "u:h:P:f:" opt; do
  case $opt in
    u) DB_USER="$OPTARG" ;;
    h) DB_HOST="$OPTARG" ;;
    P) DB_PORT="$OPTARG" ;;
    f) SQL_FILE="$OPTARG" ;;
    *) echo "用法: $0 [-u 用户] [-h 主机] [-P 端口] [-f SQL文件]"; exit 1 ;;
  esac
done

[ -f "$SQL_FILE" ] || { echo "找不到 SQL 文件: $SQL_FILE"; exit 1; }

if ! command -v mysql >/dev/null 2>&1; then
  echo "未安装 mysql 客户端，请先执行:"
  echo "  sudo apt update && sudo apt install -y mysql-client"
  exit 1
fi

echo "SQL 文件 : $SQL_FILE"
echo "目标实例 : ${DB_USER}@${DB_HOST}:${DB_PORT}"
echo ""

read -rsp "请输入 MySQL 密码（输入时不显示）: " DB_PASS
echo ""
echo "开始执行，请稍候..."

# 通过环境变量传密码，不进入 ps 输出和 shell 历史
export MYSQL_PWD="$DB_PASS"

mysql -u"$DB_USER" -h"$DB_HOST" -P"$DB_PORT" \
      --default-character-set=utf8mb4 \
      < "$SQL_FILE"

echo ""
echo "执行完成，校验结果："
mysql -u"$DB_USER" -h"$DB_HOST" -P"$DB_PORT" \
      --default-character-set=utf8mb4 \
      -e "SELECT COUNT(*) AS table_count FROM information_schema.tables WHERE table_schema='admin_platform';"

unset MYSQL_PWD
echo ""
echo "完成。"
