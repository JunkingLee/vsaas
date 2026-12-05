# VSaaS 客户端（租户操作台）

面向**客户/租户业务用户**：看监控、回放、告警、本租户账单。

- 端口：`3100`
- 设计系统与原型：[../docs/design/](../docs/design/)（Apple HIG 极简亮色）
- 与 `frontend-ops`（平台运维台）分离

```bash
cd frontend-tenant
npm install
npm run dev
```

## 技术栈

Vue 3 + Vite 5 + Tailwind CSS 3 + Element Plus（仅重型组件：Table / DatePicker / Select / Pagination / Dialog）。

设计系统的 colors / typography / spacing / rounded / motion 落在 `src/styles/tokens.css`，
`tailwind.config.js` 全部引用这些变量，因此原型 HTML 的 class（如 `bg-light-primary`、
`text-title-lg`、`p-gutter-lg`）可以原样复用。

## 数据层开关

| 环境 | 文件 | `VITE_USE_MOCK` | 行为 |
|---|---|---|---|
| 开发 | `.env.development` | `true` | 读 `src/mock/`，不请求后端 |
| 生产 | `.env.production` | `false` | 走 `src/api/real.js` 请求真实后端 |

页面只从 `src/api/index.js` import。不做静默回退：real 模式下请求失败即抛错，
避免联调时 mock 掩盖真实问题。

## 后端接口缺口

以下能力后端当前没有接口，`real.js` 中不提供对应函数，页面会明确提示「后端接口未提供」，
不会假装成功：

- 租户自助注册、短信验证码、找回密码
- 云台 PTZ 控制
- NVR 网关健康度、云存用量、平均推流延迟
- 门店关联通道数、成员最近登录时间
- GB28181 接入密钥查看/重置、告警推送渠道、录像存储策略
- 邀请团队成员

补齐后端后在 `src/api/real.js` 中添加同名函数即可，`api/index.js` 的 `mockOnly()`
会自动改用真实实现，页面代码无需改动。

## 页面与原型对照

| 路由 | 原型 |
|---|---|
| `/login` | `docs/design/prototypes/tenant/01-login.html` |
| `/register` | `docs/design/prototypes/tenant/02-register-subscribe.html` |
| `/forgot-password` | `docs/design/prototypes/tenant/03-forgot-password.html` |
| `/home` | `docs/design/prototypes/tenant/04-device-overview.html` |
| `/live/:channelId` | `docs/design/prototypes/tenant/05-live-ptz.html` |
| `/playback` | `docs/design/prototypes/tenant/06-playback.html` |
| `/alarms` | `docs/design/prototypes/tenant/07-alarms.html` |
| `/billing` | `docs/design/prototypes/tenant/08-billing-quota.html` |
| `/stores` | `docs/design/prototypes/tenant/09-stores-team.html` |
| `/settings` | `docs/design/prototypes/tenant/10-settings-security.html` |
| `/devices` | 无桌面原型，参照 `docs/design/prototypes/mobile/02-device-list.html` |

> ⚠️ **本目录未纳入 CI。** 上线前必须逐接口联调，并为 tenant/ops 补齐构建流水线。
