#!/usr/bin/env bash
# =====================================================================
# 在 Docker 中的 MySQL 容器里执行 SQL 文件
#
# 用法：
#   chmod +x import-docker.sh
#   ./import-docker.sh                          # 自动探测 mysql 容器
#   CONTAINER=admin-mysql ./import-docker.sh    # 指定容器名
#   ./import-docker.sh /opt/sql/init_database.sql
#   DB_USER=root ./import-docker.sh
# =====================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SQL_FILE="${1:-${SCRIPT_DIR}/init_database.sql}"
DB_USER="${DB_USER:-root}"
CONTAINER="${CONTAINER:-}"

[ -f "$SQL_FILE" ] || { echo "找不到 SQL 文件: $SQL_FILE"; exit 1; }
command -v docker >/dev/null 2>&1 || { echo "未安装 docker"; exit 1; }

# 未指定容器时，自动挑第一个镜像名含 mysql 的运行中容器
if [ -z "$CONTAINER" ]; then
  CONTAINER="$(docker ps --format '{{.Names}}|{{.Image}}' | grep -i mysql | head -n1 | cut -d'|' -f1 || true)"
fi

if [ -z "$CONTAINER" ]; then
  echo "未找到运行中的 MySQL 容器。当前运行中的容器："
  docker ps --format 'table {{.Names}}\t{{.Image}}\t{{.Status}}'
  echo ""
  echo "请用 CONTAINER=容器名 ./import-docker.sh 指定"
  exit 1
fi

echo "容器     : $CONTAINER"
echo "SQL 文件 : $SQL_FILE"
echo "数据库用户: $DB_USER"
echo ""

read -rsp "请输入 MySQL 密码（输入时不显示）: " DB_PASS
echo ""
echo "开始执行，请稍候..."

# 先拷进容器，避免宿主机管道在 Windows/WSL 下的编码与换行问题
docker cp "$SQL_FILE" "$CONTAINER":/tmp/_init_database.sql

# MYSQL_PWD 通过容器内环境变量传入，不写进 mysql 命令行
docker exec -i -e MYSQL_PWD="$DB_PASS" "$CONTAINER" \
  mysql -u"$DB_USER" --default-character-set=utf8mb4 -e "source /tmp/_init_database.sql"

docker exec "$CONTAINER" rm -f /tmp/_init_database.sql

echo ""
echo "执行完成，校验结果："
docker exec -e MYSQL_PWD="$DB_PASS" "$CONTAINER" \
  mysql -u"$DB_USER" --default-character-set=utf8mb4 \
  -e "SELECT COUNT(*) AS table_count FROM information_schema.tables WHERE table_schema='admin_platform';"

echo ""
echo "完成。"
