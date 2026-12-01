# 生产部署指南

> 对外商用只使用 `docker/docker-compose.prod.yml`。`docker-compose.full.yml` / `release.yml` 带有开发占位密钥，仅限本地与内网评估。

## 1. 部署前准备

| 项目 | 要求 |
|---|---|
| 服务器 | 4C8G 起；SRS 转发带宽按「路数 × 码率」估算 |
| 域名与证书 | 把 `fullchain.pem`、`privkey.pem` 放到 `docker/prod/certs/` |
| 防火墙 | 只开放 80、443、1935（RTMP 推流）。**5432、9000、1985、各服务端口一律不对外** |

## 2. 启动

```bash
./scripts/gen-env.sh > docker/prod/.env      # 随机生成全部密钥
vi docker/prod/.env                           # 设置 PUBLIC_HOST（你的域名）
docker compose -f docker/docker-compose.prod.yml --env-file docker/prod/.env up -d --build
```

首次启动时 auth 服务会按 `VSAAS_BOOTSTRAP_ADMIN_PASSWORD` 创建平台管理员（租户编码 `platform`）。
**登录后立即修改密码，并从 `.env` 删除该变量。** 库中已有用户时该变量不起作用。

## 3. 安全模型（务必了解）

- **每个微服务自己校验 JWT**，请求头 `X-Tenant-Id` / `X-User-Id` 一律忽略。网关只是第一道防线。
- 服务间调用使用 `X-Internal-Secret`，网关（`nginx/prod.conf`）会剥离该请求头，服务端口不对外。
- 以下密钥缺失、过短或为已公开的示例值时，**服务拒绝启动**：`VSAAS_JWT_SECRET`、`VSAAS_TOKEN_SECRET`、`VSAAS_INTERNAL_SECRET`、`VSAAS_HOOK_SECRET`。
- access token 30 分钟，refresh token 7 天；登出/改密/重置密码会使 refresh token 立即失效。
- 角色：`PLATFORM_ADMIN`（仅平台租户内有效）、`TENANT_ADMIN`、`OPERATOR`、`VIEWER`。
- 播放令牌绑定 streamKey；推流需要平台签发的令牌；录像对象键必须在本租户前缀下。
- 告警 WebSocket 使用 60 秒一次性票据，不再信任 URL 里的 tenantId。

## 4. 在线支付

`VSAAS_PAY_PROVIDER` 留空表示不开通在线支付（账单只能线下处理）。生产只能选 `alipay` 或 `wechat`；`mock` 在 `VSAAS_ENV=prod` 时会拒绝启动。

**支付宝**：`ALIPAY_APP_ID`、`ALIPAY_PRIVATE_KEY`（应用私钥 PKCS8，Base64）、`ALIPAY_PUBLIC_KEY`（支付宝公钥）、`ALIPAY_NOTIFY_URL`（必须是公网 https，形如 `https://你的域名/api/billing/pay/notify/alipay`）。
**微信支付 v3（公钥模式）**：`WECHAT_APP_ID`、`WECHAT_MCH_ID`、`WECHAT_SERIAL_NO`、`WECHAT_PRIVATE_KEY`、`WECHAT_PUBLIC_KEY`、`WECHAT_API_V3_KEY`（32 字节）、`WECHAT_NOTIFY_URL`（`https://你的域名/api/billing/pay/notify/wechat`）。

> ⚠ 渠道代码的验签、解密已有单元测试，但**下单与回调必须先用渠道沙箱/小额真实支付联调后再开放给客户**。

## 5. 上线检查清单

- [ ] `.env` 不在 Git 中，且已备份到密码管理器
- [ ] 平台管理员已改密，`VSAAS_BOOTSTRAP_ADMIN_PASSWORD` 已删除
- [ ] 公网只能访问 80/443/1935（用外部机器 `nmap` 验证）
- [ ] `https://域名/api/srs/on_publish` 返回 404（回调不对外）
- [ ] 无令牌 `rtmp` 推流被拒绝；无令牌拉 `/live/*.flv` 被拒绝
- [ ] 用租户 A 的账号请求租户 B 的资源返回 404/403
- [ ] PostgreSQL 每日备份并演练过恢复；MinIO 桶做了版本或异地备份
- [ ] 支付沙箱联调通过，重复回调不会重复入账
- [ ] 已配置监控告警（`/actuator/health`、磁盘、数据库连接数、SRS 带宽）
- [ ] 隐私政策与用户协议已上线（采集视频涉及个人信息，请咨询法务）

## 6. 已知限制

- 登录限流为单实例内存实现；多实例部署请在网关层同时限流。
- GB28181 注册表为进程内内存，重启丢失、不支持多实例。大规模国标接入请使用 WVP-pro 并走 `vsaas.wvp`。
- HLS 的 `.ts` 分片请求不经过 `on_play`；需要严格鉴权的场景请使用 HTTP-FLV。
- 设备心跳接口目前需要租户 JWT 或内部密钥；独立的设备凭据体系尚未实现。
