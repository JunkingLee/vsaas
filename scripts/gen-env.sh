#!/usr/bin/env bash
# 生成生产 .env（所有密钥随机生成）。用法: ./scripts/gen-env.sh > docker/prod/.env
set -euo pipefail
r() { openssl rand -base64 48 | tr -d '/+=\n' | cut -c1-"${1:-48}"; }
cat <<ENV
# 由 scripts/gen-env.sh 生成于 $(date -u +%FT%TZ)，请妥善保管，切勿提交到 Git
VSAAS_ENV=prod
DB_NAME=vsaas
DB_USER=vsaas
DB_PASSWORD=$(r 32)
VSAAS_JWT_SECRET=$(r 64)
VSAAS_TOKEN_SECRET=$(r 64)
VSAAS_INTERNAL_SECRET=$(r 48)
VSAAS_HOOK_SECRET=$(r 32)
MINIO_ACCESS_KEY=$(r 20)
MINIO_SECRET_KEY=$(r 40)
MINIO_BUCKET=vsaas-record
# 首次启动用于创建平台管理员；登录并修改密码后请删除这两行
VSAAS_BOOTSTRAP_ADMIN_USERNAME=admin
VSAAS_BOOTSTRAP_ADMIN_PASSWORD=$(r 16)Aa1
# 你的对外域名（用于 CORS / WebSocket 来源校验），同域部署可留空
VSAAS_CORS_ORIGINS=
PUBLIC_HOST=console.example.com
# 在线支付：alipay | wechat（留空则不开通），参数见 docker/prod/README-PROD.md
VSAAS_PAY_PROVIDER=
ENV
