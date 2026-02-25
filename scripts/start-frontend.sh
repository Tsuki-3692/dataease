#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
FRONTEND_DIR="${ROOT_DIR}/core/core-frontend"
BACKEND_URL="${BACKEND_URL:-http://localhost:8100/de2api}"

if [ ! -d "${FRONTEND_DIR}" ]; then
  echo "前端目录不存在: ${FRONTEND_DIR}"
  exit 1
fi

cd "${FRONTEND_DIR}"
echo "后端地址: ${BACKEND_URL}"
NODE_BIN="$(command -v node || true)"
if [ -z "${NODE_BIN}" ]; then
  echo "未找到 node，可先安装 Node.js / npm。"
  exit 1
fi
NPM_BIN="$(command -v npm || true)"
NPM_CLI=""
if [ -n "${NPM_BIN}" ] && [ -x "${NPM_BIN}" ]; then
  run_npm() {
    "${NPM_BIN}" "$@"
  }
else
  NPM_CLI="$("${NODE_BIN}" -e "try{console.log(require.resolve('npm/bin/npm-cli.js'))}catch(e){}")"
  if [ -n "${NPM_CLI}" ]; then
    run_npm() {
      "${NODE_BIN}" "${NPM_CLI}" "$@"
    }
  else
    echo "npm 不可执行，且未找到 npm-cli.js，请检查 npm 安装。"
    exit 1
  fi
fi
echo "构建前端..."
VITE_API_BASEPATH="${BACKEND_URL}" run_npm run build:distributed
echo "启动前端预览服务..."
run_npm run preview
