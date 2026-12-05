# vSaaS 界面重做 —— 设计规格

日期：2026-12-05
状态：已确认，进入实现

## 背景

`stitch_github_repository_link_guide.zip`（143K）包含 1 份设计系统文档和 27 个 Stitch 导出的静态 HTML 原型，覆盖租户控制台、运维台、移动端、官网四类界面。与当前仓库对比后发现三个问题：

1. **两个在用的 Web 工程无法构建。** `frontend-tenant/src/router/index.js` 引用的 7 个文件、`frontend-ops/src/router/index.js` 引用的 8 个文件在仓库里不存在（`git log --diff-filter=D` 无删除记录，说明是脚手架阶段只写了路由没写页面）。`layouts/` 目录整体缺失。旧的 `frontend/` 反而完整，但 README 已标注"历史单体，逐步废弃"。
2. **设计语言冲突。** 原型是 Apple HIG 亮色风格（`#F5F5F7` 底、`#005EC4` 系统蓝、16px 卡片圆角、Plus Jakarta Sans + Inter + JetBrains Mono），27 个原型全部只用 light token。现有 `frontend/src/styles/tokens.css` 是深色"控制室"风格（石墨 `#17222d` + 镜头青 `#0b7a84` + Instrument Sans），`frontend-ops/src/styles/ops.scss` 是深色 `#0b0f14`，`frontend-tenant/src/styles/tenant.scss` 是亮色蓝 `#2563eb`。
3. **设计资产无处安放。** `frontend/README.md` 提到的 `frontend/prototype/`（静态原型·视觉参考）在 HEAD 里不存在。

## 目标

先归档设计资产，再按新设计重做四端界面。四端拆成独立子项目，各自走「规格 → 计划 → 实现」，不一次性铺开。

## 已确认的决策

| 决策点 | 结论 |
|---|---|
| 合并深度 | 先归档，再按新设计重新开发 |
| 重做范围 | 四端全做：frontend-tenant、frontend-ops、uni-app、官网（新建工程） |
| Web 技术栈 | Tailwind + Element Plus 混合 |
| 归档位置 | `docs/design/` |
| 数据来源 | Mock 优先 + `VITE_USE_MOCK` 开关切真实 API，不做静默回退 |
| tenant 页面数 | 11 个（10 个原型 + 无原型的设备列表页） |
| tenant 侧栏 | 6 项，与原型一致；设备列表与单路预览作为「设备与监控」的子路由 |
| 远端联调 | 开发完成后由用户提供远端环境做整体功能测试 |

## 阶段划分

| 顺序 | 子项目 | 状态 |
|---|---|---|
| 1 | 归档设计资产到 `docs/design/` | 本轮 |
| 2 | frontend-tenant 重做 | 本轮 |
| 3 | frontend-ops 重做 | 后续轮次 |
| 4 | uni-app 换皮 | 后续轮次 |
| 5 | 官网新建工程 | 后续轮次 |

阶段 3–5 的待定问题见文末。

## 阶段 1：归档

```
docs/design/
├── README.md                    索引：设计系统摘要 + 27 个原型清单 + 预览方式 + 依赖与缺口说明
├── vsaas_design_system.md       原样归档
└── prototypes/
    ├── index.html               预览索引页（按端分组的卡片网格，无外部依赖）
    ├── tenant/   10 个
    ├── ops/      5 个
    ├── mobile/   8 个
    └── website/  4 个
```

- 原目录名 `_1`…`_21`、`ops_1`…`ops_5`、`vsaas` 无语义，按「端 + 序号 + 语义名」重命名，**文件内容一个字节不改**。
- 原型依赖 Tailwind CDN、Google Fonts、Material Symbols、googleusercontent 外链图片，离线环境打不开，README 中注明。
- 设计系统文档引用的 `components/badge.html` 等 5 个组件文件在压缩包中不存在，README 中注明；其职责由阶段 2 的 Vue 组件承担。
- 修正 `frontend/README.md` 中已失效的 `frontend/prototype/` 描述。

## 阶段 2：frontend-tenant 重做

### 基础层

| 层 | 做法 |
|---|---|
| tokens | `src/styles/tokens.css`，设计系统 colors(light) / typography / spacing / rounded / motion 全量落成 CSS 变量。dark token 只落变量不启用 |
| Tailwind | v3 + postcss + autoprefixer；`tailwind.config.js` 的 colors / fontFamily / fontSize / borderRadius / spacing / transition 全部引用 tokens 变量，不写死色值 |
| Element Plus | CSS 变量覆盖 `--el-color-primary`、`--el-border-radius-base`、`--el-font-family` 及表格/输入框/弹窗的边框与阴影。只保留重型组件（Table、DatePicker、Select、Pagination、Dialog） |
| 字体 | `@fontsource/plus-jakarta-sans`(600/700)、`@fontsource/inter`(400/500/600)、`@fontsource/jetbrains-mono`(500) 本地安装，不走外网 CDN |
| 图标 | Material Symbols Outlined 本地包；装不上则退回已依赖的 `@element-plus/icons-vue` |
| 布局 | `src/layouts/TenantLayout.vue`，224px 侧栏 + 12 列主工作区，窄屏侧栏收成抽屉 |

### 组件

设计系统定义的 5 个：`UiBadge`（badge-numeric / badge-dot）、`UiButton`（primary / icon / with-icon）、`UiCard`（elevated / action / interactive）、`UiSearchbar`（standard / with-suggestions）、`UiTypography`（display / body / label）。

业务组件：`StatCard`（KPI 指标卡）、`FilterChips`、`StatusPill`、`CameraTile`、`VideoPlayer`（单路预览 + 云台）、`TimelineBar`、`PageHeader`、`DataTable`（el-table 封装 + 空状态）。

### 页面与路由

| 侧栏 | 路由 | 文件 | 原型 |
|---|---|---|---|
| 设备与监控 | `/home` | `views/Home.vue` | `_1` |
| 设备与监控 | `/devices` | `views/Devices.vue` | 无，参照 `_9` 的筛选胶囊 + 状态行改写为桌面表格 |
| 设备与监控 | `/live/:channelId` | `views/Live.vue` | `_21` |
| 录像回放 | `/playback` | `views/Playback.vue` | `_7` |
| 异常告警 | `/alarms` | `views/Alarms.vue` | `_2` |
| 云存与配额 | `/billing` | `views/Billing.vue` | `_3` |
| 门店管理 | `/stores` | `views/Stores.vue` | `_8`（新增路由） |
| 系统设置 | `/settings` | `views/Settings.vue` | `_14`（由 `Account.vue` 改版，`/account` 加 redirect） |
| — | `/login` | `views/Login.vue` | `_6` |
| — | `/register` | `views/Register.vue` | `_15`（新增，public） |
| — | `/forgot-password` | `views/ForgotPassword.vue` | `_20`（新增，public） |

路由守卫保留现有 token 逻辑。

### 数据层

- `src/api/real.js`：现有 `api/index.js` 内容原样搬入，接口路径与 `utils/request.js` 的鉴权头（`Authorization` / `X-Tenant-Id` / `X-User-Id`）不改。
- `src/api/mock.js`：同名函数，返回 `{ code: 200, data: … }` 结构，带 200–400ms 延迟以便观察 loading 态。
- `src/api/index.js`：按 `import.meta.env.VITE_USE_MOCK` 选择 re-export，页面只 import 这一层。
- `src/mock/*.js`：fixtures 取自原型示例数据（西湖旗舰店、`CAM-HZ01-01`、46/48、1.42 TB、41ms、2 条告警等）。
- `.env.development`（`VITE_USE_MOCK=true`）、`.env.production`（`false`）、`.env.example` 入库。
- 新增页面所需接口（`register` / `password` / `invite` / `package/list` / `usage/summary` / `plan/list` 等）按后端实际映射补进 `real.js`。
- **不做静默回退**：mock 关闭后请求失败即报错，避免远端联调时 mock 掩盖真实问题。

### 验证

- `npm run build` 通过（当前必然失败，这是修复的判据）。
- `npm run dev` 起 3100，用 Playwright 逐页截图与原型对比。
- 远端环境就绪后切 `VITE_USE_MOCK=false`，逐页核对真实接口。

## 本轮不做

- 不动 `frontend/`（旧单体）、`frontend-ops`、`uni-app`、官网。
- 不引入 TypeScript，不加前端单测框架。
- 不改 CI（目前只 build `frontend/`；是否为 tenant/ops 增加 build job 待定）。

## 后续轮次的待定问题

- **frontend-ops**：`ops.scss` 是深色而 ops 原型是亮色，是否统一改亮色；`Devices.vue`（设备巡检）与 `Alarms.vue`（告警总览）没有对应原型；`ops_3` 审计日志在现有路由里没有对应项。
- **uni-app**：8 个原型与现有 7 个页面一一对应（外加新增的企业注册），换皮方式与样式方案待定。
- **官网**：4 个原型无对应工程，工程形态（直接用静态 HTML 或新建 Vite 工程）待定。
