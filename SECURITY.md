# 安全策略

## 支持范围

当前仅维护 `main` 分支。生产部署请固定到具体提交或镜像 tag，不要直接跟随 `main`。

## 报告漏洞

请**不要**在公开 Issue 中提交安全漏洞。通过仓库的 Security → Report a vulnerability
（GitHub 私有安全公告）提交，并尽量附带：受影响版本/提交、复现步骤、影响面。

我们会在 3 个工作日内确认收到，并在修复发布前同步进展。

## 部署前必须完成

1. 用 `./scripts/gen-env.sh` 生成全部密钥。应用启动时会校验强度，
   仓库中出现过的占位值（`dev-*`、`change-me*`、APISIX 默认管理密钥等）一律拒绝启动。
2. 反向代理不得把 `/actuator/**` 转发到公网。`/actuator/prometheus` 会暴露业务指标，
   只允许内网抓取。
3. SRS 的 HLS 分片（`.ts`）没有鉴权，生产默认关闭（`SRS_HLS_ENABLED=off`）。
   确需开启时必须把 `/live/` 限制在内网，或改用带令牌的 HTTP-FLV。
4. 网关必须剥离 `X-Internal-Secret` / `X-Tenant-Id` / `X-User-Id` 请求头，
   业务服务只信任自身校验通过的 JWT。
5. 首次登录后立即修改平台管理员密码，并删除 `VSAAS_BOOTSTRAP_ADMIN_PASSWORD`。

## 密钥轮换

- `VSAAS_JWT_SECRET` / `VSAAS_TOKEN_SECRET` / `VSAAS_INTERNAL_SECRET` / `VSAAS_HOOK_SECRET`：
  轮换会使现有登录态与已签发的播放/推流令牌失效，需要重新登录。
- 支付渠道密钥按渠道后台流程轮换。
- 轮换后请用 `gitleaks detect --log-opts=--all` 确认新值未进入仓库。

## 依赖与扫描

- Dependabot 每周检查 Maven / npm / Docker / GitHub Actions 依赖。
- CI 的 `secrets-scan` 扫描**全部 Git 历史**，仓库根目录 `.gitleaks.toml` 只豁免
  两类公开占位值与单元测试夹具。真实凭据一律不得提交，也不得放进测试目录。
