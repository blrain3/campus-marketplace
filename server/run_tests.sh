#!/bin/bash
# 启动干净的 MySQL、载入 schema+data、跑接口层测试
set -e
cd /root/projects/campus-marketplace/server

echo "== 1. 重启 MySQL 容器 =="
docker rm -f cm-mysql >/dev/null 2>&1 || true
docker run -d --name cm-mysql -e MYSQL_ROOT_PASSWORD=rootpwd -p 3306:3306 \
  mysql:8.0 --ngram_token_size=2 --character-set-server=utf8mb4 \
  --collation-server=utf8mb4_0900_ai_ci >/dev/null
for i in $(seq 1 60); do
  docker exec cm-mysql mysql -uroot -prootpwd -e 'SELECT 1' >/dev/null 2>&1 && break
  sleep 2
done
echo "   MySQL 就绪"

echo "== 2. 建库与账号 =="
docker exec -i cm-mysql mysql -uroot -prootpwd -e "
  CREATE DATABASE IF NOT EXISTS campus_marketplace DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
  CREATE USER IF NOT EXISTS 'campus'@'%' IDENTIFIED BY 'campus123';
  GRANT ALL PRIVILEGES ON campus_marketplace.* TO 'campus'@'%';
  FLUSH PRIVILEGES;"

echo "== 3. 导入 schema 与种子数据 =="
docker exec -i cm-mysql mysql --default-character-set=utf8mb4 -uroot -prootpwd < src/main/resources/schema.sql
docker exec -i cm-mysql mysql --default-character-set=utf8mb4 -uroot -prootpwd < src/main/resources/data.sql
echo "   表数量: $(docker exec -i cm-mysql mysql -uroot -prootpwd -N -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='campus_marketplace'")"

echo "== 4. 运行测试 =="
mvn -B test 2>&1 | tail -60
