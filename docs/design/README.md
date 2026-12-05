# vSaaS 设计资产

Apple Human Interface Guidelines 风格的极简亮色设计系统，以及 27 个 Stitch 导出的静态原型。

来源：`stitch_github_repository_link_guide.zip`（2026-12-05 归档）。原型文件内容未做任何修改，仅按「端 + 序号 + 语义名」重命名，以便追溯和引用。

## 目录

```
docs/design/
├── README.md                 本文件
├── vsaas_design_system.md    设计系统：色彩、字体、间距、层级、圆角、动效、文案策略
└── prototypes/
    ├── index.html            预览索引页（无外部依赖，可离线打开）
    ├── tenant/               租户控制台 10 个
    ├── ops/                  运维台 5 个
    ├── mobile/               移动端 8 个
    └── website/              官网 4 个
```

## 设计系统摘要

| 维度 | 取值 |
|---|---|
| 风格 | Apple HIG 极简亮色；浅灰分组底色 + 纯白卡片 + 细分割线 |
| 主色 | `#005EC4`（Apple 系统蓝），唯一主交互与导航激活色 |
| 底色 / 卡片 | `#F5F5F7` / `#FFFFFF` |
| 状态色 | 绿 `#1E7E34` 在线、橙 `#9F4800` 高延迟、红 `#C41222` 离线与严重告警 |
| 字体 | Plus Jakarta Sans（标题）、Inter（正文与控件）、JetBrains Mono（设备编号、IP、延迟、容量） |
| 圆角 | 卡片 16px、按钮与输入框 10px、视频预览框 6px、徽章与胶囊 9999px |
| 间距 | 4px 基准步长；卡片间距 12–16px；页面边距 20px |
| 布局 | Compact NOC：224px 固定侧栏 + 12 列流式主工作区 |
| 动效 | 状态切换 100ms；抽屉/模态进入 220ms、退出 150ms；遵循 `prefers-reduced-motion` |

完整定义见 [vsaas_design_system.md](vsaas_design_system.md)。

## 原型清单

### 租户控制台 `prototypes/tenant/`

| 文件 | 压缩包原目录 | 页面 |
|---|---|---|
| `01-login.html` | `_6` | 登录与工作区入口 |
| `02-register-subscribe.html` | `_15` | 企业自助注册与订阅开通 |
| `03-forgot-password.html` | `_20` | 找回与重置密码 |
| `04-device-overview.html` | `_1` | 设备与监控总览 |
| `05-live-ptz.html` | `_21` | 单路高清预览与云台控制 |
| `06-playback.html` | `_7` | 录像回放中心 |
| `07-alarms.html` | `_2` | 异常告警中心 |
| `08-billing-quota.html` | `_3` | 计费与套餐配额 |
| `09-stores-team.html` | `_8` | 门店与团队权限 |
| `10-settings-security.html` | `_14` | 系统设置与安全 |

### 运维台 `prototypes/ops/`

| 文件 | 压缩包原目录 | 页面 |
|---|---|---|
| `01-login.html` | `ops_5` | 平台运维安全登录 |
| `02-dashboard.html` | `ops_1` | 平台总览与集群监控 |
| `03-tenants-quota.html` | `ops_2` | 全局租户与配额管理 |
| `04-audit-security.html` | `ops_3` | 平台审计与安全日志 |
| `05-packages-billing.html` | `ops_4` | 套餐与计费策略 |

### 移动端 `prototypes/mobile/`

| 文件 | 压缩包原目录 | 页面 |
|---|---|---|
| `01-workbench.html` | `_4` | 工作台 |
| `02-device-list.html` | `_9` | 设备列表 |
| `03-live.html` | `_5` | 实时预览 |
| `04-playback.html` | `_13` | 录像回放 |
| `05-alarms.html` | `_10` | 告警列表 |
| `06-mine.html` | `_11` | 我的 |
| `07-login.html` | `_12` | 登录 |
| `08-register-subscribe.html` | `_16` | 企业注册与开通 |

### 官网 `prototypes/website/`

| 文件 | 压缩包原目录 | 页面 |
|---|---|---|
| `01-home.html` | `vsaas` | 首页 |
| `02-solutions.html` | `_17` | 行业解决方案 |
| `03-pricing.html` | `_18` | 价格与功能对比 |
| `04-architecture-security.html` | `_19` | 技术架构与安全 |

## 预览方式

打开 [prototypes/index.html](prototypes/index.html) 可看到按端分组的索引页，点击进入任意原型。

也可以直接用浏览器打开单个 HTML 文件。

## 已知限制

- **需要外网。** 每个原型都依赖 `cdn.tailwindcss.com`、Google Fonts（Plus Jakarta Sans / Inter / JetBrains Mono）、Material Symbols Outlined，以及 `lh3.googleusercontent.com` 上的示例图片。离线或内网环境下样式会丢失、图片会空白。索引页本身不依赖外网。
- **组件文件缺失。** `vsaas_design_system.md` 的 Components 一节引用了 `components/badge.html`、`button.html`、`card.html`、`searchbar.html`、`typography.html`，这 5 个文件在压缩包中不存在。实现时由前端组件库承担对应职责。
- **只有亮色。** 27 个原型全部使用 light token；设计系统里定义的 dark token 未在任何原型中使用。

## 与代码的关系

原型是视觉参考，不是可直接上线的代码。实现进度与对应关系见 [superpowers/specs/2026-12-05-tenant-redesign-design.md](../superpowers/specs/2026-12-05-tenant-redesign-design.md)。

| 端 | 工程 | 状态 |
|---|---|---|
| 租户控制台 | `frontend-tenant/` | 重做中 |
| 运维台 | `frontend-ops/` | 待排期 |
| 移动端 | `uni-app/` | 待排期 |
| 官网 | 无 | 待排期，需新建工程 |
