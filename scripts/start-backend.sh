#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
CORE_DIR="${ROOT_DIR}/core"
SDK_API_DIR="${ROOT_DIR}/sdk/api/api-permissions"

if [ ! -d "${CORE_DIR}" ]; then
  echo "后端目录不存在: ${CORE_DIR}"
  exit 1
fi

if [ ! -d "${SDK_API_DIR}" ]; then
  echo "SDK API 目录不存在: ${SDK_API_DIR}"
  exit 1
fi

echo "构建 SDK API 模块..."
cd "${ROOT_DIR}"
mvn -pl sdk/api/api-permissions -am -DskipTests install

cd "${CORE_DIR}"
cd core-backend
echo "启动后端开发服务..."
mvn -Pstandalone -DskipTests spring-boot:run
