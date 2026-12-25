# APISIX 与鉴权服务交互配置指南

## 1. 职责划分

| 组件 | 职责 |
|------|------|
| **vsaas-auth :8001** | 登录/注册/刷新，**签发** JWT（HS256） |
| **APISIX** | 路由、限流；可选 **jwt-auth** 作第一道校验 |
| **各业务服务** | `AuthFilter` **再次校验** JWT，不信任伪造的 `X-Tenant-Id` |

原则：**网关可验签，业务必须验签。** 密钥必须一致：`VSAAS_JWT_SECRET` = `vsaas.jwt.secret` = APISIX jwt-auth secret。

## 2. Token 约定

- 请求头：`Authorization: Bearer <accessToken>`
- 算法：HS256
- Claims：`user_id`、`tenant_id`、`username`、`roles`、`platform`、`typ=access`
- 登录/刷新/注册/短信/OAuth 等公开路径 **不要** 挂 jwt-auth

## 3. 公开路径（免 JWT）

- `POST /api/auth/login`
- `POST /api/auth/login/sms`
- `POST /api/auth/refresh`
- `POST /api/auth/register`
- `POST /api/auth/sms/send`
- `POST /api/auth/password/reset`
- `/api/auth/oauth/**`

## 4. 配置示例

详见仓库 `docker/apisix/routes-example.yaml`。

登录路由不校验 JWT，回源 `vsaas-auth:8001`。业务路由可挂 jwt-auth（HS256，secret 与 `VSAAS_JWT_SECRET` 一致），`proxy-rewrite` 注入的租户头仅作辅助。

### 上游端口

| 前缀 | 上游 |
|------|------|
| /api/auth | auth:8001 |
| /api/device | device:8002 |
| /api/media | media:8003 |
| /api/tenant | tenant:8004 |
| /api/record | record:8005 |
| /api/alarm | alarm:8006 |
| /api/billing | billing:8007 |
| /api/user | user:8008 |
| /api/notify | notify:8009 |

## 5. 联调

1. 设置随机 `VSAAS_JWT_SECRET`（≥32 字节）
2. 登录取 accessToken
3. Bearer 调业务接口；直连后端时 AuthFilter 仍校验

## 6. 相关文件

- `docker/apisix/config.yaml`
- `docker/apisix/routes-example.yaml`
- `vsaas-common/.../JwtUtils.java`
- `vsaas-common/.../AuthFilter.java`
- `docs/06-安全设计.md`
