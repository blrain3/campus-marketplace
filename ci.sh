#!/bin/bash
# 一条命令跑完：数据库初始化 + 接口层测试 + 前端构建 + 打包 + 页面层端到端 + 汇总报告
# 用法：./ci.sh            正常执行
#       SKIP_E2E=1 ./ci.sh  只跑接口层
set -uo pipefail
cd "$(dirname "$0")"

TS=$(date +%Y%m%d-%H%M%S)
LOG_DIR="reports"
mkdir -p "$LOG_DIR"
LOG="$LOG_DIR/ci-$TS.log"
REPORT="$LOG_DIR/ci-$TS.md"
APP_OUT="$LOG_DIR/app-$TS.log"
: > "$LOG"

status_build="未执行"
status_api="未执行"
status_web="未执行"
status_e2e="未执行"
api_summary=""
e2e_summary=""
APP_PID=""

log() { echo "$@" | tee -a "$LOG"; }
step() { log ""; log "===== $* ====="; }

cleanup() {
  if [ -n "$APP_PID" ] && kill -0 "$APP_PID" 2>/dev/null; then
    kill "$APP_PID" 2>/dev/null
    wait "$APP_PID" 2>/dev/null
  fi
}
trap cleanup EXIT

# 接口层测试中的 S3Mock 会占用 8080，先停掉可能残留的应用实例
OLD_EARLY=$(ps -eo pid,args | awk '/campus-marketplace-server-1\.0\.0\.jar/ && !/awk/ {print $1}')
if [ -n "$OLD_EARLY" ]; then
  echo "停止旧实例：$OLD_EARLY"
  kill $OLD_EARLY 2>/dev/null || true
  sleep 3
fi

step "1/6 数据库初始化 + 接口层测试（server/run_tests.sh）"
if bash server/run_tests.sh >> "$LOG" 2>&1; then
  status_api="通过"
  api_summary=$(grep -E "Tests run: [0-9]+, Failures" "$LOG" | tail -1)
else
  status_api="失败"
  api_summary=$(grep -E "Tests run: [0-9]+, Failures|ERROR" "$LOG" | tail -1)
fi
log "接口层：$status_api  $api_summary"

step "2/6 前端依赖与构建（web）"
if (cd web && npm install --no-audit --no-fund >> "../$LOG" 2>&1 && npm run build >> "../$LOG" 2>&1); then
  status_web="通过"
  rm -rf server/src/main/resources/static/*
  cp -r web/dist/* server/src/main/resources/static/
  log "前端构建产物已同步到 server/src/main/resources/static"
else
  status_web="失败"
fi
log "前端构建：$status_web"

step "3/6 后端打包（mvn package）"
if (cd server && mvn -q -B -DskipTests package >> "../$LOG" 2>&1); then
  status_build="通过"
else
  status_build="失败"
fi
log "后端打包：$status_build"

if [ "$status_build" != "通过" ] || [ "$status_api" != "通过" ]; then
  step "终止：前置步骤失败，跳过页面层测试"
else
  step "4/6 启动服务"
  # 先停掉可能残留的旧实例，避免端口被占用
  OLD=$(ps -eo pid,args | awk '/campus-marketplace-server-1\.0\.0\.jar/ && !/awk/ {print $1}')
  if [ -n "$OLD" ]; then
    echo "停止旧实例：$OLD" >> "$LOG"
    kill $OLD 2>/dev/null || true
    sleep 3
  fi
  (cd server && java -jar target/campus-marketplace-server-1.0.0.jar > "../$APP_OUT" 2>&1) &
  APP_PID=$!
  for i in $(seq 1 60); do
    code=$(curl -s -o /dev/null -w "%{http_code}" http://127.0.0.1:8080/ || true)
    [ "$code" = "200" ] && break
    sleep 1
  done
  log "服务启动完成（PID $APP_PID，HTTP $code）"

  if [ "${SKIP_E2E:-0}" = "1" ]; then
    status_e2e="已跳过（SKIP_E2E=1）"
  else
    step "5/6 页面层端到端（e2e/flow.mjs）"
    [ -d e2e/node_modules ] || (cd e2e && npm install --no-audit --no-fund >> "../$LOG" 2>&1)
    if (cd e2e && node flow.mjs >> "../$LOG" 2>&1); then
      status_e2e="通过"
      e2e_summary="共 $(grep -cE '^\[[0-9]+\]' "$LOG" || true) 步关键操作"
    else
      status_e2e="失败"
      e2e_summary=$(grep "!!! 失败" "$LOG" | tail -1)
    fi
    log "页面层：$status_e2e  $e2e_summary"

    # 清理前先停掉应用：应用连接池里可能残留未结束的事务，会阻塞 DELETE（实测 Lock wait timeout）
    for pid in $(ps -eo pid,args | awk '/campus-marketplace-server-1\.0\.0\.jar/ && !/awk/ {print $1}'); do
      kill "$pid" 2>/dev/null || true
    done
    for i in $(seq 1 20); do
      [ -z "$(ps -eo pid,args | awk '/campus-marketplace-server-1\.0\.0\.jar/ && !/awk/ {print $1}')" ] && break
      sleep 1
    done
    sleep 2

    # 清理 E2E 产生的测试账号与商品，保持演示数据干净
    if docker exec -i cm-mysql mysql --default-character-set=utf8mb4 -uroot -prootpwd < e2e/cleanup.sql >> "$LOG" 2>&1; then
      log "已清理端到端测试数据"
    else
      log "清理端到端测试数据失败（不影响结论）"
    fi
  fi
fi

step "6/6 生成汇总报告"
{
  echo "# CI 执行报告（$TS）"
  echo
  echo "| 阶段 | 结果 | 说明 |"
  echo "|---|---|---|"
  echo "| 接口层测试 | $status_api | ${api_summary:-—} |"
  echo "| 前端构建 | $status_web | Vite build → server static |"
  echo "| 后端打包 | $status_build | target/campus-marketplace-server-1.0.0.jar |"
  echo "| 页面层端到端 | $status_e2e | ${e2e_summary:-—} |"
  echo
  echo "## 日志与产物"
  echo
  echo "- 完整日志：\`$LOG\`"
  echo "- 应用日志：\`$APP_OUT\`"
  echo "- 端到端截图：\`docs/e2e/\`"
  echo
  echo "## 判定"
  echo
  if [ "$status_api" = "通过" ] && [ "$status_build" = "通过" ] && [ "$status_web" = "通过" ] && { [ "$status_e2e" = "通过" ] || [ "$status_e2e" = "已跳过（SKIP_E2E=1）" ]; }; then
    echo "**全部通过**"
  else
    echo "**存在失败项，见上表**"
  fi
} > "$REPORT"

log ""
log "汇总报告：$REPORT"
cat "$REPORT"

[ "$status_api" = "通过" ] && [ "$status_web" = "通过" ] && [ "$status_build" = "通过" ] || exit 1
