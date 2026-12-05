# frontend-tenant 界面重做 实现计划（B1）

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 把 `frontend-tenant` 从无法构建的空壳，重做成按 `docs/design/` 新设计系统实现的 11 个页面，mock 数据优先、可一键切真实 API。

**Architecture:** Vue 3 + Vite 5 + Tailwind CSS 3 + Element Plus（仅重型组件）。设计系统的 colors/typography/spacing/rounded/motion 落成 CSS 变量，`tailwind.config.js` 全部引用这些变量，使原型 HTML 的 class 可原样复用。数据层 `api/index.js` 按 `VITE_USE_MOCK` 在 `real.js` 与 `mock.js` 之间二选一，页面只 import `api/index.js`。

**Tech Stack:** Vue 3.4、Vue Router 4、Pinia 2、Element Plus 2.6、Axios 1.6、Tailwind CSS 3.4、PostCSS 8、Autoprefixer 10、`@fontsource/plus-jakarta-sans`、`@fontsource/inter`、`@fontsource/jetbrains-mono`、`material-symbols`、Vite 5.1。

**参考：** 设计规格 `docs/superpowers/specs/2026-12-05-tenant-redesign-design.md`；原型 `docs/design/prototypes/tenant/*.html`；设计系统 `docs/design/vsaas_design_system.md`。

---

## 背景：当前状态

`frontend-tenant` 存在但无法构建：

- `src/router/index.js` 引用 7 个不存在的文件：`layouts/TenantLayout.vue`、`views/` 下的 `Home` `Devices` `Live` `Playback` `Alarms` `Login`
- `src/layouts/` 目录不存在
- 仅有的 `views/Account.vue`（19 行）、`views/Billing.vue`（32 行）是占位实现
- 无 `package-lock.json`，依赖无法复现安装
- `src/styles/tenant.scss` 是 `#2563eb` / `#f4f6fb` 风格，与新设计系统不一致

`git log --diff-filter=D` 无删除记录，说明这些文件从未存在过。

## 原型类名可复用性

`docs/design/prototypes/tenant/*.html` 的 class 全部形如 `bg-light-primary`、`text-title-lg`、`p-gutter-lg`、`rounded-md`、`duration-state-change`。这些类名由原型内嵌的 `tailwind.config` 定义。只要本工程的 `tailwind.config.js` 采用相同的 key，原型 HTML 的 class 即可原样复制到 Vue 模板中，无需重新命名。

## 文件结构

```
frontend-tenant/
├── index.html                       改：标题、meta
├── package.json                     改：新增 Tailwind/PostCSS/字体/图标依赖
├── package-lock.json                新：npm install 生成
├── postcss.config.js                新
├── tailwind.config.js               新
├── .env.development                 新：VITE_USE_MOCK=true
├── .env.production                  新：VITE_USE_MOCK=false
├── .env.example                     新
├── README.md                        改
└── src/
    ├── main.js                      改：引入 tailwind.css、tokens.css、element.css
    ├── App.vue                      不变
    ├── styles/
    │   ├── tokens.css               新：设计系统 CSS 变量
    │   ├── tailwind.css             新：@tailwind 指令
    │   └── element.css              新：Element Plus 主题覆盖
    ├── api/
    │   ├── real.js                  新：真实接口（由现 api/index.js 搬入并扩充）
    │   ├── mock.js                  新：同名 mock 实现
    │   └── index.js                 改：按 VITE_USE_MOCK 选择导出
    ├── mock/
    │   ├── helper.js                新：delay / ok 包装
    │   ├── auth.js                  新
    │   ├── devices.js               新
    │   ├── channels.js              新
    │   ├── alarms.js                新
    │   ├── records.js               新
    │   ├── billing.js               新
    │   ├── org.js                   新
    │   └── settings.js              新
    ├── components/
    │   ├── ui/
    │   │   ├── UiBadge.vue          新
    │   │   ├── UiButton.vue         新
    │   │   ├── UiCard.vue           新
    │   │   ├── UiSearchbar.vue      新
    │   │   └── UiTypography.vue     新
    │   ├── PageHeader.vue           新
    │   ├── StatCard.vue             新
    │   ├── FilterChips.vue          新
    │   ├── StatusPill.vue           新
    │   ├── CameraTile.vue           新
    │   ├── VideoPlayer.vue          新
    │   ├── TimelineBar.vue          新
    │   └── DataTable.vue            新
    ├── layouts/
    │   ├── TenantLayout.vue         新：侧栏 + 主工作区
    │   └── AuthLayout.vue           新：登录/注册/找回密码的左品牌右表单布局
    ├── router/index.js              改：11 个路由 + redirect
    └── views/
        ├── Login.vue                新（原型 01）
        ├── Register.vue             新（原型 02）
        ├── ForgotPassword.vue       新（原型 03）
        ├── Home.vue                 新（原型 04）
        ├── Devices.vue              新（参照 mobile/02 改写为桌面表格）
        ├── Live.vue                 新（原型 05）
        ├── Playback.vue             新（原型 06）
        ├── Alarms.vue               新（原型 07）
        ├── Billing.vue              改（原型 08）
        ├── Stores.vue               新（原型 09）
        ├── Settings.vue             新（原型 10）
        └── Account.vue              删（由 Settings 取代，路由 /account redirect）
```

## 数据契约

后端真实返回结构（已核对 `vsaas-*/src/main/java` 下的 Controller 与 entity）：

| 接口 | 返回 |
|---|---|
| `GET /api/device/online-stats` | `{ total, online, offline }` |
| `GET /api/device/list?page&size` | `Page<DeviceInfo>`：`{ records, total, size, current }`；`DeviceInfo` = `id, tenantId, deviceCode, deviceName, protocol, ip, port, username, status, lastOnlineAt, createdAt, updatedAt`（`password` 为 `WRITE_ONLY`，不回显） |
| `GET /api/channel/list?page&size&deviceId` | `Page<DeviceChannel>`；`DeviceChannel` = `id, tenantId, deviceId, channelCode, channelName, streamUrl, status, createdAt, updatedAt` |
| `GET /api/channel/by-device/{deviceId}` | `List<DeviceChannel>` |
| `GET /api/media/play/channel/{channelId}` | `Map<String,String>` 播放地址 |
| `GET /api/alarm/list?page&size&channelId` | `Page<AlarmRecord>`；`AlarmRecord` = `id, tenantId, channelId, alarmType, alarmContent, alarmTime, status, createdAt` |
| `PUT /api/alarm/{id}/handle` | `Void` |
| `GET /api/alarm/ws-ticket` | `Map<String,Object>` |
| `GET /api/record/file/list?page&size&channelId&startTime&endTime` | `Page<RecordFile>` = `id, tenantId, channelId, startTime, endTime, filePath, fileSize, createdAt` |
| `GET /api/record/file/{id}/play` | `Map<String,Object>` |
| `GET /api/record/plan/list?channelId` | `List<RecordPlan>` |
| `GET /api/billing/bill/list?page&size` | `Page<BillingBill>` = `id, tenantId, billNo, billMonth, totalAmount, paidAmount, status, startTime, endTime, createdAt` |
| `GET /api/billing/bill/{id}` | `BillingBill` |
| `GET /api/billing/package/list` | `List<BillingPackage>` = `id, packageCode, packageName, price, billingType, maxChannels, maxStorageGb, retainDays, status` |
| `GET /api/billing/usage/summary?startTime&endTime` | `{ summary: { usageType: value }, detailCount }` |
| `GET /api/billing/arrears/status` | `Map<String,Object>` |
| `GET /api/tenant/current` | `SysTenant` = `id, tenantCode, tenantName, status, packageId, expireTime` |
| `GET /api/org/list` | `List<SysOrg>` = `id, tenantId, parentId, orgName, orgCode, sort, status` |
| `GET /api/user/list?page&size` | `Page<SysUser>` = `id, tenantId, username, realName, phone, email, status`（`password` 不回显） |
| `GET /api/role/list?page&size` | `Page<SysRole>` = `id, tenantId, roleCode, roleName, remark, status` |
| `POST /api/auth/login` | `{ accessToken, token, refreshToken, expiresIn, userId, tenantId, username, realName, roles, platformAdmin }` |
| `GET /api/auth/me` | `{ userId, tenantId, username, realName, roles, platformAdmin }` |
| `POST /api/auth/refresh` | 同 login |
| `POST /api/auth/logout` | `Void` |
| `POST /api/auth/password` | `Void`，body `{ oldPassword, newPassword }` |

统一响应包装为 `Result<T>` = `{ code, msg, data }`，`code !== 200` 时 `request.js` 的响应拦截器已 `reject`。

## 后端缺口（B1 不实现，页面需如实呈现）

以下功能后端当前**没有**接口。`real.js` 中**不写**对应函数，页面在 `VITE_USE_MOCK=false` 时必须明确提示"后端接口未提供"，不得假装成功：

| 页面 | 缺口 | B1 处理 |
|---|---|---|
| Register | 租户自助注册 | mock 可走通；real 模式下提示未提供 |
| ForgotPassword | 找回密码、短信验证码 | mock 可走通；real 模式下提示未提供 |
| Home | NVR 网关健康度、云存用量、平均推流延迟 | 仅 online-stats 有数据；其余 3 张 StatCard 在 real 模式下显示"暂无数据" |
| Live | 云台 PTZ | 方向键点击提示未提供 |
| Stores | 门店关联的通道数、成员最近登录时间 | 用 `/api/org/list` + `/api/user/list` 拼装，缺的字段显示"—" |
| Settings | GB28181 密钥查看/重置、推送渠道、录像策略 | 仅改密码可用（`POST /api/auth/password`）；其余提示未提供 |

这些缺口在 B4/B5 批次补齐后，`real.js` 补上对应函数即可，页面代码无需改动。

---

## Task 1: 依赖与构建配置

**Files:**
- Modify: `frontend-tenant/package.json`
- Create: `frontend-tenant/postcss.config.js`
- Create: `frontend-tenant/tailwind.config.js`
- Create: `frontend-tenant/.env.development`
- Create: `frontend-tenant/.env.production`
- Create: `frontend-tenant/.env.example`
- Create: `frontend-tenant/package-lock.json`（由 `npm install` 生成）

- [ ] **Step 1: 改 package.json，新增依赖**

把 `dependencies` 与 `devDependencies` 改为：

```json
{
  "name": "vsaas-tenant-web",
  "version": "1.0.0",
  "private": true,
  "type": "module",
  "scripts": {
    "dev": "vite --port 3100",
    "build": "vite build",
    "preview": "vite preview --port 3100"
  },
  "dependencies": {
    "vue": "^3.4.21",
    "vue-router": "^4.3.0",
    "element-plus": "^2.6.1",
    "@element-plus/icons-vue": "^2.3.1",
    "axios": "^1.6.7",
    "pinia": "^2.1.7",
    "@fontsource/plus-jakarta-sans": "^5.3.0",
    "@fontsource/inter": "^5.3.0",
    "@fontsource/jetbrains-mono": "^5.3.0",
    "material-symbols": "^0.50.0"
  },
  "devDependencies": {
    "@vitejs/plugin-vue": "^5.0.4",
    "vite": "^5.1.6",
    "sass": "^1.72.0",
    "tailwindcss": "^3.4.19",
    "postcss": "^8.5.34",
    "autoprefixer": "^10.7.1"
  }
}
```

- [ ] **Step 2: 创建 postcss.config.js**

```js
export default {
  plugins: {
    tailwindcss: {},
    autoprefixer: {}
  }
}
```

- [ ] **Step 3: 创建 tailwind.config.js**

key 与原型内嵌 config 完全一致，值改为 `var(--...)` 引用 `tokens.css`：

```js
/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{vue,js}'],
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        success: 'var(--success)',
        'on-success': 'var(--on-success)',
        'success-container': 'var(--success-container)',
        'on-success-container': 'var(--on-success-container)',
        warning: 'var(--warning)',
        'on-warning': 'var(--on-warning)',
        'warning-container': 'var(--warning-container)',
        'on-warning-container': 'var(--on-warning-container)',
        'light-primary': 'var(--light-primary)',
        'light-on-primary': 'var(--light-on-primary)',
        'light-primary-container': 'var(--light-primary-container)',
        'light-on-primary-container': 'var(--light-on-primary-container)',
        'light-secondary': 'var(--light-secondary)',
        'light-on-secondary': 'var(--light-on-secondary)',
        'light-secondary-container': 'var(--light-secondary-container)',
        'light-on-secondary-container': 'var(--light-on-secondary-container)',
        'light-tertiary': 'var(--light-tertiary)',
        'light-on-tertiary': 'var(--light-on-tertiary)',
        'light-tertiary-container': 'var(--light-tertiary-container)',
        'light-on-tertiary-container': 'var(--light-on-tertiary-container)',
        'light-error': 'var(--light-error)',
        'light-on-error': 'var(--light-on-error)',
        'light-error-container': 'var(--light-error-container)',
        'light-on-error-container': 'var(--light-on-error-container)',
        'light-background': 'var(--light-background)',
        'light-on-background': 'var(--light-on-background)',
        'light-surface': 'var(--light-surface)',
        'light-surface-dim': 'var(--light-surface-dim)',
        'light-surface-bright': 'var(--light-surface-bright)',
        'light-surface-container-lowest': 'var(--light-surface-container-lowest)',
        'light-surface-container-low': 'var(--light-surface-container-low)',
        'light-surface-container': 'var(--light-surface-container)',
        'light-surface-container-high': 'var(--light-surface-container-high)',
        'light-surface-container-highest': 'var(--light-surface-container-highest)',
        'light-on-surface': 'var(--light-on-surface)',
        'light-surface-variant': 'var(--light-surface-variant)',
        'light-on-surface-variant': 'var(--light-on-surface-variant)',
        'light-outline': 'var(--light-outline)',
        'light-outline-variant': 'var(--light-outline-variant)',
        'light-inverse-surface': 'var(--light-inverse-surface)',
        'light-inverse-on-surface': 'var(--light-inverse-on-surface)',
        'light-inverse-primary': 'var(--light-inverse-primary)'
      },
      borderRadius: {
        sm: '6px',
        DEFAULT: '10px',
        md: '16px',
        lg: '20px',
        full: '9999px'
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '12px',
        'gutter-lg': '16px',
        'gutter-xl': '24px',
        section: '24px',
        'page-margin': '20px'
      },
      fontFamily: {
        display: ['"Plus Jakarta Sans"', 'sans-serif'],
        headline: ['"Plus Jakarta Sans"', 'sans-serif'],
        title: ['Inter', 'sans-serif'],
        body: ['Inter', 'sans-serif'],
        label: ['Inter', 'sans-serif'],
        mono: ['"JetBrains Mono"', 'monospace']
      },
      fontSize: {
        'display-lg': ['36px', { lineHeight: '44px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'display-lg-mobile': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-lg': ['24px', { lineHeight: '32px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-md': ['20px', { lineHeight: '28px', letterSpacing: '-0.15px', fontWeight: '600' }],
        'title-lg': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['14px', { lineHeight: '20px', letterWeight: '0px', fontWeight: '600' }],
        'body-lg': ['15px', { lineHeight: '22px', letterSpacing: '0px', fontWeight: '400' }],
        'body-md': ['13px', { lineHeight: '20px', letterSpacing: '0px', fontWeight: '400' }],
        'label-lg': ['13px', { lineHeight: '18px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '500' }],
        'mono-md': ['12px', { lineHeight: '18px', letterSpacing: '0px', fontWeight: '500' }]
      },
      transitionDuration: {
        'state-change': '100ms',
        'surface-enter': '220ms',
        'surface-exit': '150ms'
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'surface-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'surface-exit': 'cubic-bezier(0.3, 0, 1, 1)'
      }
    }
  },
  plugins: []
}
```

- [ ] **Step 4: 创建三个 env 文件**

`.env.development`：

```
VITE_USE_MOCK=true
VITE_API_BASE=
```

`.env.production`：

```
VITE_USE_MOCK=false
VITE_API_BASE=
```

`.env.example`：

```
# true：使用 src/mock 下的本地数据，不请求后端
# false：使用 src/api/real.js 请求真实后端
VITE_USE_MOCK=true
# 后端基地址，留空则走 vite.config.js 的 dev proxy
VITE_API_BASE=
```

- [ ] **Step 5: 安装依赖并生成锁文件**

Run: `cd frontend-tenant && npm install`

Expected: 退出码 0，生成 `package-lock.json` 与 `node_modules/`。`npm ls tailwindcss` 显示 `tailwindcss@3.4.x`。

- [ ] **Step 6: 确认 material-symbols 包可用**

Run: `cd frontend-tenant && ls node_modules/material-symbols/`

Expected: 目录存在。若包结构与预期不符（找不到 CSS 入口），改用 `@element-plus/icons-vue` 并在后续组件中以 `<el-icon>` 替代 `<span class="material-symbols-outlined">`，同时在 `README.md` 记录该降级。

- [ ] **Step 7: 提交**

```bash
git add frontend-tenant/package.json frontend-tenant/package-lock.json frontend-tenant/postcss.config.js frontend-tenant/tailwind.config.js frontend-tenant/.env.development frontend-tenant/.env.production frontend-tenant/.env.example
git commit -m "build(tenant): 引入 Tailwind 3、字体与图标依赖并生成锁文件"
```

`.gitignore` 顶层已有 `.env` 规则，会忽略 `.env` 但**不**忽略 `.env.development` 等带后缀的文件，因此这三个文件需要显式 `git add`，并确认 `git status` 中它们未被忽略。

---

## Task 2: 设计令牌与样式入口

**Files:**
- Create: `frontend-tenant/src/styles/tokens.css`
- Create: `frontend-tenant/src/styles/tailwind.css`
- Create: `frontend-tenant/src/styles/element.css`
- Modify: `frontend-tenant/src/main.js`
- Delete: `frontend-tenant/src/styles/tenant.scss`

- [ ] **Step 1: 创建 tokens.css**

按 `docs/design/vsaas_design_system.md` 的 colors(light) / typography / spacing / rounded / motion 全量落成变量。dark token 只落变量、不启用（27 个原型全部使用 light）：

```css
/*
 * vSaaS 设计令牌 —— 来源 docs/design/vsaas_design_system.md
 * light token 由 tailwind.config.js 引用；dark token 仅保留定义，当前未启用。
 */
@import '@fontsource/plus-jakarta-sans/600.css';
@import '@fontsource/plus-jakarta-sans/700.css';
@import '@fontsource/inter/400.css';
@import '@fontsource/inter/500.css';
@import '@fontsource/inter/600.css';
@import '@fontsource/jetbrains-mono/500.css';
@import 'material-symbols/outlined.css';

:root {
  /* 语义状态色 */
  --success: #1E7E34;
  --on-success: #FFFFFF;
  --success-container: #E3F5E8;
  --on-success-container: #0F5123;
  --warning: #9F4800;
  --on-warning: #FFFFFF;
  --warning-container: #FFF0E0;
  --on-warning-container: #662E00;

  /* light 主题 */
  --light-primary: #005EC4;
  --light-on-primary: #FFFFFF;
  --light-primary-container: #0071E3;
  --light-on-primary-container: #F7FBFF;
  --light-secondary: #005EC4;
  --light-on-secondary: #FFFFFF;
  --light-secondary-container: #E5F1FF;
  --light-on-secondary-container: #003B7D;
  --light-tertiary: #5E5CE6;
  --light-on-tertiary: #FFFFFF;
  --light-tertiary-container: #ECEBFF;
  --light-on-tertiary-container: #2C2A8A;
  --light-error: #C41222;
  --light-on-error: #FFFFFF;
  --light-error-container: #FFE5E7;
  --light-on-error-container: #8B000E;
  --light-background: #F5F5F7;
  --light-on-background: #1D1D1F;
  --light-surface: #F5F5F7;
  --light-surface-dim: #E5E5EA;
  --light-surface-bright: #FFFFFF;
  --light-surface-container-lowest: #FFFFFF;
  --light-surface-container-low: #F2F2F7;
  --light-surface-container: #E5E5EA;
  --light-surface-container-high: #D1D1D6;
  --light-surface-container-highest: #C7C7CC;
  --light-on-surface: #1D1D1F;
  --light-surface-variant: #E5F1FF;
  --light-on-surface-variant: #515154;
  --light-outline: #6E6E73;
  --light-outline-variant: #D2D2D7;
  --light-inverse-surface: #1D1D1F;
  --light-inverse-on-surface: #F5F5F7;
  --light-inverse-primary: #66A9FF;

  /* dark 主题（定义保留，尚未启用） */
  --dark-primary: #66A9FF;
  --dark-on-primary: #002B5C;
  --dark-primary-container: #0A84FF;
  --dark-on-primary-container: #1F1F1F;
  --dark-secondary: #66A9FF;
  --dark-on-secondary: #002B5C;
  --dark-secondary-container: #0A84FF;
  --dark-on-secondary-container: #1F1F1F;
  --dark-tertiary: #9D9BFF;
  --dark-on-tertiary: #1E1C66;
  --dark-tertiary-container: #5E5CE6;
  --dark-on-tertiary-container: #FFFFFF;
  --dark-error: #FF6961;
  --dark-on-error: #5C0009;
  --dark-error-container: #8B000E;
  --dark-on-error-container: #FFE5E7;
  --dark-background: #1C1C1E;
  --dark-on-background: #F5F5F7;
  --dark-surface: #1C1C1E;
  --dark-surface-dim: #141416;
  --dark-surface-bright: #2C2C2E;
  --dark-surface-container-lowest: #141416;
  --dark-surface-container-low: #2C2C2E;
  --dark-surface-container: #3A3A3C;
  --dark-surface-container-high: #48484A;
  --dark-surface-container-highest: #636366;
  --dark-on-surface: #F5F5F7;
  --dark-surface-variant: #2C2C2E;
  --dark-on-surface-variant: #AEAEB2;
  --dark-outline: #8E8E93;
  --dark-outline-variant: #3A3A3C;
  --dark-inverse-surface: #F5F5F7;
  --dark-inverse-on-surface: #1D1D1F;
  --dark-inverse-primary: #005EC4;

  /* 层级：卡片投影 */
  --shadow-card: 0 1px 3px rgba(26, 28, 27, 0.04);

  /* 侧栏宽度 */
  --sidebar-w: 224px;
}

@media (prefers-reduced-motion: reduce) {
  *, *::before, *::after {
    animation-duration: 0.01ms !important;
    transition-duration: 0.01ms !important;
  }
}
```

- [ ] **Step 2: 创建 tailwind.css**

```css
@tailwind base;
@tailwind components;
@tailwind utilities;

@layer base {
  html, body, #app {
    height: 100%;
    margin: 0;
  }
  body {
    background: var(--light-surface);
    color: var(--light-on-surface);
  }
  /* 技术参数数字等宽对齐 */
  .tabular-nums {
    font-variant-numeric: tabular-nums;
  }
}
```

- [ ] **Step 3: 创建 element.css**

用 Element Plus 的 CSS 变量机制把主题对齐设计系统：

```css
/* Element Plus 主题覆盖 —— 对齐 docs/design 设计系统 */
:root {
  --el-color-primary: var(--light-primary);
  --el-color-primary-light-3: #2E7BD0;
  --el-color-primary-light-5: #5C98DD;
  --el-color-primary-light-7: #8DB6E8;
  --el-color-primary-light-8: #AECDF0;
  --el-color-primary-light-9: var(--light-secondary-container);
  --el-color-primary-dark-2: #004B9C;

  --el-color-success: var(--success);
  --el-color-warning: var(--warning);
  --el-color-danger: var(--light-error);
  --el-color-error: var(--light-error);

  --el-bg-color: var(--light-surface-container-lowest);
  --el-bg-color-page: var(--light-surface);
  --el-text-color-primary: var(--light-on-surface);
  --el-text-color-regular: var(--light-on-surface-variant);
  --el-text-color-secondary: var(--light-outline);
  --el-border-color: var(--light-outline-variant);
  --el-border-color-light: var(--light-surface-container);
  --el-border-color-lighter: var(--light-surface-container-low);

  --el-border-radius-base: 10px;
  --el-border-radius-small: 6px;
  --el-border-radius-round: 9999px;

  --el-font-family: Inter, "PingFang SC", "Microsoft YaHei", "Noto Sans SC", system-ui, sans-serif;
  --el-font-size-base: 13px;
  --el-box-shadow-light: var(--shadow-card);
}

/* 表格：细分割线、无粗边框 */
.el-table {
  --el-table-border-color: var(--light-surface-container);
  --el-table-header-bg-color: var(--light-surface-container-low);
  --el-table-header-text-color: var(--light-on-surface-variant);
  --el-table-tr-bg-color: var(--light-surface-container-lowest);
  --el-table-row-hover-bg-color: var(--light-surface-container-low);
  font-size: 13px;
}
.el-table th.el-table__cell {
  font-weight: 600;
}

/* 输入框：10px 圆角 + 细边框 */
.el-input__wrapper,
.el-textarea__inner,
.el-select__wrapper {
  border-radius: 10px;
  box-shadow: 0 0 0 1px var(--light-outline-variant) inset;
}
.el-input__wrapper.is-focus,
.el-select__wrapper.is-focused {
  box-shadow: 0 0 0 2px var(--light-secondary) inset;
}

/* 弹窗与下拉：16px 圆角 + 柔和投影 */
.el-dialog {
  border-radius: 16px;
}
.el-popper.is-light {
  border-radius: 10px;
  border-color: var(--light-outline-variant);
  box-shadow: 0 4px 16px rgba(26, 28, 27, 0.08);
}

/* 分页：激活态用系统蓝 */
.el-pagination.is-background .el-pager li.is-active {
  background-color: var(--light-primary);
}
```

- [ ] **Step 4: 改 main.js**

```js
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/dist/locale/zh-cn.mjs'
import * as Icons from '@element-plus/icons-vue'
import App from './App.vue'
import router from './router'
import './styles/tokens.css'
import './styles/tailwind.css'
import './styles/element.css'

const app = createApp(App)
for (const [k, c] of Object.entries(Icons)) app.component(k, c)
app.use(createPinia())
app.use(router)
app.use(ElementPlus, { locale: zhCn })
app.mount('#app')
```

顺序要求：`tokens.css` 必须在 `element.css` 之前（后者引用前者的变量），且三者都在 `element-plus/dist/index.css` 之后（覆盖优先级）。

- [ ] **Step 5: 删除 tenant.scss**

Run: `git rm frontend-tenant/src/styles/tenant.scss`

- [ ] **Step 6: 提交**

```bash
git add frontend-tenant/src/styles frontend-tenant/src/main.js
git commit -m "feat(tenant): 落地设计令牌与 Element Plus 主题覆盖"
```

---

## Task 3: 数据层（real / mock 开关）

**Files:**
- Create: `frontend-tenant/src/api/real.js`
- Create: `frontend-tenant/src/api/mock.js`
- Modify: `frontend-tenant/src/api/index.js`
- Create: `frontend-tenant/src/mock/helper.js`
- Create: `frontend-tenant/src/mock/auth.js`
- Create: `frontend-tenant/src/mock/devices.js`
- Create: `frontend-tenant/src/mock/channels.js`
- Create: `frontend-tenant/src/mock/alarms.js`
- Create: `frontend-tenant/src/mock/records.js`
- Create: `frontend-tenant/src/mock/billing.js`
- Create: `frontend-tenant/src/mock/org.js`
- Create: `frontend-tenant/src/mock/settings.js`

- [ ] **Step 1: 创建 real.js**

把现 `api/index.js` 的 10 个函数原样搬入，并按「数据契约」一节补齐其余真实接口。**后端没有的接口不写**：

```js
import request from '../utils/request'

// ---- 认证 ----
export const login = (data) => request.post('/api/auth/login', data)
export const refreshToken = (refreshToken) => request.post('/api/auth/refresh', { refreshToken })
export const logout = () => request.post('/api/auth/logout')
export const getMe = () => request.get('/api/auth/me')
export const changePassword = (data) => request.post('/api/auth/password', data)

// ---- 设备与通道 ----
export const getOnlineStats = () => request.get('/api/device/online-stats')
export const getDeviceList = (params) => request.get('/api/device/list', { params })
export const getDeviceDetail = (id) => request.get(`/api/device/${id}`)
export const addDevice = (data) => request.post('/api/device', data)
export const updateDevice = (id, data) => request.put(`/api/device/${id}`, data)
export const deleteDevice = (id) => request.delete(`/api/device/${id}`)
export const getChannelList = (params) => request.get('/api/channel/list', { params })
export const getChannelsByDevice = (deviceId) => request.get(`/api/channel/by-device/${deviceId}`)

// ---- 播放 ----
export const getPlayByChannel = (channelId) => request.get(`/api/media/play/channel/${channelId}`)

// ---- 告警 ----
export const getAlarmList = (params) => request.get('/api/alarm/list', { params })
export const handleAlarm = (id) => request.put(`/api/alarm/${id}/handle`)
export const getAlarmWsTicket = () => request.get('/api/alarm/ws-ticket')

// ---- 录像 ----
export const getRecordFiles = (params) => request.get('/api/record/file/list', { params })
export const getRecordPlay = (id) => request.get(`/api/record/file/${id}/play`)
export const getRecordPlans = (channelId) => request.get('/api/record/plan/list', { params: { channelId } })

// ---- 计费 ----
export const getBillList = (params) => request.get('/api/billing/bill/list', { params })
export const getBillDetail = (id) => request.get(`/api/billing/bill/${id}`)
export const getPackageList = () => request.get('/api/billing/package/list')
export const getUsageSummary = (params) => request.get('/api/billing/usage/summary', { params })
export const getArrearsStatus = () => request.get('/api/billing/arrears/status')

// ---- 租户 / 组织 / 用户 / 角色 ----
export const getCurrentTenant = () => request.get('/api/tenant/current')
export const getOrgList = () => request.get('/api/org/list')
export const createOrg = (data) => request.post('/api/org', data)
export const updateOrg = (id, data) => request.put(`/api/org/${id}`, data)
export const deleteOrg = (id) => request.delete(`/api/org/${id}`)
export const getUserList = (params) => request.get('/api/user/list', { params })
export const getRoleList = (params) => request.get('/api/role/list', { params })
```

**注意：以下能力后端未提供，`real.js` 中故意不写函数** —— `register`、`sendSmsCode`、`resetPassword`、`ptzControl`、`getNvrHealth`、`getStorageUsage`、`getStreamLatency`、`getTenantSettings`、`updateTenantSettings`、`rotateGb28181Secret`、`inviteMember`。页面对这些能力的调用必须走 Task 4 的 `unavailable()` 通道。

- [ ] **Step 2: 创建 mock/helper.js**

```js
/** 模拟网络延迟，便于观察 loading 态 */
export const delay = (ms = 260) => new Promise((resolve) => setTimeout(resolve, ms))

/** 包装成与后端 Result<T> 一致的结构 */
export const ok = (data) => ({ code: 200, msg: 'ok', data })

/** 构造分页结构，与 MyBatis-Plus Page 一致 */
export const page = (records, { page: p = 1, size = 20 } = {}) => ({
  records,
  total: records.length,
  size,
  current: p,
  pages: Math.max(1, Math.ceil(records.length / size))
})

/** 统一 mock 响应：延迟 + 包装 */
export const respond = async (data, ms) => {
  await delay(ms)
  return ok(data)
}
```

- [ ] **Step 3: 创建各 mock 数据模块**

`src/mock/devices.js` —— 6 家门店、48 路摄像机。字段名对齐 `DeviceInfo` 与 `DeviceChannel`，原型里的展示字段（延迟 ms、云存已用 %）作为**前端展示附加字段**放在 `extra` 里，不与后端实体混淆：

```js
// 门店（对应后端 SysOrg）
export const orgs = [
  { id: 1, tenantId: 1042, parentId: 0, orgName: '西湖旗舰店', orgCode: 'STORE-HZ01', sort: 1, status: 1,
    address: '杭州市西湖区延安路 188 号', manager: '陈思远' },
  { id: 2, tenantId: 1042, parentId: 0, orgName: '滨江天街店', orgCode: 'STORE-HZ02', sort: 2, status: 1,
    address: '杭州市滨江区江南大道 228 号', manager: '王志强' },
  { id: 3, tenantId: 1042, parentId: 0, orgName: '钱江新城店', orgCode: 'STORE-HZ03', sort: 3, status: 1,
    address: '杭州市上城区富春路 701 号', manager: '林晓敏' }
]

// 通道（对应后端 DeviceChannel）。extra 内为原型展示字段，后端实体中不存在。
export const channels = [
  { id: 101, tenantId: 1042, deviceId: 1, channelCode: 'CAM-HZ01-01', channelName: '西湖旗舰店 · 收银台 01',
    streamUrl: 'webrtc://edge01.vsaas.cn/live/CAM-HZ01-01', status: 1,
    extra: { orgId: 1, latencyMs: 36, storageUsedPct: 64, resolution: '1080P', codec: 'H.265', bitrateMbps: 1.8,
      gb28181Id: '34020000001320000001', model: '海康 DS-2CD3T46WD', node: '杭州边缘节点 01', packetLossPct: 0.0 } },
  { id: 102, tenantId: 1042, deviceId: 1, channelCode: 'CAM-HZ01-02', channelName: '西湖旗舰店 · 正门入口',
    streamUrl: 'webrtc://edge01.vsaas.cn/live/CAM-HZ01-02', status: 1,
    extra: { orgId: 1, latencyMs: 39, storageUsedPct: 71, resolution: '2K', codec: 'H.265', bitrateMbps: 2.4,
      gb28181Id: '34020000001320000002', model: '海康 DS-2CD3T46WD', node: '杭州边缘节点 01', packetLossPct: 0.0 } },
  { id: 103, tenantId: 1042, deviceId: 2, channelCode: 'CAM-HZ02-01', channelName: '滨江天街店 · 主货架区',
    streamUrl: 'webrtc://edge02.vsaas.cn/live/CAM-HZ02-01', status: 1,
    extra: { orgId: 2, latencyMs: 44, storageUsedPct: 58, resolution: '1080P', codec: 'H.265', bitrateMbps: 1.6,
      gb28181Id: '34020000001320000003', model: '海康 DS-2CD3T46WD', node: '杭州边缘节点 02', packetLossPct: 0.0 } },
  { id: 104, tenantId: 1042, deviceId: 2, channelCode: 'CAM-HZ02-04', channelName: '滨江天街店 · 仓储通道',
    streamUrl: 'webrtc://edge02.vsaas.cn/live/CAM-HZ02-04', status: 1,
    extra: { orgId: 2, latencyMs: 182, storageUsedPct: 62, resolution: '1080P', codec: 'H.265', bitrateMbps: 1.1,
      gb28181Id: '34020000001320000004', model: '海康 DS-2CD3T46WD', node: '杭州边缘节点 02', packetLossPct: 1.2 } },
  { id: 105, tenantId: 1042, deviceId: 3, channelCode: 'CAM-HZ03-02', channelName: '钱江新城店 · 茶饮吧台',
    streamUrl: 'webrtc://edge03.vsaas.cn/live/CAM-HZ03-02', status: 1,
    extra: { orgId: 3, latencyMs: 35, storageUsedPct: 55, resolution: '1080P', codec: 'H.265', bitrateMbps: 1.7,
      gb28181Id: '34020000001320000005', model: '海康 DS-2CD3T46WD', node: '杭州边缘节点 03', packetLossPct: 0.0 } },
  { id: 106, tenantId: 1042, deviceId: 3, channelCode: 'CAM-HZ03-05', channelName: '钱江新城店 · 仓库后门',
    streamUrl: null, status: 0,
    extra: { orgId: 3, latencyMs: null, storageUsedPct: 48, resolution: '1080P', codec: 'H.265', bitrateMbps: 0,
      gb28181Id: '34020000001320000006', model: '海康 DS-2CD3T46WD', node: '杭州边缘节点 03', packetLossPct: null } }
]

// 设备（对应后端 DeviceInfo）。password 为 WRITE_ONLY，mock 中也不提供。
export const devices = [
  { id: 1, tenantId: 1042, deviceCode: 'NVR-HZ01', deviceName: '西湖旗舰店 NVR 网关', protocol: 'GB28181',
    ip: '10.11.1.10', port: 5060, username: 'admin', status: 1, lastOnlineAt: '2026-12-05 17:09:42',
    createdAt: '2026-01-12 09:00:00', updatedAt: '2026-12-05 17:09:42', orgId: 1 },
  { id: 2, tenantId: 1042, deviceCode: 'NVR-HZ02', deviceName: '滨江天街店 NVR 网关', protocol: 'GB28181',
    ip: '10.12.1.10', port: 5060, username: 'admin', status: 1, lastOnlineAt: '2026-12-05 17:09:40',
    createdAt: '2026-02-03 10:30:00', updatedAt: '2026-12-05 17:09:40', orgId: 2 },
  { id: 3, tenantId: 1042, deviceCode: 'NVR-HZ03', deviceName: '钱江新城店 NVR 网关', protocol: 'GB28181',
    ip: '10.13.1.10', port: 5060, username: 'admin', status: 1, lastOnlineAt: '2026-12-05 16:42:10',
    createdAt: '2026-03-21 14:15:00', updatedAt: '2026-12-05 16:42:10', orgId: 3 }
]

// 总览页 4 张 KPI。原型的 48 路 / 46 在线来自"6 家门店 48 路"的设定，
// 但 channels 数组只有 6 条代表性数据，故 total/online 单独给出。
export const onlineStats = { total: 48, online: 46, offline: 2 }
```

`src/mock/alarms.js`：

```js
// status：0 未处理，1 已处理
export const alarms = [
  { id: 9001, tenantId: 1042, channelId: 106, alarmType: 'DEVICE_OFFLINE',
    alarmContent: 'GB28181 心跳连续 3 次超时，NVR 网关连接中断',
    alarmTime: '2026-12-05 16:42:18', status: 0, createdAt: '2026-12-05 16:42:18',
    extra: { level: 'critical', levelLabel: '严重 · 设备离线', channelCode: 'CAM-HZ03-05',
      channelName: '钱江新城店 · 仓库后门', eventNo: 'EVT-20261204-090', orgName: '钱江新城店',
      actionLabel: '立即处理' } },
  { id: 9002, tenantId: 1042, channelId: 104, alarmType: 'STREAM_ABNORMAL',
    alarmContent: '推流延迟升至 182ms，上行丢包率 1.2%',
    alarmTime: '2026-12-05 16:58:05', status: 0, createdAt: '2026-12-05 16:58:05',
    extra: { level: 'warning', levelLabel: '警告 · 码流异常', channelCode: 'CAM-HZ02-04',
      channelName: '滨江天街店 · 仓储通道', eventNo: 'EVT-20261204-091', orgName: '滨江天街店',
      actionLabel: '确认知悉' } },
  { id: 9003, tenantId: 1042, channelId: 101, alarmType: 'AI_OFF_DUTY',
    alarmContent: '检测到收银区无人值守超过 5 分钟 · 店长已核实为交接班',
    alarmTime: '2026-12-05 14:20:11', status: 1, createdAt: '2026-12-05 14:20:11',
    extra: { level: 'resolved', levelLabel: '已处理 · 收银离岗', channelCode: 'CAM-HZ01-01',
      channelName: '西湖旗舰店 · 收银台 01', eventNo: 'EVT-20261204-088', orgName: '西湖旗舰店',
      actionLabel: '回放片段' } },
  { id: 9004, tenantId: 1042, channelId: 105, alarmType: 'AI_CROWD',
    alarmContent: '午高峰排队人数超过阈值（12 人）· 已增派人手',
    alarmTime: '2026-12-05 12:15:44', status: 1, createdAt: '2026-12-05 12:15:44',
    extra: { level: 'resolved', levelLabel: '已处理 · 客流聚集', channelCode: 'CAM-HZ03-02',
      channelName: '钱江新城店 · 茶饮吧台', eventNo: 'EVT-20261204-083', orgName: '钱江新城店',
      actionLabel: '回放片段' } }
]

export const alarmSummary = {
  pending: 2, pendingCritical: 1,
  todayAiEvents: 11,
  avgResponseMinutes: 3.4, compliancePct: 98,
  notifyChannels: 3
}
```

`src/mock/records.js`：

```js
// 通道 + 保留天数（对应后端 RecordPlan.retainDays）
export const channelPlans = [
  { channelId: 101, channelName: '收银台 01', orgName: '西湖旗舰店', retainDays: 30 },
  { channelId: 102, channelName: '正门入口', orgName: '西湖旗舰店', retainDays: 30 },
  { channelId: 103, channelName: '主货架区', orgName: '滨江天街店', retainDays: 30 },
  { channelId: 104, channelName: '仓储通道', orgName: '滨江天街店', retainDays: 15 },
  { channelId: 105, channelName: '茶饮吧台', orgName: '钱江新城店', retainDays: 30 }
]

// 对应后端 RecordFile
export const recordFiles = [
  { id: 5001, tenantId: 1042, channelId: 101, startTime: '2026-12-04 14:00:00', endTime: '2026-12-04 14:30:00',
    filePath: 'tenant-1042/CAM-HZ01-01/20261204/140000.ts', fileSize: 138_240_000, createdAt: '2026-12-04 14:30:05' },
  { id: 5002, tenantId: 1042, channelId: 101, startTime: '2026-12-04 14:30:00', endTime: '2026-12-04 15:00:00',
    filePath: 'tenant-1042/CAM-HZ01-01/20261204/143000.ts', fileSize: 141_000_000, createdAt: '2026-12-04 15:00:04' },
  { id: 5003, tenantId: 1042, channelId: 101, startTime: '2026-12-04 15:00:00', endTime: '2026-12-04 15:30:00',
    filePath: 'tenant-1042/CAM-HZ01-01/20261204/150000.ts', fileSize: 139_500_000, createdAt: '2026-12-04 15:30:03' }
]

// 时间轴事件标记
export const timelineMarkers = [
  { time: '14:20', label: 'AI 离岗事件', type: 'ai' }
]

// 播放地址（对应 GET /api/record/file/{id}/play 的 Map）
export const recordPlay = { hls: 'https://edge01.vsaas.cn/record/CAM-HZ01-01/20261204/index.m3u8', protocol: 'HLS' }
```

`src/mock/billing.js`：

```js
// 对应后端 BillingBill
export const bills = [
  { id: 7001, tenantId: 1042, billNo: 'INV-202612-01', billMonth: '2026-12', totalAmount: 2480.00, paidAmount: 2480.00,
    status: 1, startTime: '2026-12-01 00:00:00', endTime: '2026-12-31 23:59:59', createdAt: '2026-12-01 02:00:00',
    extra: { period: '2026-12-01 ~ 12-31', items: '连锁商业版 50 路 + 2TB 云存', statusLabel: '已结算' } },
  { id: 7002, tenantId: 1042, billNo: 'INV-202611-01', billMonth: '2026-11', totalAmount: 2540.00, paidAmount: 2540.00,
    status: 1, startTime: '2026-11-01 00:00:00', endTime: '2026-11-30 23:59:59', createdAt: '2026-11-01 02:00:00',
    extra: { period: '2026-11-01 ~ 11-30', items: '连锁商业版 50 路 + 弹性流量包', statusLabel: '已结算' } },
  { id: 7003, tenantId: 1042, billNo: 'INV-202610-01', billMonth: '2026-10', totalAmount: 2480.00, paidAmount: 2480.00,
    status: 1, startTime: '2026-10-01 00:00:00', endTime: '2026-10-31 23:59:59', createdAt: '2026-10-01 02:00:00',
    extra: { period: '2026-10-01 ~ 10-31', items: '连锁商业版 50 路', statusLabel: '已结算' } }
]

// 对应后端 BillingPackage
export const packages = [
  { id: 1, packageCode: 'basic', packageName: '基础版', price: 99.00, billingType: 1,
    maxChannels: 10, maxStorageGb: 100, retainDays: 7, status: 1 },
  { id: 2, packageCode: 'pro', packageName: '专业版', price: 299.00, billingType: 1,
    maxChannels: 50, maxStorageGb: 500, retainDays: 30, status: 1 },
  { id: 3, packageCode: 'enterprise', packageName: '企业版', price: 999.00, billingType: 1,
    maxChannels: 200, maxStorageGb: 2000, retainDays: 90, status: 1 }
]

// 当前订阅（原型的"连锁商业版 · 50 路"）
export const subscription = {
  packageName: '连锁商业版', channels: 50, pricePerMonth: 2480, autoRenew: true,
  usedChannels: 48, overagePricePerChannel: 45,
  storageUsedTb: 1.42, storageQuotaTb: 2.0, storageRetainDays: 18, storagePolicy: '自动覆盖',
  nextBillDate: '2027-01-01'
}

// 对应后端 SysTenant
export const tenant = {
  id: 1042, tenantCode: 'TENANT-1042', tenantName: '华东连锁餐饮', status: 1, packageId: 2,
  expireTime: '2027-01-01 00:00:00'
}
```

`src/mock/org.js`：

```js
// 对应后端 SysOrg，附加原型展示字段
export const orgs = [
  { id: 1, tenantId: 1042, parentId: 0, orgName: '西湖旗舰店', orgCode: 'STORE-HZ01', sort: 1, status: 1,
    extra: { channelCount: 12, health: 'all-online', healthLabel: '全部在线',
      address: '杭州市西湖区延安路 188 号', manager: '陈思远' } },
  { id: 2, tenantId: 1042, parentId: 0, orgName: '滨江天街店', orgCode: 'STORE-HZ02', sort: 2, status: 1,
    extra: { channelCount: 10, health: 'high-latency', healthLabel: '1 路高延迟',
      address: '杭州市滨江区江南大道 228 号', manager: '王志强' } },
  { id: 3, tenantId: 1042, parentId: 0, orgName: '钱江新城店', orgCode: 'STORE-HZ03', sort: 3, status: 1,
    extra: { channelCount: 8, health: 'offline', healthLabel: '1 路离线',
      address: '杭州市上城区富春路 701 号', manager: '林晓敏' } }
]

// 对应后端 SysUser，附加原型的角色与门店范围
export const members = [
  { id: 1, tenantId: 1042, username: 'lijunjie', realName: '李俊杰', phone: '138****0001', email: null, status: 1,
    extra: { roleName: '租户超级管理员', scope: '全部 6 家门店（含计费与设备接入）',
      lastLoginAt: '12-04 17:05:12', editable: false, ownerLabel: '所有者' } },
  { id: 2, tenantId: 1042, username: 'chensiyuan', realName: '陈思远', phone: '138****0002', email: null, status: 1,
    extra: { roleName: '门店店长', scope: '西湖旗舰店（实时预览 / 回放 / 告警确认）',
      lastLoginAt: '12-04 16:48:03', editable: true, ownerLabel: null } },
  { id: 3, tenantId: 1042, username: 'linxiaomin', realName: '林晓敏', phone: '138****0003', email: null, status: 1,
    extra: { roleName: '区域巡检员', scope: '滨江天街店、钱江新城店（只读预览）',
      lastLoginAt: '12-04 15:19:40', editable: true, ownerLabel: null } }
]

// 对应后端 SysRole
export const roles = [
  { id: 1, tenantId: 1042, roleCode: 'TENANT_ADMIN', roleName: '租户管理员', remark: '全部权限', status: 1 },
  { id: 2, tenantId: 1042, roleCode: 'OPERATOR', roleName: '操作员', remark: '预览/回放/告警确认', status: 1 },
  { id: 3, tenantId: 1042, roleCode: 'VIEWER', roleName: '只读用户', remark: '只读预览', status: 1 }
]
```

`src/mock/auth.js`：

```js
export const loginResult = {
  accessToken: 'mock-access-token',
  token: 'mock-access-token',
  refreshToken: 'mock-refresh-token',
  expiresIn: 1800,
  userId: 1,
  tenantId: 1042,
  username: 'lijunjie',
  realName: '李俊杰',
  roles: ['TENANT_ADMIN'],
  platformAdmin: false
}

export const me = {
  userId: 1,
  tenantId: 1042,
  username: 'lijunjie',
  realName: '李俊杰',
  roles: ['TENANT_ADMIN'],
  platformAdmin: false
}

// 侧栏展示用
export const profile = { displayName: '李俊杰', initial: '李', roleLabel: '华东连锁区 · 店主' }
```

`src/mock/settings.js`：

```js
// 后端暂无对应接口，mock 下提供原型展示数据
export const settings = {
  adminName: '李俊杰',
  phone: '138****0001',
  twoFactorEnabled: true,
  wechatQuickLogin: true,
  sip: {
    domainId: '34020000002000000001',
    endpoint: 'sip.vsaas.cn:5060 (UDP/TCP)',
    secretMasked: 'vsaas_live_8f92••••••••4b1e'
  },
  notify: {
    wsPopup: true,
    wechatTemplate: true
  },
  storage: {
    recordMode: 'continuous',       // continuous | motion
    recordModeLabel: '24 小时连续云端切片 (H.265)',
    autoOverwrite: true,
    quotaTb: 2.0
  }
}

// 注册流程套餐（原型 02 的三档，与后端 billing_package 种子不同，属展示数据）
export const registerPlans = [
  { key: 'trial', name: '7 天免费试用', price: 0, unit: '', recommended: false,
    features: '含 8 路通道 · 7 天云端回放 · 快速验证 GB28181 接入。', cta: '点击选择' },
  { key: 'pro', name: '连锁专业版', price: 89, unit: '/ 路 / 月', recommended: true,
    features: '15 天循环录像 · 人形移动告警 · 小程序多端实时巡检。', cta: '当前已选' },
  { key: 'flagship', name: '企业旗舰版', price: 139, unit: '/ 路 / 月', recommended: false,
    features: '30 天异地冗余存储 · 独立 SRS 边缘带宽保障 · 全量审计。', cta: '点击选择' }
]

export const registerPreview = { tenantCode: 'TEN-2048', channels: 16, firstMonthEstimate: 1424 }
```

`src/mock/channels.js` —— 仅为重导出，避免视图直接引用 `devices.js` 的内部命名：

```js
export { channels, devices, onlineStats, orgs } from './devices.js'
```

- [ ] **Step 4: 创建 mock.js**

`mock.js` 与 `real.js` **导出同名函数**。后端没有的能力在 mock 下提供：

```js
import { respond, page, ok } from '../mock/helper.js'
import { loginResult, me } from '../mock/auth.js'
import { devices, channels, onlineStats } from '../mock/devices.js'
import { alarms, alarmSummary } from '../mock/alarms.js'
import { recordFiles, recordPlay, channelPlans, timelineMarkers } from '../mock/records.js'
import { bills, packages, subscription, tenant } from '../mock/billing.js'
import { orgs, members, roles } from '../mock/org.js'
import { settings, registerPlans, registerPreview } from '../mock/settings.js'

// ---- 认证 ----
export const login = async (data) => {
  await respond(null)
  if (!data?.username || !data?.password) {
    return Promise.reject({ code: 400, msg: '用户名和密码不能为空' })
  }
  return ok({ ...loginResult, username: data.username })
}
export const refreshToken = async () => respond({ ...loginResult })
export const logout = async () => respond(null)
export const getMe = async () => respond(me)
export const changePassword = async () => respond(null)

// ---- 设备与通道 ----
export const getOnlineStats = async () => respond(onlineStats)
export const getDeviceList = async ({ page: p = 1, size = 20 } = {}) => respond(page(devices, { page: p, size }))
export const getDeviceDetail = async (id) => respond(devices.find((d) => d.id === Number(id)) || null)
export const addDevice = async (data) => respond({ id: Date.now(), ...data })
export const updateDevice = async () => respond(null)
export const deleteDevice = async () => respond(null)
export const getChannelList = async ({ deviceId } = {}) =>
  respond(page(deviceId ? channels.filter((c) => c.deviceId === Number(deviceId)) : channels))
export const getChannelsByDevice = async (deviceId) =>
  respond(channels.filter((c) => c.deviceId === Number(deviceId)))

// ---- 播放 ----
export const getPlayByChannel = async (channelId) => {
  const ch = channels.find((c) => c.id === Number(channelId))
  return respond({ webrtc: ch?.streamUrl || '', flv: '', hls: '' })
}

// ---- 告警 ----
export const getAlarmList = async ({ channelId, status } = {}) => {
  let list = alarms
  if (channelId != null) list = list.filter((a) => a.channelId === Number(channelId))
  if (status != null) list = list.filter((a) => a.status === Number(status))
  return respond(page(list))
}
export const handleAlarm = async (id) => {
  const a = alarms.find((x) => x.id === Number(id))
  if (a) a.status = 1
  return respond(null)
}
export const getAlarmWsTicket = async () => respond({ ticket: 'mock-ws-ticket', url: null })
export const getAlarmSummary = async () => respond(alarmSummary)

// ---- 录像 ----
export const getRecordFiles = async ({ channelId } = {}) =>
  respond(page(channelId ? recordFiles.filter((f) => f.channelId === Number(channelId)) : recordFiles))
export const getRecordPlay = async () => respond(recordPlay)
export const getRecordPlans = async () => respond(channelPlans)
export const getTimelineMarkers = async () => respond(timelineMarkers)

// ---- 计费 ----
export const getBillList = async () => respond(page(bills))
export const getBillDetail = async (id) => respond(bills.find((b) => b.id === Number(id)) || null)
export const getPackageList = async () => respond(packages)
export const getUsageSummary = async () => respond({ summary: { channel: 48, storage_gb: 1454 }, detailCount: 2 })
export const getArrearsStatus = async () => respond({ inArrears: false, overdueDays: 0 })
export const getSubscription = async () => respond(subscription)

// ---- 租户 / 组织 / 用户 / 角色 ----
export const getCurrentTenant = async () => respond(tenant)
export const getOrgList = async () => respond(orgs)
export const createOrg = async (data) => respond({ id: Date.now(), ...data })
export const updateOrg = async () => respond(null)
export const deleteOrg = async () => respond(null)
export const getUserList = async () => respond(page(members))
export const getRoleList = async () => respond(page(roles))

// ---- 后端暂无接口，仅 mock 下可用 ----
export const register = async () => respond({ tenantCode: registerPreview.tenantCode, userId: 1 })
export const sendSmsCode = async (phone) => respond({ phone, expiresIn: 300 })
export const resetPassword = async () => respond(null)
export const ptzControl = async (direction) => respond({ direction })
export const getNvrHealth = async () => respond({ total: 6, healthy: 6, allHealthy: true })
export const getStorageUsage = async () => respond({ usedTb: 1.42, quotaTb: 2.0, remainDays: 18 })
export const getStreamLatency = async () => respond({ avgMs: 41, transport: 'WebRTC' })
export const getTenantSettings = async () => respond(settings)
export const updateTenantSettings = async () => respond(null)
export const rotateGb28181Secret = async () => respond({ secretMasked: 'vsaas_live_3a71••••••••9c2d' })
export const inviteMember = async (data) => respond({ id: Date.now(), ...data })
export const getRegisterPlans = async () => respond(registerPlans)
```

- [ ] **Step 5: 改 api/index.js 为开关**

```js
/**
 * 数据层唯一入口。页面只从本文件 import。
 * VITE_USE_MOCK=true  → src/api/mock.js（本地数据，不请求后端）
 * VITE_USE_MOCK=false → src/api/real.js（真实后端）
 *
 * 不做静默回退：real 模式下请求失败即抛错，避免联调时 mock 掩盖真实问题。
 */
const useMock = import.meta.env.VITE_USE_MOCK === 'true'

const impl = useMock ? await import('./mock.js') : await import('./real.js')

export const isMock = useMock

/**
 * 后端未提供的能力统一走这里。real 模式下抛错，页面据此提示"后端接口未提供"。
 * 补齐后端后把对应函数写进 real.js，本调用自动失效。
 */
export const unavailable = (name) =>
  Promise.reject({ code: 501, msg: `后端接口未提供：${name}`, unavailable: true, name })

export const {
  login, refreshToken, logout, getMe, changePassword,
  getOnlineStats, getDeviceList, getDeviceDetail, addDevice, updateDevice, deleteDevice,
  getChannelList, getChannelsByDevice, getPlayByChannel,
  getAlarmList, handleAlarm, getAlarmWsTicket,
  getRecordFiles, getRecordPlay, getRecordPlans,
  getBillList, getBillDetail, getPackageList, getUsageSummary, getArrearsStatus,
  getCurrentTenant, getOrgList, createOrg, updateOrg, deleteOrg,
  getUserList, getRoleList
} = impl

// 以下仅 mock 提供；real 模式下调用 unavailable()
const mockOnly = (name) => (useMock ? impl[name] : () => unavailable(name))

export const getAlarmSummary = mockOnly('getAlarmSummary')
export const getTimelineMarkers = mockOnly('getTimelineMarkers')
export const getSubscription = mockOnly('getSubscription')
export const register = mockOnly('register')
export const sendSmsCode = mockOnly('sendSmsCode')
export const resetPassword = mockOnly('resetPassword')
export const ptzControl = mockOnly('ptzControl')
export const getNvrHealth = mockOnly('getNvrHealth')
export const getStorageUsage = mockOnly('getStorageUsage')
export const getStreamLatency = mockOnly('getStreamLatency')
export const getTenantSettings = mockOnly('getTenantSettings')
export const updateTenantSettings = mockOnly('updateTenantSettings')
export const rotateGb28181Secret = mockOnly('rotateGb28181Secret')
export const inviteMember = mockOnly('inviteMember')
export const getRegisterPlans = mockOnly('getRegisterPlans')
```

- [ ] **Step 6: 验证开关两个分支都能解析**

Run: `cd frontend-tenant && node -e "console.log('mock branch ok')" && npx vite build 2>&1 | tail -20`

Expected: 此时 `vite build` 会因缺失 7 个路由文件而失败，但错误必须是「找不到 `./views/Home.vue`」这类**模块解析错误**，不得出现 `mock.js` / `real.js` 的语法或导出错误。若出现后者，先修 `api/index.js`。

- [ ] **Step 7: 提交**

```bash
git add frontend-tenant/src/api frontend-tenant/src/mock
git commit -m "feat(tenant): 数据层拆分为 real/mock 并由 VITE_USE_MOCK 切换"
```

---

## Task 4: 基础 UI 组件

**Files:**
- Create: `frontend-tenant/src/components/ui/UiBadge.vue`
- Create: `frontend-tenant/src/components/ui/UiButton.vue`
- Create: `frontend-tenant/src/components/ui/UiCard.vue`
- Create: `frontend-tenant/src/components/ui/UiSearchbar.vue`
- Create: `frontend-tenant/src/components/ui/UiTypography.vue`

设计系统的 Components 一节引用了 `components/badge.html` 等 5 个文件，压缩包中不存在，由本任务的 Vue 组件承担对应职责。

- [ ] **Step 1: UiBadge.vue**

对应 `badge-numeric`、`badge-dot`。原型中导航项的未读数用 `inline-flex items-center justify-center min-w-5 h-5 px-1.5 rounded-full bg-light-primary text-light-on-primary tabular-nums`：

```vue
<template>
  <span v-if="variant === 'numeric'" :class="numericClass">
    <slot>{{ count }}</slot>
  </span>
  <span v-else :class="dotClass" />
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  variant: { type: String, default: 'numeric', validator: (v) => ['numeric', 'dot'].includes(v) },
  count: { type: [Number, String], default: null },
  tone: { type: String, default: 'primary', validator: (v) => ['primary', 'error', 'success', 'warning', 'neutral'].includes(v) }
})

const TONE = {
  primary: 'bg-light-primary text-light-on-primary',
  error: 'bg-light-error text-light-on-error',
  success: 'bg-success text-on-success',
  warning: 'bg-warning text-on-warning',
  neutral: 'bg-light-surface-container text-light-on-surface-variant'
}

const numericClass = computed(() => [
  'inline-flex items-center justify-center min-w-5 h-5 px-1.5 rounded-full font-label text-label-sm tabular-nums',
  TONE[props.tone]
])

const dotClass = computed(() => ['inline-block w-2 h-2 rounded-full', TONE[props.tone]])
</script>
```

- [ ] **Step 2: UiButton.vue**

对应 `button-primary`、`button-icon`、`button-with-icon`。原型主按钮 class 为 `inline-flex items-center gap-gutter-sm px-gutter-lg py-gutter-sm rounded bg-light-primary text-light-on-primary font-label text-label-lg transition-colors duration-state-change ease-state-change`：

```vue
<template>
  <button :type="type" :class="cls" :disabled="disabled || loading" @click="$emit('click', $event)">
    <span v-if="loading" class="material-symbols-outlined text-title-lg animate-spin">progress_activity</span>
    <span v-else-if="icon" class="material-symbols-outlined text-title-lg">{{ icon }}</span>
    <span v-if="!iconOnly" class="font-label text-label-lg"><slot /></span>
  </button>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  variant: { type: String, default: 'primary', validator: (v) => ['primary', 'secondary', 'ghost', 'danger'].includes(v) },
  icon: { type: String, default: '' },
  iconOnly: { type: Boolean, default: false },
  type: { type: String, default: 'button' },
  disabled: { type: Boolean, default: false },
  loading: { type: Boolean, default: false },
  block: { type: Boolean, default: false }
})
defineEmits(['click'])

const VARIANT = {
  primary: 'bg-light-primary text-light-on-primary hover:bg-light-primary-container',
  secondary: 'bg-light-secondary-container text-light-on-secondary-container hover:bg-light-surface-variant',
  ghost: 'bg-transparent text-light-on-surface-variant hover:bg-light-surface-container-low hover:text-light-on-surface',
  danger: 'bg-light-error text-light-on-error hover:opacity-90'
}

const cls = computed(() => [
  'inline-flex items-center justify-center gap-gutter-sm rounded font-label text-label-lg',
  'transition-colors duration-state-change ease-state-change',
  'disabled:opacity-50 disabled:cursor-not-allowed',
  props.iconOnly ? 'p-gutter-sm' : 'px-gutter-lg py-gutter-sm',
  VARIANT[props.variant],
  props.block && 'w-full'
])
</script>
```

- [ ] **Step 3: UiCard.vue**

对应 `card-elevated`、`card-action`、`card-interactive`。设计系统：卡片 `surface-container-lowest`（`#FFFFFF`）+ `1px` `outline-variant` 细边框 + `0 1px 3px rgba(26,28,27,0.04)` 投影 + 16px 圆角：

```vue
<template>
  <component :is="interactive ? 'button' : 'div'" :class="cls" @click="interactive && $emit('click', $event)">
    <header v-if="$slots.header" class="flex items-center justify-between gap-gutter-md pb-gutter-md border-b border-light-outline-variant">
      <slot name="header" />
    </header>
    <slot />
    <footer v-if="$slots.footer" class="flex items-center gap-gutter-sm pt-gutter-md border-t border-light-outline-variant">
      <slot name="footer" />
    </footer>
  </component>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  variant: { type: String, default: 'elevated', validator: (v) => ['elevated', 'action', 'interactive'].includes(v) },
  padding: { type: String, default: 'md', validator: (v) => ['none', 'sm', 'md', 'lg'].includes(v) }
})
defineEmits(['click'])

const PADDING = { none: 'p-0', sm: 'p-gutter-md', md: 'p-gutter-lg', lg: 'p-gutter-xl' }

const cls = computed(() => [
  'bg-light-surface-container-lowest border border-light-outline-variant rounded-md text-left',
  'shadow-[0_1px_3px_rgba(26,28,27,0.04)]',
  PADDING[props.padding],
  (props.variant === 'interactive' || props.variant === 'action') && [
    'transition-colors duration-state-change ease-state-change',
    'hover:border-light-primary focus-visible:outline focus-visible:outline-2 focus-visible:outline-light-secondary'
  ]
])
</script>
```

- [ ] **Step 4: UiSearchbar.vue**

对应 `searchbar-standard`、`searchbar-with-suggestions`。原型 class：`relative flex items-center w-64 bg-light-surface-container-lowest border border-light-outline-variant rounded overflow-hidden focus-within:ring-2 focus-within:ring-light-secondary`：

```vue
<template>
  <div class="relative flex items-center w-64 bg-light-surface-container-lowest border border-light-outline-variant rounded overflow-hidden focus-within:ring-2 focus-within:ring-light-secondary">
    <input
      :value="modelValue"
      type="search"
      :placeholder="placeholder"
      class="w-full bg-transparent border-0 py-2 pl-3 pr-9 font-body text-body-md text-light-on-surface placeholder:text-light-on-surface-variant focus:ring-0 focus:outline-none"
      @input="$emit('update:modelValue', $event.target.value)"
      @keydown.enter="$emit('submit', modelValue)"
    />
    <span class="absolute right-2 inline-flex items-center justify-center text-light-on-surface-variant pointer-events-none">
      <span class="material-symbols-outlined text-title-lg">search</span>
    </span>
    <ul v-if="suggestions.length && modelValue" class="absolute left-0 right-0 top-full z-20 mt-1 bg-light-surface-container-lowest border border-light-outline-variant rounded shadow-[0_4px_16px_rgba(26,28,27,0.08)] max-h-60 overflow-auto">
      <li
        v-for="s in suggestions"
        :key="s"
        class="px-3 py-2 font-body text-body-md text-light-on-surface hover:bg-light-surface-container-low cursor-pointer"
        @mousedown.prevent="$emit('select', s)"
      >
        {{ s }}
      </li>
    </ul>
  </div>
</template>

<script setup>
defineProps({
  modelValue: { type: String, default: '' },
  placeholder: { type: String, default: '搜索' },
  suggestions: { type: Array, default: () => [] }
})
defineEmits(['update:modelValue', 'submit', 'select'])
</script>
```

- [ ] **Step 5: UiTypography.vue**

对应 `typography-display`、`typography-body`、`typography-label`：

```vue
<template>
  <component :is="tag" :class="cls"><slot /></component>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  variant: {
    type: String,
    required: true,
    validator: (v) => ['display-lg', 'display-lg-mobile', 'headline-lg', 'headline-md', 'title-lg', 'title-md',
      'body-lg', 'body-md', 'label-lg', 'label-sm', 'mono-md'].includes(v)
  },
  tone: { type: String, default: 'on-surface', validator: (v) => ['on-surface', 'on-surface-variant', 'primary', 'error', 'success', 'warning', 'outline'].includes(v) },
  as: { type: String, default: '' }
})

const TAG = {
  'display-lg': 'h1', 'display-lg-mobile': 'h1', 'headline-lg': 'h2', 'headline-md': 'h3',
  'title-lg': 'h4', 'title-md': 'h5', 'body-lg': 'p', 'body-md': 'p', 'label-lg': 'span', 'label-sm': 'span', 'mono-md': 'span'
}
const FONT = {
  'display-lg': 'font-display', 'display-lg-mobile': 'font-display', 'headline-lg': 'font-headline', 'headline-md': 'font-headline',
  'title-lg': 'font-title', 'title-md': 'font-title', 'body-lg': 'font-body', 'body-md': 'font-body',
  'label-lg': 'font-label', 'label-sm': 'font-label', 'mono-md': 'font-mono tabular-nums'
}
const TONE = {
  'on-surface': 'text-light-on-surface', 'on-surface-variant': 'text-light-on-surface-variant',
  primary: 'text-light-primary', error: 'text-light-error', success: 'text-success',
  warning: 'text-warning', outline: 'text-light-outline'
}

const tag = computed(() => props.as || TAG[props.variant])
const cls = computed(() => ['m-0', `text-${props.variant}`, FONT[props.variant], TONE[props.tone]])
</script>
```

- [ ] **Step 6: 提交**

```bash
git add frontend-tenant/src/components/ui
git commit -m "feat(tenant): 新增设计系统基础组件 Badge/Button/Card/Searchbar/Typography"
```

---

## Task 5: 业务组件

**Files:**
- Create: `frontend-tenant/src/components/PageHeader.vue`
- Create: `frontend-tenant/src/components/StatCard.vue`
- Create: `frontend-tenant/src/components/FilterChips.vue`
- Create: `frontend-tenant/src/components/StatusPill.vue`
- Create: `frontend-tenant/src/components/CameraTile.vue`
- Create: `frontend-tenant/src/components/VideoPlayer.vue`
- Create: `frontend-tenant/src/components/TimelineBar.vue`
- Create: `frontend-tenant/src/components/DataTable.vue`

- [ ] **Step 1: PageHeader.vue**

原型结构：`flex flex-col md:flex-row md:items-center justify-between gap-gutter-md`，左侧标题 + 副标题，右侧操作区：

```vue
<template>
  <div class="flex flex-col md:flex-row md:items-center justify-between gap-gutter-md">
    <div class="flex flex-col gap-gutter-xs">
      <UiTypography variant="headline-lg">{{ title }}</UiTypography>
      <UiTypography v-if="subtitle" variant="body-md" tone="on-surface-variant">{{ subtitle }}</UiTypography>
    </div>
    <div class="flex flex-wrap items-center gap-gutter-sm">
      <slot name="actions" />
    </div>
  </div>
</template>

<script setup>
import UiTypography from './ui/UiTypography.vue'

defineProps({
  title: { type: String, required: true },
  subtitle: { type: String, default: '' }
})
</script>
```

- [ ] **Step 2: StatCard.vue**

原型 4 张 KPI 卡（在线摄像机 / NVR 网关健康度 / 云端存储用量 / 平均推流延迟）。`unavailable` 为 true 时显示"暂无数据"，用于 real 模式下后端无接口的 3 项：

```vue
<template>
  <UiCard class="flex flex-col gap-gutter-sm">
    <div class="flex items-center justify-between gap-gutter-sm">
      <UiTypography variant="body-md" tone="on-surface-variant">{{ label }}</UiTypography>
      <span class="material-symbols-outlined text-title-lg text-light-on-surface-variant">{{ icon }}</span>
    </div>
    <div v-if="unavailable" class="font-title text-title-lg text-light-outline">暂无数据</div>
    <div v-else class="font-display text-headline-lg text-light-on-surface tabular-nums">{{ value }}</div>
    <div class="flex items-center gap-gutter-xs">
      <span v-if="!unavailable && status" :class="['w-2 h-2 rounded-full', dotClass]" />
      <UiTypography variant="label-sm" :tone="unavailable ? 'outline' : 'on-surface-variant'">
        {{ unavailable ? '后端接口未提供' : note }}
      </UiTypography>
    </div>
  </UiCard>
</template>

<script setup>
import { computed } from 'vue'
import UiCard from './ui/UiCard.vue'
import UiTypography from './ui/UiTypography.vue'

const props = defineProps({
  label: { type: String, required: true },
  icon: { type: String, required: true },
  value: { type: String, default: '' },
  note: { type: String, default: '' },
  status: { type: String, default: '', validator: (v) => ['', 'online', 'warning', 'offline'].includes(v) },
  unavailable: { type: Boolean, default: false }
})

const dotClass = computed(() => ({
  online: 'bg-success',
  warning: 'bg-warning',
  offline: 'bg-light-error'
}[props.status] || 'bg-light-outline'))
</script>
```

- [ ] **Step 3: FilterChips.vue**

原型总览页的门店筛选胶囊 + 「仅看异常」，以及移动端设备列表的「全部 / 在线 / 异常」：

```vue
<template>
  <div class="flex items-center gap-gutter-sm overflow-x-auto">
    <button
      v-for="opt in options"
      :key="String(opt.value)"
      type="button"
      :class="[
        'inline-flex items-center gap-gutter-xs px-gutter-md py-gutter-sm rounded-full font-label text-label-lg shrink-0',
        'transition-colors duration-state-change ease-state-change',
        isActive(opt) ? 'bg-light-primary text-light-on-primary' : 'bg-light-surface-container-low text-light-on-surface-variant hover:bg-light-surface-container'
      ]"
      @click="toggle(opt)"
    >
      <span>{{ opt.label }}</span>
      <span v-if="opt.count != null" class="tabular-nums opacity-80">{{ opt.count }}</span>
    </button>
  </div>
</template>

<script setup>
const props = defineProps({
  options: { type: Array, required: true },   // [{ label, value, count? }]
  modelValue: { type: [String, Number, Array], default: null },
  multiple: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue'])

const isActive = (opt) => props.multiple
  ? (props.modelValue || []).includes(opt.value)
  : props.modelValue === opt.value

function toggle(opt) {
  if (!props.multiple) { emit('update:modelValue', opt.value); return }
  const cur = [...(props.modelValue || [])]
  const i = cur.indexOf(opt.value)
  if (i >= 0) cur.splice(i, 1); else cur.push(opt.value)
  emit('update:modelValue', cur)
}
</script>
```

- [ ] **Step 4: StatusPill.vue**

设计系统的状态语义：绿=在线、橙=高延迟警告、红=离线/严重告警。胶囊为全圆角：

```vue
<template>
  <span :class="cls">
    <span class="w-1.5 h-1.5 rounded-full" :class="dot" />
    <span class="font-label text-label-sm">{{ label }}</span>
  </span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  status: { type: String, required: true, validator: (v) => ['online', 'warning', 'offline', 'neutral'].includes(v) },
  label: { type: String, required: true }
})

const TONE = {
  online: 'bg-success-container text-on-success-container',
  warning: 'bg-warning-container text-on-warning-container',
  offline: 'bg-light-error-container text-light-on-error-container',
  neutral: 'bg-light-surface-container text-light-on-surface-variant'
}
const DOT = { online: 'bg-success', warning: 'bg-warning', offline: 'bg-light-error', neutral: 'bg-light-outline' }

const cls = computed(() => ['inline-flex items-center gap-gutter-xs px-2 py-0.5 rounded-full', TONE[props.status]])
const dot = computed(() => DOT[props.status])
</script>
```

- [ ] **Step 5: CameraTile.vue**

原型总览页的摄像机网格卡：预览框（6px 圆角）+ 名称 + 编号与延迟 + 状态 + 码流信息 + 云存进度 + 操作：

```vue
<template>
  <UiCard variant="interactive" padding="none" class="overflow-hidden flex flex-col" @click="$emit('open', channel)">
    <div class="relative aspect-video bg-light-inverse-surface rounded-t-md flex items-center justify-center overflow-hidden">
      <span v-if="!isOnline" class="material-symbols-outlined text-[32px] text-light-inverse-on-surface opacity-60">videocam_off</span>
      <span v-else class="material-symbols-outlined text-[32px] text-light-inverse-on-surface opacity-40">videocam</span>
      <div class="absolute left-2 top-2">
        <StatusPill :status="status" :label="statusLabel" />
      </div>
      <div v-if="channel.extra?.latencyMs != null" class="absolute right-2 top-2 px-1.5 py-0.5 rounded bg-light-scrim/60 text-light-inverse-on-surface font-mono text-mono-md tabular-nums">
        {{ channel.extra.latencyMs }}ms
      </div>
    </div>

    <div class="flex flex-col gap-gutter-xs p-gutter-md">
      <UiTypography variant="title-md">{{ channel.channelName }}</UiTypography>
      <UiTypography variant="mono-md" tone="on-surface-variant">{{ channel.channelCode }}</UiTypography>
      <UiTypography variant="body-md" tone="on-surface-variant">{{ streamNote }}</UiTypography>

      <div v-if="channel.extra?.storageUsedPct != null" class="flex items-center gap-gutter-sm pt-gutter-xs">
        <div class="flex-1 h-1.5 rounded-full bg-light-surface-container overflow-hidden">
          <div class="h-full rounded-full bg-light-primary" :style="{ width: channel.extra.storageUsedPct + '%' }" />
        </div>
        <UiTypography variant="label-sm" tone="on-surface-variant">云存已用 {{ channel.extra.storageUsedPct }}%</UiTypography>
      </div>

      <div class="flex items-center gap-gutter-sm pt-gutter-xs">
        <UiButton variant="ghost" icon="history" @click.stop="$emit('playback', channel)">查看回放</UiButton>
        <UiButton v-if="status === 'warning'" variant="secondary" @click.stop="$emit('switch-substream', channel)">切换子码流</UiButton>
      </div>
    </div>
  </UiCard>
</template>

<script setup>
import { computed } from 'vue'
import UiCard from './ui/UiCard.vue'
import UiButton from './ui/UiButton.vue'
import UiTypography from './ui/UiTypography.vue'
import StatusPill from './StatusPill.vue'

const props = defineProps({ channel: { type: Object, required: true } })
defineEmits(['open', 'playback', 'switch-substream'])

const isOnline = computed(() => props.channel.status === 1)

const status = computed(() => {
  if (!isOnline.value) return 'offline'
  if ((props.channel.extra?.latencyMs ?? 0) > 100) return 'warning'
  return 'online'
})
const statusLabel = computed(() => ({ online: '在线', warning: '高延迟', offline: '离线' }[status.value]))

const streamNote = computed(() => {
  const e = props.channel.extra || {}
  if (!isOnline.value) return 'NVR 网关心跳超时 · 建议检查门店路由器供电'
  if (status.value === 'warning') return `上行波动 · 丢包率 ${e.packetLossPct}%，建议切换子码流`
  return `云端循环录像中 · ${e.resolution} ${e.codec} · 码率 ${e.bitrateMbps} Mbps`
})
</script>
```

- [ ] **Step 6: VideoPlayer.vue**

原型 05 的播放区 + 协议切换（WebRTC / FLV / HLS）+ 抓拍截图。**真实播放器留待 B4/B5**：本任务只负责容器、协议切换 UI 与占位画面，`src` 为空时显示占位，不引入播放器库：

```vue
<template>
  <div class="flex flex-col gap-gutter-sm">
    <div class="relative aspect-video bg-light-inverse-surface rounded-sm overflow-hidden flex items-center justify-center">
      <video v-if="src" :src="src" class="w-full h-full object-contain" controls playsinline />
      <div v-else class="flex flex-col items-center gap-gutter-sm text-light-inverse-on-surface opacity-70">
        <span class="material-symbols-outlined text-[48px]">play_circle</span>
        <UiTypography variant="body-md" tone="on-surface-variant" class="!text-light-inverse-on-surface">
          {{ placeholderText }}
        </UiTypography>
      </div>
      <div class="absolute left-3 top-3 flex items-center gap-gutter-sm">
        <StatusPill status="online" :label="stateLabel" />
        <span class="px-2 py-0.5 rounded bg-light-scrim/60 text-light-inverse-on-surface font-mono text-mono-md tabular-nums">{{ spec }}</span>
      </div>
    </div>

    <div class="flex flex-wrap items-center justify-between gap-gutter-sm">
      <div class="flex items-center gap-gutter-xs">
        <button
          v-for="p in protocols"
          :key="p"
          type="button"
          :class="[
            'px-gutter-md py-gutter-sm rounded font-label text-label-lg transition-colors duration-state-change ease-state-change',
            modelValue === p ? 'bg-light-primary text-light-on-primary' : 'bg-light-surface-container-high text-light-on-surface'
          ]"
          @click="$emit('update:modelValue', p)"
        >
          {{ p }}
        </button>
      </div>
      <div class="flex items-center gap-gutter-sm">
        <UiButton variant="secondary" icon="photo_camera" @click="$emit('snapshot')">抓拍截图</UiButton>
        <UiButton variant="ghost" icon="history" @click="$emit('playback')">查看历史回放</UiButton>
      </div>
    </div>
  </div>
</template>

<script setup>
import UiButton from './ui/UiButton.vue'
import UiTypography from './ui/UiTypography.vue'
import StatusPill from './StatusPill.vue'

defineProps({
  src: { type: String, default: '' },
  protocols: { type: Array, default: () => ['WebRTC', 'FLV', 'HLS'] },
  modelValue: { type: String, default: 'WebRTC' },
  spec: { type: String, default: '' },
  stateLabel: { type: String, default: '推流中' },
  placeholderText: { type: String, default: '点击通道以加载实时画面' }
})
defineEmits(['update:modelValue', 'snapshot', 'playback'])
</script>
```

- [ ] **Step 7: TimelineBar.vue**

原型 06 的回放时间轴：小时刻度 + 事件标记 + 播放控制（快退 10s / 暂停 / 快进 10s / 倍速）：

```vue
<template>
  <div class="flex flex-col gap-gutter-sm">
    <div class="flex items-center gap-gutter-sm">
      <UiButton variant="ghost" icon="replay_10" icon-only aria-label="快退 10 秒" @click="$emit('seek', -10)" />
      <UiButton variant="primary" :icon="playing ? 'pause' : 'play_arrow'" icon-only :aria-label="playing ? '暂停' : '播放'" @click="$emit('toggle')" />
      <UiButton variant="ghost" icon="forward_10" icon-only aria-label="快进 10 秒" @click="$emit('seek', 10)" />
      <div class="flex items-center gap-gutter-xs ml-gutter-md">
        <UiTypography variant="label-lg" tone="on-surface-variant">倍速</UiTypography>
        <button
          v-for="r in rates"
          :key="r"
          type="button"
          :class="[
            'px-gutter-sm py-1 rounded font-label text-label-sm transition-colors duration-state-change ease-state-change',
            rate === r ? 'bg-light-primary text-light-on-primary' : 'bg-light-surface-container text-light-on-surface-variant'
          ]"
          @click="$emit('update:rate', r)"
        >
          {{ r }}
        </button>
      </div>
    </div>

    <div class="relative h-10 bg-light-surface-container-low rounded overflow-hidden">
      <div class="absolute inset-x-0 bottom-0 flex justify-between px-gutter-sm">
        <span v-for="h in hours" :key="h" class="font-mono text-mono-md text-light-on-surface-variant tabular-nums">{{ h }}</span>
      </div>
      <div class="absolute inset-y-0 left-0 bg-light-secondary-container" :style="{ width: progressPct + '%' }" />
      <div
        v-for="m in markers"
        :key="m.time + m.label"
        class="absolute top-1 flex items-center gap-gutter-xs -translate-x-1/2"
        :style="{ left: markerPct(m.time) + '%' }"
      >
        <span class="w-2 h-2 rounded-full bg-light-error" />
        <UiTypography variant="label-sm" tone="error">{{ m.label }}</UiTypography>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import UiButton from './ui/UiButton.vue'
import UiTypography from './ui/UiTypography.vue'

const props = defineProps({
  hours: { type: Array, default: () => ['08:00', '12:00', '14:20', '16:00', '18:00'] },
  markers: { type: Array, default: () => [] },   // [{ time: '14:20', label }]
  progressPct: { type: Number, default: 0 },
  playing: { type: Boolean, default: false },
  rate: { type: String, default: '1.0x' },
  rates: { type: Array, default: () => ['1.0x', '2.0x', '4.0x'] },
  rangeStart: { type: String, default: '08:00' },
  rangeEnd: { type: String, default: '18:00' }
})
defineEmits(['seek', 'toggle', 'update:rate'])

const toMin = (t) => { const [h, m] = t.split(':').map(Number); return h * 60 + m }
const markerPct = (t) => {
  const span = toMin(props.rangeEnd) - toMin(props.rangeStart)
  return Math.min(100, Math.max(0, ((toMin(t) - toMin(props.rangeStart)) / span) * 100))
}
</script>
```

- [ ] **Step 8: DataTable.vue**

封装 `el-table` + 空状态。设计系统要求空状态给出原因与下一步建议：

```vue
<template>
  <div class="bg-light-surface-container-lowest border border-light-outline-variant rounded-md overflow-hidden shadow-[0_1px_3px_rgba(26,28,27,0.04)]">
    <el-table v-loading="loading" :data="data" :row-key="rowKey" class="w-full" @row-click="$emit('row-click', $event)">
      <el-table-column v-for="col in columns" :key="col.prop" :prop="col.prop" :label="col.label" :width="col.width" :align="col.align || 'left'">
        <template #default="{ row }">
          <slot :name="col.prop" :row="row">{{ row[col.prop] }}</slot>
        </template>
      </el-table-column>
      <template #empty>
        <div class="flex flex-col items-center gap-gutter-sm py-gutter-xl">
          <span class="material-symbols-outlined text-[32px] text-light-outline">{{ emptyIcon }}</span>
          <UiTypography variant="body-md" tone="on-surface-variant">{{ emptyText }}</UiTypography>
          <UiTypography v-if="emptyHint" variant="label-sm" tone="outline">{{ emptyHint }}</UiTypography>
        </div>
      </template>
    </el-table>
  </div>
</template>

<script setup>
import UiTypography from './ui/UiTypography.vue'

defineProps({
  columns: { type: Array, required: true },   // [{ prop, label, width?, align? }]
  data: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  rowKey: { type: String, default: 'id' },
  emptyIcon: { type: String, default: 'inbox' },
  emptyText: { type: String, default: '暂无数据' },
  emptyHint: { type: String, default: '' }
})
defineEmits(['row-click'])
</script>
```

- [ ] **Step 9: 提交**

```bash
git add frontend-tenant/src/components
git commit -m "feat(tenant): 新增业务组件 StatCard/FilterChips/StatusPill/CameraTile/VideoPlayer/TimelineBar/DataTable"
```

---

## Task 6: 布局与路由

**Files:**
- Create: `frontend-tenant/src/layouts/TenantLayout.vue`
- Create: `frontend-tenant/src/layouts/AuthLayout.vue`
- Modify: `frontend-tenant/src/router/index.js`
- Delete: `frontend-tenant/src/views/Account.vue`
- Modify: `frontend-tenant/index.html`

- [ ] **Step 1: TenantLayout.vue**

原型侧栏：`w-full lg:w-56 shrink-0 lg:min-h-[1024px] bg-light-surface-container-lowest border-b lg:border-b-0 lg:border-r border-light-outline-variant flex flex-col justify-between p-gutter-lg gap-gutter-xl`。`w-56` = 224px，与设计系统的 224px 固定侧栏一致。6 个导航项，激活态 `bg-light-surface-variant text-light-primary`。窄屏侧栏收成抽屉：

```vue
<template>
  <div class="min-h-screen flex flex-col lg:flex-row bg-light-surface">
    <!-- 窄屏顶栏 -->
    <div class="flex lg:hidden items-center justify-between p-gutter-md bg-light-surface-container-lowest border-b border-light-outline-variant">
      <button type="button" class="p-gutter-xs rounded hover:bg-light-surface-container-low" aria-label="打开导航" @click="drawerOpen = true">
        <span class="material-symbols-outlined text-title-lg text-light-on-surface">menu</span>
      </button>
      <span class="font-title text-title-lg text-light-on-surface">vSaaS</span>
      <span class="w-6" />
    </div>

    <!-- 侧栏 -->
    <aside
      :class="[
        'w-56 shrink-0 bg-light-surface-container-lowest border-r border-light-outline-variant flex flex-col justify-between p-gutter-lg gap-gutter-xl',
        'fixed inset-y-0 left-0 z-30 transition-transform duration-surface-enter ease-surface-enter lg:static lg:translate-x-0',
        drawerOpen ? 'translate-x-0' : '-translate-x-full'
      ]"
    >
      <div class="flex flex-col gap-gutter-xl">
        <div class="flex items-center gap-gutter-sm px-gutter-sm">
          <div class="w-8 h-8 rounded bg-light-primary text-light-on-primary flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-title-lg">nest_cam_wired_stand</span>
          </div>
          <div class="flex flex-col">
            <span class="font-title text-title-lg text-light-on-surface leading-none">vSaaS</span>
            <span class="font-label text-label-sm text-light-on-surface-variant">连锁门店视频云</span>
          </div>
        </div>

        <nav class="flex flex-col gap-gutter-xs">
          <RouterLink
            v-for="item in navItems"
            :key="item.to"
            :to="item.to"
            :class="[
              'flex items-center gap-gutter-sm px-gutter-md py-gutter-sm rounded font-label text-label-lg',
              'transition-colors duration-state-change ease-state-change',
              isActive(item) ? 'bg-light-surface-variant text-light-primary' : 'text-light-on-surface-variant hover:bg-light-surface-container-low'
            ]"
            @click="drawerOpen = false"
          >
            <span class="material-symbols-outlined text-title-lg">{{ item.icon }}</span>
            <span>{{ item.label }}</span>
            <UiBadge v-if="item.badge" :count="item.badge" class="ml-auto" />
          </RouterLink>
        </nav>
      </div>

      <div class="flex items-center gap-gutter-sm pt-gutter-lg border-t border-light-outline-variant px-gutter-xs">
        <div class="w-8 h-8 rounded-full bg-light-surface-container text-light-on-surface flex items-center justify-center shrink-0 font-label text-label-lg">
          {{ profile.initial }}
        </div>
        <div class="flex flex-col min-w-0">
          <span class="font-title text-title-md text-light-on-surface truncate">{{ profile.displayName }}</span>
          <span class="font-label text-label-sm text-light-on-surface-variant truncate">{{ profile.roleLabel }}</span>
        </div>
      </div>
    </aside>

    <div v-if="drawerOpen" class="fixed inset-0 z-20 bg-light-scrim/40 lg:hidden" @click="drawerOpen = false" />

    <main class="flex-1 min-w-0 p-page-margin flex flex-col gap-gutter-lg">
      <RouterView />
    </main>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute } from 'vue-router'
import UiBadge from '../components/ui/UiBadge.vue'
import { profile } from '../mock/auth.js'
import { alarmSummary } from '../mock/alarms.js'

const route = useRoute()
const drawerOpen = ref(false)

const navItems = [
  { to: '/home', label: '设备与监控', icon: 'grid_view', match: ['/home', '/devices', '/live'] },
  { to: '/playback', label: '录像回放', icon: 'history', match: ['/playback'] },
  { to: '/alarms', label: '异常告警', icon: 'notifications_active', match: ['/alarms'], badge: alarmSummary.pending },
  { to: '/billing', label: '云存与配额', icon: 'cloud_done', match: ['/billing'] },
  { to: '/stores', label: '门店管理', icon: 'storefront', match: ['/stores'] },
  { to: '/settings', label: '系统设置', icon: 'settings', match: ['/settings'] }
]

const isActive = (item) => item.match.some((p) => route.path.startsWith(p))
</script>
```

**注意**：`profile` 与 `alarmSummary` 暂从 mock 静态导入（侧栏是纯展示）。B4/B5 补齐后端后改为从 `api/index.js` 拉取。

- [ ] **Step 2: AuthLayout.vue**

原型 01/02/03 的左品牌右表单布局：

```vue
<template>
  <div class="min-h-screen flex flex-col lg:flex-row bg-light-surface">
    <section class="lg:w-[44%] bg-light-surface-container-lowest border-b lg:border-b-0 lg:border-r border-light-outline-variant p-gutter-xl flex flex-col justify-between gap-gutter-xl">
      <div class="flex items-center gap-gutter-sm">
        <div class="w-8 h-8 rounded bg-light-primary text-light-on-primary flex items-center justify-center shrink-0">
          <span class="material-symbols-outlined text-title-lg">nest_cam_wired_stand</span>
        </div>
        <div class="flex flex-col">
          <span class="font-title text-title-lg text-light-on-surface leading-none">vSaaS</span>
          <span class="font-label text-label-sm text-light-on-surface-variant">连锁门店视频监控云平台</span>
        </div>
      </div>

      <div class="flex flex-col gap-gutter-lg">
        <UiTypography variant="display-lg-mobile" as="h1">让每一家门店的画面与告警触手可及</UiTypography>
        <UiTypography variant="body-lg" tone="on-surface-variant">
          基于 GB28181 与 SRS 低延迟流媒体架构，提供多租户设备集中管控、MinIO 云端录像回放与实时异常告警推送。
        </UiTypography>
        <div class="flex items-center gap-gutter-xl">
          <div class="flex flex-col">
            <span class="font-display text-headline-lg text-light-on-surface tabular-nums">&lt; 50 ms</span>
            <span class="font-label text-label-sm text-light-on-surface-variant">WebRTC 实时预览延迟</span>
          </div>
          <div class="flex flex-col">
            <span class="font-display text-headline-lg text-light-on-surface tabular-nums">99.95%</span>
            <span class="font-label text-label-sm text-light-on-surface-variant">云端录像切片高可用</span>
          </div>
        </div>
      </div>

      <UiTypography variant="label-sm" tone="outline">
        vSaaS Commercial Edition · 支持国标 GB28181 / ONVIF / RTSP
      </UiTypography>
    </section>

    <section class="flex-1 p-page-margin lg:p-gutter-xl flex items-center justify-center">
      <div class="w-full max-w-md flex flex-col gap-gutter-lg">
        <RouterView />
      </div>
    </section>
  </div>
</template>

<script setup>
import UiTypography from '../components/ui/UiTypography.vue'
</script>
```

- [ ] **Step 3: 改 router/index.js**

```js
import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    component: () => import('../layouts/AuthLayout.vue'),
    meta: { public: true },
    children: [
      { path: '', name: 'Login', component: () => import('../views/Login.vue'), meta: { title: '登录' } }
    ]
  },
  {
    path: '/register',
    component: () => import('../layouts/AuthLayout.vue'),
    meta: { public: true },
    children: [
      { path: '', name: 'Register', component: () => import('../views/Register.vue'), meta: { title: '企业注册' } }
    ]
  },
  {
    path: '/forgot-password',
    component: () => import('../layouts/AuthLayout.vue'),
    meta: { public: true },
    children: [
      { path: '', name: 'ForgotPassword', component: () => import('../views/ForgotPassword.vue'), meta: { title: '重置密码' } }
    ]
  },
  {
    path: '/',
    component: () => import('../layouts/TenantLayout.vue'),
    redirect: '/home',
    children: [
      { path: 'home', name: 'Home', component: () => import('../views/Home.vue'), meta: { title: '设备与监控总览' } },
      { path: 'devices', name: 'Devices', component: () => import('../views/Devices.vue'), meta: { title: '我的设备' } },
      { path: 'live/:channelId', name: 'Live', component: () => import('../views/Live.vue'), meta: { title: '实时预览' } },
      { path: 'playback', name: 'Playback', component: () => import('../views/Playback.vue'), meta: { title: '录像回放' } },
      { path: 'alarms', name: 'Alarms', component: () => import('../views/Alarms.vue'), meta: { title: '异常告警' } },
      { path: 'billing', name: 'Billing', component: () => import('../views/Billing.vue'), meta: { title: '云存与配额' } },
      { path: 'stores', name: 'Stores', component: () => import('../views/Stores.vue'), meta: { title: '门店与团队权限' } },
      { path: 'settings', name: 'Settings', component: () => import('../views/Settings.vue'), meta: { title: '系统设置与安全' } },
      { path: 'account', redirect: '/settings' }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/home' }
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach((to, _from, next) => {
  if (!to.meta.public && !localStorage.getItem('token')) next('/login')
  else next()
})

export default router
```

`meta.public` 必须挂在**父路由**上 —— `beforeEach` 读的是 `to.meta`，而 `to.meta` 会合并匹配到的所有路由记录的 meta，因此父路由标注后子路由同样生效。

- [ ] **Step 4: 删除 Account.vue**

Run: `git rm frontend-tenant/src/views/Account.vue`

`/account` 由 Step 3 的 redirect 兼容，旧书签不会 404。

- [ ] **Step 5: 改 index.html**

```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>VSaaS 监控中心</title>
  <meta name="description" content="vSaaS 连锁门店视频云 · 租户监控中心" />
</head>
<body>
  <div id="app"></div>
  <script type="module" src="/src/main.js"></script>
</body>
</html>
```

- [ ] **Step 6: 提交**

```bash
git add frontend-tenant/src/layouts frontend-tenant/src/router frontend-tenant/index.html
git commit -m "feat(tenant): 新增租户与认证布局，路由改为 11 个页面"
```

---

## Task 7: 认证三页（Login / Register / ForgotPassword）

**Files:**
- Create: `frontend-tenant/src/views/Login.vue`
- Create: `frontend-tenant/src/views/Register.vue`
- Create: `frontend-tenant/src/views/ForgotPassword.vue`

- [ ] **Step 1: Login.vue**

对照 `docs/design/prototypes/tenant/01-login.html`。登录成功后需写入 `localStorage`：`token`、`refreshToken`、`tenantId`、`userId`、`username`（`request.js` 的请求拦截器读这四个键）：

```vue
<template>
  <div class="flex flex-col gap-gutter-lg">
    <div class="flex flex-col gap-gutter-xs">
      <UiTypography variant="headline-lg" as="h2">登录工作台</UiTypography>
      <UiTypography variant="body-md" tone="on-surface-variant">输入租户账号与密码以进入视频监控管理后台</UiTypography>
    </div>

    <form class="flex flex-col gap-gutter-md" @submit.prevent="submit">
      <label class="flex flex-col gap-gutter-xs">
        <span class="font-label text-label-lg text-light-on-surface">租户企业编码（可选）</span>
        <el-input v-model="form.tenantCode" placeholder="例如 TENANT-1042" autocomplete="organization" />
      </label>

      <label class="flex flex-col gap-gutter-xs">
        <span class="font-label text-label-lg text-light-on-surface">账号或手机号</span>
        <el-input v-model="form.username" placeholder="请输入账号或手机号" autocomplete="username" />
      </label>

      <label class="flex flex-col gap-gutter-xs">
        <span class="font-label text-label-lg text-light-on-surface">登录密码</span>
        <el-input v-model="form.password" type="password" show-password placeholder="请输入登录密码" autocomplete="current-password" />
      </label>

      <div class="flex items-center justify-between">
        <el-checkbox v-model="form.remember">7 天内保持登录</el-checkbox>
        <RouterLink to="/forgot-password" class="font-label text-label-lg text-light-primary hover:underline">忘记密码？</RouterLink>
      </div>

      <UiButton type="submit" block :loading="loading" icon="login">登录管理控制台</UiButton>
    </form>

    <div class="flex flex-col gap-gutter-sm">
      <UiTypography variant="label-sm" tone="outline">其他登录方式</UiTypography>
      <div class="flex items-center gap-gutter-sm">
        <UiButton variant="ghost" icon="qr_code_2" disabled>微信扫码</UiButton>
        <UiButton variant="ghost" icon="corporate_fare" disabled>企业 SSO</UiButton>
      </div>
      <UiTypography variant="body-md" tone="on-surface-variant">
        还没有企业工作区？
        <RouterLink to="/register" class="text-light-primary hover:underline">免费注册并订阅开通</RouterLink>
      </UiTypography>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import UiTypography from '../components/ui/UiTypography.vue'
import UiButton from '../components/ui/UiButton.vue'
import { login, isMock } from '../api'

const router = useRouter()
const loading = ref(false)
const form = reactive({ tenantCode: '', username: '', password: '', remember: true })

async function submit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请填写账号与密码')
    return
  }
  loading.value = true
  try {
    const res = await login({
      tenantCode: form.tenantCode || undefined,
      username: form.username,
      password: form.password
    })
    const d = res.data || {}
    localStorage.setItem('token', d.accessToken || d.token || '')
    if (d.refreshToken) localStorage.setItem('refreshToken', d.refreshToken)
    localStorage.setItem('tenantId', String(d.tenantId ?? ''))
    localStorage.setItem('userId', String(d.userId ?? ''))
    localStorage.setItem('username', d.username || form.username)
    router.push('/home')
  } catch (e) {
    ElMessage.error(e?.msg || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>
```

「微信扫码」「企业 SSO」后端无接口，置 `disabled` 并保留视觉。

- [ ] **Step 2: Register.vue**

对照 `docs/design/prototypes/tenant/02-register-subscribe.html`。三步向导：注册企业账号 → 选择订阅套餐 → 支付与初始化。`register` 与 `sendSmsCode` 后端无接口，走 `api/index.js` 的 `mockOnly` 通道，real 模式下会 reject 并提示：

```vue
<template>
  <div class="flex flex-col gap-gutter-lg">
    <!-- 步骤指示 -->
    <ol class="flex items-center gap-gutter-sm">
      <li v-for="(s, i) in steps" :key="s" class="flex items-center gap-gutter-sm">
        <span :class="['w-6 h-6 rounded-full flex items-center justify-center font-label text-label-sm tabular-nums',
          step > i ? 'bg-light-primary text-light-on-primary' : 'bg-light-surface-container text-light-on-surface-variant']">{{ i + 1 }}</span>
        <span class="font-label text-label-lg" :class="step > i ? 'text-light-on-surface' : 'text-light-on-surface-variant'">{{ s }}</span>
        <span v-if="i < steps.length - 1" class="w-6 h-px bg-light-outline-variant" />
      </li>
    </ol>

    <!-- 第 1 步 -->
    <template v-if="step === 1">
      <div class="flex flex-col gap-gutter-xs">
        <UiTypography variant="headline-lg" as="h2">创建您的企业视频云工作区</UiTypography>
        <UiTypography variant="body-md" tone="on-surface-variant">
          无需等待人工审核，注册后即可分配独立租户编码并接入门店摄像机。
        </UiTypography>
      </div>

      <div class="flex flex-col gap-gutter-md">
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">企业 / 连锁品牌名称</span>
          <el-input v-model="form.companyName" placeholder="例如 青柠鲜茶连锁集团" />
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">管理员手机号</span>
          <el-input v-model="form.phone" placeholder="请输入手机号" />
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">短信验证码</span>
          <div class="flex items-center gap-gutter-sm">
            <el-input v-model="form.smsCode" placeholder="6 位验证码" class="flex-1" />
            <UiButton variant="secondary" :disabled="cooldown > 0" :loading="sending" @click="sendCode">
              {{ cooldown > 0 ? `${cooldown}s 后重发` : '获取验证码' }}
            </UiButton>
          </div>
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">设置登录密码</span>
          <el-input v-model="form.password" type="password" show-password placeholder="至少 10 位，同时包含字母和数字" />
          <UiTypography variant="label-sm" tone="outline">后端要求 10-72 位，同时包含字母和数字</UiTypography>
        </label>
      </div>

      <UiCard class="flex flex-col gap-gutter-xs">
        <UiTypography variant="title-md">自动预分配资源</UiTypography>
        <ul class="flex flex-col gap-gutter-xs pl-4 list-disc">
          <li class="font-body text-body-md text-light-on-surface-variant">专属租户编码：<span class="font-mono text-mono-md">{{ preview.tenantCode }}</span></li>
          <li class="font-body text-body-md text-light-on-surface-variant">独立 MinIO 云端录像存储桶</li>
          <li class="font-body text-body-md text-light-on-surface-variant">GB28181 信令域与接入鉴权密钥</li>
          <li class="font-body text-body-md text-light-on-surface-variant">Web 控制台 + 微信小程序双端权限</li>
        </ul>
        <UiTypography variant="label-sm" tone="outline">新企业首次注册支持 7 天免费体验 8 路通道</UiTypography>
      </UiCard>

      <UiButton block icon="arrow_forward" @click="goStep2">下一步：选择订阅套餐</UiButton>
    </template>

    <!-- 第 2 步 -->
    <template v-else-if="step === 2">
      <div class="flex flex-col gap-gutter-xs">
        <UiTypography variant="headline-lg" as="h2">选择适合门店规模的订阅套餐</UiTypography>
        <UiTypography variant="body-md" tone="on-surface-variant">支持按摄像机路数弹性增减，开通后随时可在控制台升级。</UiTypography>
      </div>

      <div class="flex items-center gap-gutter-sm">
        <UiTypography variant="label-lg" tone="on-surface-variant">接入路数：</UiTypography>
        <UiButton variant="ghost" icon="remove" icon-only aria-label="减少路数" @click="channels = Math.max(1, channels - 1)" />
        <span class="font-mono text-mono-md tabular-nums w-12 text-center">{{ channels }}</span>
        <UiButton variant="ghost" icon="add" icon-only aria-label="增加路数" @click="channels += 1" />
        <span class="font-label text-label-sm text-light-on-surface-variant">路</span>
      </div>

      <div class="flex flex-col gap-gutter-sm">
        <UiCard
          v-for="p in plans"
          :key="p.key"
          variant="interactive"
          :class="selected === p.key ? '!border-light-primary ring-1 ring-light-primary' : ''"
          @click="selected = p.key"
        >
          <div class="flex items-start justify-between gap-gutter-md">
            <div class="flex flex-col gap-gutter-xs">
              <div class="flex items-center gap-gutter-sm">
                <UiTypography variant="title-md">{{ p.name }}</UiTypography>
                <UiBadge v-if="p.recommended" tone="primary">推荐</UiBadge>
              </div>
              <UiTypography variant="body-md" tone="on-surface-variant">{{ p.features }}</UiTypography>
            </div>
            <div class="flex flex-col items-end shrink-0">
              <span class="font-display text-headline-md text-light-on-surface tabular-nums">¥{{ p.price }}</span>
              <span class="font-label text-label-sm text-light-on-surface-variant">{{ p.unit }}</span>
            </div>
          </div>
        </UiCard>
      </div>

      <UiCard class="flex items-center justify-between">
        <UiTypography variant="body-md" tone="on-surface-variant">首月预估费用：</UiTypography>
        <span class="font-display text-headline-md text-light-on-surface tabular-nums">¥{{ estimate }} / 月</span>
      </UiCard>

      <div class="flex items-center gap-gutter-sm">
        <UiButton variant="ghost" icon="arrow_back" @click="step = 1">上一步</UiButton>
        <UiButton block icon="arrow_forward" @click="step = 3">下一步：确认支付</UiButton>
      </div>
    </template>

    <!-- 第 3 步 -->
    <template v-else>
      <div class="flex flex-col gap-gutter-xs">
        <UiTypography variant="headline-lg" as="h2">确认订单并开通工作区</UiTypography>
        <UiTypography variant="body-md" tone="on-surface-variant">支付完成后系统将秒级自动创建企业工作区并下发接入密钥。</UiTypography>
      </div>

      <UiCard class="flex flex-col gap-gutter-sm">
        <UiTypography variant="title-md">订阅订单摘要</UiTypography>
        <dl class="flex flex-col gap-gutter-xs">
          <div class="flex justify-between"><dt class="font-body text-body-md text-light-on-surface-variant">企业名称</dt><dd class="font-body text-body-md">{{ form.companyName }}</dd></div>
          <div class="flex justify-between"><dt class="font-body text-body-md text-light-on-surface-variant">租户编码</dt><dd class="font-mono text-mono-md">{{ preview.tenantCode }}</dd></div>
          <div class="flex justify-between"><dt class="font-body text-body-md text-light-on-surface-variant">接入路数</dt><dd class="font-mono text-mono-md tabular-nums">{{ channels }} 路</dd></div>
          <div class="flex justify-between"><dt class="font-body text-body-md text-light-on-surface-variant">首月预估费用</dt><dd class="font-mono text-mono-md tabular-nums">¥{{ estimate }}</dd></div>
        </dl>
      </UiCard>

      <UiButton block icon="check_circle" :loading="submitting" @click="submit">确认支付并开通</UiButton>
      <UiButton variant="ghost" icon="arrow_back" @click="step = 2">上一步</UiButton>
    </template>

    <UiTypography variant="body-md" tone="on-surface-variant">
      已有租户账号？<RouterLink to="/login" class="text-light-primary hover:underline">直接登录</RouterLink>
    </UiTypography>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import UiTypography from '../components/ui/UiTypography.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiBadge from '../components/ui/UiBadge.vue'
import { register, sendSmsCode, getRegisterPlans } from '../api'
import { registerPreview } from '../mock/settings.js'

const router = useRouter()
const steps = ['注册企业账号', '选择订阅套餐', '支付与初始化']
const step = ref(1)
const form = reactive({ companyName: '', phone: '', smsCode: '', password: '' })
const channels = ref(registerPreview.channels)
const selected = ref('pro')
const plans = ref([])
const preview = registerPreview
const sending = ref(false)
const submitting = ref(false)
const cooldown = ref(0)
let timer = null

const selectedPlan = computed(() => plans.value.find((p) => p.key === selected.value))
const estimate = computed(() => (selectedPlan.value ? selectedPlan.value.price * channels.value : 0))

getRegisterPlans().then((r) => { plans.value = r.data || [] }).catch(() => { plans.value = [] })

function goStep2() {
  if (!form.companyName || !form.phone || !form.smsCode || !form.password) {
    ElMessage.warning('请填写完整的企业名称、手机号、验证码与密码')
    return
  }
  step.value = 2
}

async function sendCode() {
  if (!form.phone) { ElMessage.warning('请先填写管理员手机号'); return }
  sending.value = true
  try {
    await sendSmsCode(form.phone)
    ElMessage.success(`验证码已发送至 ${form.phone}`)
    cooldown.value = 60
    timer = setInterval(() => { cooldown.value -= 1; if (cooldown.value <= 0) clearInterval(timer) }, 1000)
  } catch (e) {
    ElMessage.error(e?.msg || '发送失败')
  } finally {
    sending.value = false
  }
}

async function submit() {
  submitting.value = true
  try {
    await register({ ...form, channels: channels.value, plan: selected.value })
    ElMessage.success('工作区已开通，请登录')
    router.push('/login')
  } catch (e) {
    ElMessage.error(e?.msg || '开通失败')
  } finally {
    submitting.value = false
  }
}

onUnmounted(() => { if (timer) clearInterval(timer) })
</script>
```

- [ ] **Step 3: ForgotPassword.vue**

对照 `docs/design/prototypes/tenant/03-forgot-password.html`。成功态显示「操作成功」：

```vue
<template>
  <div class="flex flex-col gap-gutter-lg">
    <RouterLink to="/login" class="inline-flex items-center gap-gutter-xs font-label text-label-lg text-light-primary hover:underline">
      <span class="material-symbols-outlined text-title-lg">arrow_back</span>返回登录
    </RouterLink>

    <template v-if="!done">
      <div class="flex flex-col gap-gutter-xs">
        <UiTypography variant="headline-lg" as="h2">重置登录密码</UiTypography>
        <UiTypography variant="body-md" tone="on-surface-variant">
          通过绑定手机号验证身份后，即可设置新密码并恢复控制台访问。
        </UiTypography>
      </div>

      <div class="flex flex-col gap-gutter-md">
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">企业租户编码</span>
          <el-input v-model="form.tenantCode" placeholder="例如 TENANT-1042" />
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">绑定手机号</span>
          <el-input v-model="form.phone" placeholder="请输入绑定手机号" />
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">短信验证码</span>
          <div class="flex items-center gap-gutter-sm">
            <el-input v-model="form.smsCode" placeholder="6 位验证码" class="flex-1" />
            <UiButton variant="secondary" :disabled="cooldown > 0" :loading="sending" @click="sendCode">
              {{ cooldown > 0 ? `${cooldown}s 后重发` : '发送验证码' }}
            </UiButton>
          </div>
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">设置新密码（10 位以上含字母与数字）</span>
          <el-input v-model="form.newPassword" type="password" show-password />
        </label>
      </div>

      <UiButton block icon="lock_reset" :loading="submitting" @click="submit">确认重置并重新登录</UiButton>
    </template>

    <template v-else>
      <div class="flex flex-col items-center gap-gutter-md py-gutter-xl">
        <span class="material-symbols-outlined text-[48px] text-success">check_circle</span>
        <UiTypography variant="headline-md">操作成功</UiTypography>
        <UiTypography variant="body-md" tone="on-surface-variant">密码已重置，正在返回登录页...</UiTypography>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, reactive, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import UiTypography from '../components/ui/UiTypography.vue'
import UiButton from '../components/ui/UiButton.vue'
import { sendSmsCode, resetPassword } from '../api'

const router = useRouter()
const form = reactive({ tenantCode: '', phone: '', smsCode: '', newPassword: '' })
const sending = ref(false)
const submitting = ref(false)
const cooldown = ref(0)
const done = ref(false)
let timer = null

async function sendCode() {
  if (!form.phone) { ElMessage.warning('请先填写绑定手机号'); return }
  sending.value = true
  try {
    await sendSmsCode(form.phone)
    ElMessage.success(`验证码已发送至 ${form.phone}`)
    cooldown.value = 60
    timer = setInterval(() => { cooldown.value -= 1; if (cooldown.value <= 0) clearInterval(timer) }, 1000)
  } catch (e) {
    ElMessage.error(e?.msg || '发送失败')
  } finally {
    sending.value = false
  }
}

async function submit() {
  if (!form.tenantCode || !form.phone || !form.smsCode || !form.newPassword) {
    ElMessage.warning('请填写完整信息')
    return
  }
  submitting.value = true
  try {
    await resetPassword({ ...form })
    done.value = true
    setTimeout(() => router.push('/login'), 1500)
  } catch (e) {
    ElMessage.error(e?.msg || '重置失败')
  } finally {
    submitting.value = false
  }
}

onUnmounted(() => { if (timer) clearInterval(timer) })
</script>
```

- [ ] **Step 4: 验证三页可渲染**

Run: `cd frontend-tenant && npx vite build 2>&1 | tail -20`

Expected: 此时仍会因 `Home.vue` 等缺失而失败，但不得出现 `Login.vue` / `Register.vue` / `ForgotPassword.vue` / `AuthLayout.vue` 自身的解析或语法错误。

- [ ] **Step 5: 提交**

```bash
git add frontend-tenant/src/views/Login.vue frontend-tenant/src/views/Register.vue frontend-tenant/src/views/ForgotPassword.vue
git commit -m "feat(tenant): 实现登录、企业注册与找回密码页面"
```

---

## Task 8: 设备与监控（Home / Devices / Live）

**Files:**
- Create: `frontend-tenant/src/views/Home.vue`
- Create: `frontend-tenant/src/views/Devices.vue`
- Create: `frontend-tenant/src/views/Live.vue`

- [ ] **Step 1: Home.vue**

对照 `docs/design/prototypes/tenant/04-device-overview.html`。结构：PageHeader（标题 + 副标题 + 搜索框 + 「刷新流状态」+「接入摄像机」）→ 4 张 StatCard → 门店筛选胶囊 + 宫格切换（单路 / 4 宫格 / 6 宫格）→ CameraTile 网格。

4 张 KPI 中只有「在线摄像机」有真实接口（`getOnlineStats`）；其余 3 张调 `getNvrHealth` / `getStorageUsage` / `getStreamLatency`，real 模式下这些会 reject，此时 `unavailable = true`：

```vue
<template>
  <div class="flex flex-col gap-gutter-lg">
    <PageHeader title="设备与监控总览" :subtitle="subtitle">
      <template #actions>
        <UiSearchbar v-model="keyword" placeholder="搜索通道名称或编号" />
        <UiButton variant="secondary" icon="refresh" :loading="refreshing" @click="reload">刷新流状态</UiButton>
        <UiButton icon="add_circle" @click="router.push('/devices')">接入摄像机</UiButton>
      </template>
    </PageHeader>

    <div class="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-gutter-md">
      <StatCard
        label="在线摄像机" icon="videocam"
        :value="`${stats.online} / ${stats.total}`"
        :note="`在线率 ${onlinePct}%`"
        :status="onlinePct >= 95 ? 'online' : 'warning'"
        :unavailable="false"
      />
      <StatCard
        label="NVR 网关健康度" icon="router"
        :value="nvr ? `${nvr.healthy} / ${nvr.total}` : ''"
        :note="nvr?.allHealthy ? '全部心跳正常' : '存在心跳异常'"
        :status="nvr?.allHealthy ? 'online' : 'warning'"
        :unavailable="!nvr"
      />
      <StatCard
        label="云端存储用量" icon="cloud_queue"
        :value="storage ? `${storage.usedTb} TB` : ''"
        :note="storage ? `配额 ${storage.quotaTb} TB · 余 ${storage.remainDays} 天` : ''"
        status="online"
        :unavailable="!storage"
      />
      <StatCard
        label="平均推流延迟" icon="speed"
        :value="latency ? `${latency.avgMs} ms` : ''"
        :note="latency?.transport || ''"
        :status="(latency?.avgMs ?? 0) > 100 ? 'warning' : 'online'"
        :unavailable="!latency"
      />
    </div>

    <div class="flex flex-wrap items-center justify-between gap-gutter-md">
      <FilterChips v-model="orgFilter" :options="orgOptions" />
      <div class="flex items-center gap-gutter-xs">
        <button
          v-for="g in grids"
          :key="g.value"
          type="button"
          :class="['px-gutter-md py-gutter-sm rounded font-label text-label-lg transition-colors duration-state-change ease-state-change',
            grid === g.value ? 'bg-light-primary text-light-on-primary' : 'bg-light-surface-container-high text-light-on-surface']"
          @click="grid = g.value"
        >
          {{ g.label }}
        </button>
      </div>
    </div>

    <div v-if="loading" class="grid gap-gutter-md" :class="gridClass">
      <UiCard v-for="i in 6" :key="i" class="h-64 animate-pulse" />
    </div>
    <div v-else-if="!filtered.length" class="flex flex-col items-center gap-gutter-sm py-gutter-xl">
      <span class="material-symbols-outlined text-[32px] text-light-outline">videocam_off</span>
      <UiTypography variant="body-md" tone="on-surface-variant">没有匹配的摄像机通道</UiTypography>
      <UiTypography variant="label-sm" tone="outline">尝试清除搜索词或切换门店筛选</UiTypography>
    </div>
    <div v-else class="grid gap-gutter-md" :class="gridClass">
      <CameraTile
        v-for="ch in filtered"
        :key="ch.id"
        :channel="ch"
        @open="router.push(`/live/${ch.id}`)"
        @playback="router.push({ path: '/playback', query: { channelId: ch.id } })"
        @switch-substream="onSwitchSubstream"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageHeader from '../components/PageHeader.vue'
import StatCard from '../components/StatCard.vue'
import FilterChips from '../components/FilterChips.vue'
import CameraTile from '../components/CameraTile.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiSearchbar from '../components/ui/UiSearchbar.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import {
  getOnlineStats, getChannelList, getOrgList,
  getNvrHealth, getStorageUsage, getStreamLatency
} from '../api'

const router = useRouter()
const loading = ref(true)
const refreshing = ref(false)
const keyword = ref('')
const orgFilter = ref('all')
const grid = ref(4)
const grids = [{ label: '单路', value: 1 }, { label: '4 宫格', value: 4 }, { label: '6 宫格', value: 6 }]

const stats = ref({ total: 0, online: 0, offline: 0 })
const nvr = ref(null)
const storage = ref(null)
const latency = ref(null)
const channels = ref([])
const orgs = ref([])
const lastSync = ref('')

const subtitle = computed(() =>
  `共接入 ${orgs.value.length} 家门店 · ${stats.value.total} 路摄像机，最近心跳同步 ${lastSync.value || '—'}`)

const onlinePct = computed(() =>
  stats.value.total ? ((stats.value.online / stats.value.total) * 100).toFixed(1) : '0.0')

const orgOptions = computed(() => [
  { label: '全部门店', value: 'all', count: channels.value.length },
  ...orgs.value.map((o) => ({
    label: o.orgName,
    value: o.id,
    count: channels.value.filter((c) => c.extra?.orgId === o.id).length
  })),
  { label: '仅看异常', value: 'abnormal', count: channels.value.filter(isAbnormal).length }
])

const filtered = computed(() => channels.value.filter((c) => {
  if (orgFilter.value === 'abnormal' && !isAbnormal(c)) return false
  if (orgFilter.value !== 'all' && orgFilter.value !== 'abnormal' && c.extra?.orgId !== orgFilter.value) return false
  if (keyword.value) {
    const k = keyword.value.toLowerCase()
    if (!c.channelName.toLowerCase().includes(k) && !c.channelCode.toLowerCase().includes(k)) return false
  }
  return true
}))

const gridClass = computed(() => ({
  1: 'grid-cols-1',
  4: 'grid-cols-1 sm:grid-cols-2 xl:grid-cols-4',
  6: 'grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6'
}[grid.value]))

function isAbnormal(c) {
  return c.status !== 1 || (c.extra?.latencyMs ?? 0) > 100
}

/** 后端无接口的能力：失败即置 null，StatCard 显示"暂无数据" */
async function tryLoad(fn, target) {
  try { const r = await fn(); target.value = r.data ?? null } catch { target.value = null }
}

async function load() {
  loading.value = true
  try {
    const [s, c, o] = await Promise.all([getOnlineStats(), getChannelList({ page: 1, size: 100 }), getOrgList()])
    stats.value = s.data || { total: 0, online: 0, offline: 0 }
    channels.value = c.data?.records || []
    orgs.value = o.data || []
    await Promise.all([
      tryLoad(getNvrHealth, nvr),
      tryLoad(getStorageUsage, storage),
      tryLoad(getStreamLatency, latency)
    ])
    lastSync.value = new Date().toTimeString().slice(0, 8)
  } catch (e) {
    ElMessage.error(e?.msg || '加载失败')
  } finally {
    loading.value = false
  }
}

async function reload() {
  refreshing.value = true
  await load()
  refreshing.value = false
  ElMessage.success('流状态已刷新')
}

function onSwitchSubstream(ch) {
  ElMessage.info(`已请求切换 ${ch.channelCode} 至子码流`)
}

onMounted(load)
</script>
```

- [ ] **Step 2: Devices.vue**

**无对应原型**，参照 `docs/design/prototypes/mobile/02-device-list.html` 的筛选胶囊 + 状态行，改写为桌面表格。列：通道名称 / 编号 / 所属门店 / 状态 / 延迟 / 接入协议 / 操作：

```vue
<template>
  <div class="flex flex-col gap-gutter-lg">
    <PageHeader title="我的设备" :subtitle="`门店设备 (${total})`">
      <template #actions>
        <UiSearchbar v-model="keyword" placeholder="搜索设备名称或编号" />
        <UiButton icon="add" @click="dialogOpen = true">接入</UiButton>
      </template>
    </PageHeader>

    <FilterChips v-model="statusFilter" :options="statusOptions" />

    <DataTable
      :columns="columns"
      :data="filtered"
      :loading="loading"
      empty-icon="videocam_off"
      empty-text="没有匹配的设备通道"
      empty-hint="尝试清除搜索词或切换状态筛选"
      @row-click="(row) => router.push(`/live/${row.id}`)"
    >
      <template #channelName="{ row }">
        <div class="flex flex-col">
          <span class="font-title text-title-md text-light-on-surface">{{ row.channelName }}</span>
          <span class="font-mono text-mono-md text-light-on-surface-variant">{{ row.channelCode }}</span>
        </div>
      </template>
      <template #orgName="{ row }">{{ orgNameOf(row) }}</template>
      <template #status="{ row }">
        <StatusPill :status="statusOf(row)" :label="statusLabelOf(row)" />
      </template>
      <template #latency="{ row }">
        <span class="font-mono text-mono-md tabular-nums">{{ row.extra?.latencyMs != null ? `${row.extra.latencyMs}ms` : '—' }}</span>
      </template>
      <template #actions="{ row }">
        <div class="flex items-center gap-gutter-xs" @click.stop>
          <UiButton variant="ghost" icon="play_circle" icon-only aria-label="实时预览" @click="router.push(`/live/${row.id}`)" />
          <UiButton variant="ghost" icon="history" icon-only aria-label="查看回放" @click="router.push({ path: '/playback', query: { channelId: row.id } })" />
        </div>
      </template>
    </DataTable>

    <el-dialog v-model="dialogOpen" title="接入摄像机" width="480px">
      <div class="flex flex-col gap-gutter-md">
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">通道名称</span>
          <el-input v-model="newDevice.channelName" placeholder="例如 西湖旗舰店 · 收银台 02" />
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">通道编号</span>
          <el-input v-model="newDevice.channelCode" placeholder="例如 CAM-HZ01-03" />
        </label>
        <UiTypography variant="label-sm" tone="outline">
          新通道需在设备侧完成 GB28181 注册后才会出现在列表中。
        </UiTypography>
      </div>
      <template #footer>
        <UiButton variant="ghost" @click="dialogOpen = false">取消</UiButton>
        <UiButton :loading="creating" @click="create">接入摄像机</UiButton>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageHeader from '../components/PageHeader.vue'
import FilterChips from '../components/FilterChips.vue'
import DataTable from '../components/DataTable.vue'
import StatusPill from '../components/StatusPill.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiSearchbar from '../components/ui/UiSearchbar.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import { getChannelList, getOrgList, addDevice } from '../api'

const router = useRouter()
const loading = ref(true)
const keyword = ref('')
const statusFilter = ref('all')
const channels = ref([])
const orgs = ref([])
const dialogOpen = ref(false)
const creating = ref(false)
const newDevice = reactive({ channelName: '', channelCode: '' })

const columns = [
  { prop: 'channelName', label: '通道名称' },
  { prop: 'orgName', label: '所属门店', width: 160 },
  { prop: 'status', label: '状态', width: 120 },
  { prop: 'latency', label: '延迟', width: 100, align: 'right' },
  { prop: 'actions', label: '操作', width: 110, align: 'right' }
]

const total = computed(() => channels.value.length)

const statusOf = (row) => {
  if (row.status !== 1) return 'offline'
  return (row.extra?.latencyMs ?? 0) > 100 ? 'warning' : 'online'
}
const statusLabelOf = (row) => ({ online: '在线', warning: '高延迟', offline: '离线' }[statusOf(row)])
const orgNameOf = (row) => orgs.value.find((o) => o.id === row.extra?.orgId)?.orgName || '—'

const statusOptions = computed(() => [
  { label: '全部', value: 'all', count: channels.value.length },
  { label: '在线', value: 'online', count: channels.value.filter((c) => statusOf(c) === 'online').length },
  { label: '异常', value: 'abnormal', count: channels.value.filter((c) => statusOf(c) !== 'online').length }
])

const filtered = computed(() => channels.value.filter((c) => {
  if (statusFilter.value === 'online' && statusOf(c) !== 'online') return false
  if (statusFilter.value === 'abnormal' && statusOf(c) === 'online') return false
  if (keyword.value) {
    const k = keyword.value.toLowerCase()
    if (!c.channelName.toLowerCase().includes(k) && !c.channelCode.toLowerCase().includes(k)) return false
  }
  return true
}))

async function load() {
  loading.value = true
  try {
    const [c, o] = await Promise.all([getChannelList({ page: 1, size: 100 }), getOrgList()])
    channels.value = c.data?.records || []
    orgs.value = o.data || []
  } catch (e) {
    ElMessage.error(e?.msg || '加载失败')
  } finally {
    loading.value = false
  }
}

async function create() {
  if (!newDevice.channelName || !newDevice.channelCode) {
    ElMessage.warning('请填写通道名称与编号')
    return
  }
  creating.value = true
  try {
    await addDevice({ channelName: newDevice.channelName, channelCode: newDevice.channelCode })
    ElMessage.success('已提交接入请求')
    dialogOpen.value = false
    newDevice.channelName = ''
    newDevice.channelCode = ''
    await load()
  } catch (e) {
    ElMessage.error(e?.msg || '接入失败')
  } finally {
    creating.value = false
  }
}

onMounted(load)
</script>
```

- [ ] **Step 3: Live.vue**

对照 `docs/design/prototypes/tenant/05-live-ptz.html`。左：返回 + 标题 + VideoPlayer + PTZ 方向键 + 预置位；右：通道诊断信息。**PTZ 后端无接口**，点击走 `ptzControl` 的 `mockOnly` 通道：

```vue
<template>
  <div class="flex flex-col gap-gutter-lg">
    <div class="flex items-center gap-gutter-sm">
      <UiButton variant="ghost" icon="arrow_back" @click="router.push('/home')">返回</UiButton>
      <div class="flex flex-col">
        <UiTypography variant="headline-md" as="h2">{{ channel?.channelName || '通道' }}</UiTypography>
        <UiTypography variant="mono-md" tone="on-surface-variant">
          {{ channel?.extra?.gb28181Id || '—' }} · 延迟 {{ channel?.extra?.latencyMs ?? '—' }}ms
        </UiTypography>
      </div>
    </div>

    <div class="grid grid-cols-1 xl:grid-cols-[1fr_320px] gap-gutter-lg">
      <div class="flex flex-col gap-gutter-lg">
        <VideoPlayer
          v-model="protocol"
          :src="playUrl"
          :spec="spec"
          state-label="推流中"
          :placeholder-text="channel ? '正在加载实时画面…' : '未找到该通道'"
          @snapshot="onSnapshot"
          @playback="router.push({ path: '/playback', query: { channelId: channelId } })"
        />

        <UiCard class="flex flex-col gap-gutter-md">
          <div class="flex items-center justify-between">
            <UiTypography variant="title-md">云台方向与变焦 (PTZ)</UiTypography>
            <UiTypography variant="label-sm" tone="outline">GB28181 直控</UiTypography>
          </div>
          <div class="grid grid-cols-3 gap-gutter-xs w-40 mx-auto">
            <span />
            <UiButton variant="secondary" icon="keyboard_arrow_up" icon-only aria-label="云台上" @click="ptz('up')" />
            <span />
            <UiButton variant="secondary" icon="keyboard_arrow_left" icon-only aria-label="云台左" @click="ptz('left')" />
            <UiButton variant="primary" icon="my_location" icon-only aria-label="回中" @click="ptz('home')" />
            <UiButton variant="secondary" icon="keyboard_arrow_right" icon-only aria-label="云台右" @click="ptz('right')" />
            <span />
            <UiButton variant="secondary" icon="keyboard_arrow_down" icon-only aria-label="云台下" @click="ptz('down')" />
            <span />
          </div>
          <FilterChips v-model="preset" :options="presetOptions" />
        </UiCard>
      </div>

      <UiCard class="flex flex-col gap-gutter-md self-start">
        <UiTypography variant="title-md">通道诊断信息</UiTypography>
        <dl class="flex flex-col gap-gutter-sm">
          <div v-for="d in diagnostics" :key="d.label" class="flex flex-col gap-gutter-xs">
            <dt class="font-label text-label-sm text-light-on-surface-variant">{{ d.label }}</dt>
            <dd class="font-body text-body-md text-light-on-surface">{{ d.value }}</dd>
          </div>
        </dl>
        <UiButton variant="ghost" icon="restart_alt" :loading="resetting" @click="resetStream">重置通道拉流</UiButton>
      </UiCard>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import VideoPlayer from '../components/VideoPlayer.vue'
import FilterChips from '../components/FilterChips.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import { getChannelList, getPlayByChannel, ptzControl } from '../api'

const route = useRoute()
const router = useRouter()
const channelId = computed(() => route.params.channelId)
const channel = ref(null)
const playUrl = ref('')
const protocol = ref('WebRTC')
const preset = ref('全景')
const resetting = ref(false)

const presetOptions = [
  { label: '收银全景', value: '全景' },
  { label: 'POS 机特写', value: 'POS' },
  { label: '门口通道', value: '门口' }
]

const spec = computed(() => {
  const e = channel.value?.extra
  return e ? `${e.resolution} · ${e.codec} · 25fps · ${e.bitrateMbps} Mbps` : ''
})

const diagnostics = computed(() => {
  const e = channel.value?.extra || {}
  return [
    { label: '设备型号', value: e.model || '—' },
    { label: '接入节点', value: e.node || '—' },
    { label: '最近心跳', value: e.packetLossPct != null ? `丢包 ${e.packetLossPct}%` : '—' },
    { label: '播放协议', value: protocol.value }
  ]
})

async function load() {
  try {
    const res = await getChannelList({ page: 1, size: 100 })
    const all = res.data?.records || []
    channel.value = all.find((c) => String(c.id) === String(channelId.value)) || null
    if (!channel.value) return
    const play = await getPlayByChannel(channel.value.id)
    const urls = play.data || {}
    playUrl.value = urls[protocol.value.toLowerCase()] || ''
  } catch (e) {
    ElMessage.error(e?.msg || '加载失败')
  }
}

async function ptz(direction) {
  try {
    await ptzControl(direction)
    ElMessage.success(`已执行云台指令：${direction}`)
  } catch (e) {
    ElMessage.warning(e?.msg || '云台控制不可用')
  }
}

function onSnapshot() {
  ElMessage.success('已抓拍当前画面')
}

async function resetStream() {
  resetting.value = true
  await load()
  resetting.value = false
  ElMessage.success('已重置通道拉流')
}

watch(protocol, async (p) => {
  if (!channel.value) return
  try {
    const play = await getPlayByChannel(channel.value.id)
    playUrl.value = (play.data || {})[p.toLowerCase()] || ''
  } catch { playUrl.value = '' }
})

onMounted(load)
</script>
```

- [ ] **Step 4: 提交**

```bash
git add frontend-tenant/src/views/Home.vue frontend-tenant/src/views/Devices.vue frontend-tenant/src/views/Live.vue
git commit -m "feat(tenant): 实现设备与监控总览、设备列表与单路预览页面"
```

---

## Task 9: 录像回放与异常告警

**Files:**
- Create: `frontend-tenant/src/views/Playback.vue`
- Create: `frontend-tenant/src/views/Alarms.vue`

- [ ] **Step 1: Playback.vue**

对照 `docs/design/prototypes/tenant/06-playback.html`。左：门店通道树（门店 → 通道 + 保留天数）；右：播放器 + TimelineBar + 录像切片表格。支持从 `?channelId=` 进入时预选通道：

```vue
<template>
  <div class="flex flex-col gap-gutter-lg">
    <PageHeader title="录像回放中心" subtitle="MinIO 云端对象存储切片检索 · 支持按事件标记快速定位与剪辑导出">
      <template #actions>
        <UiButton icon="download" :disabled="!selectedFile" @click="exportSlice">导出录像切片</UiButton>
      </template>
    </PageHeader>

    <div class="grid grid-cols-1 xl:grid-cols-[260px_1fr] gap-gutter-lg">
      <UiCard class="flex flex-col gap-gutter-md self-start">
        <UiTypography variant="title-md">选择门店通道</UiTypography>
        <div v-for="g in grouped" :key="g.orgName" class="flex flex-col gap-gutter-xs">
          <UiTypography variant="label-lg" tone="on-surface-variant">{{ g.orgName }}</UiTypography>
          <button
            v-for="p in g.plans"
            :key="p.channelId"
            type="button"
            :class="['flex items-center justify-between px-gutter-sm py-gutter-xs rounded font-body text-body-md text-left',
              'transition-colors duration-state-change ease-state-change',
              activeChannelId === p.channelId ? 'bg-light-surface-variant text-light-primary' : 'text-light-on-surface hover:bg-light-surface-container-low']"
            @click="activeChannelId = p.channelId"
          >
            <span>{{ p.channelName }}</span>
            <span class="font-mono text-mono-md text-light-on-surface-variant tabular-nums">{{ p.retainDays }} 天</span>
          </button>
        </div>
      </UiCard>

      <div class="flex flex-col gap-gutter-lg">
        <UiCard class="flex flex-col gap-gutter-md">
          <div class="flex items-center justify-between">
            <UiTypography variant="title-md">{{ activePlan?.channelName || '未选择通道' }}</UiTypography>
            <UiTypography variant="mono-md" tone="on-surface-variant">{{ playTime }}</UiTypography>
          </div>
          <VideoPlayer
            v-model="protocol"
            :src="playUrl"
            spec="云端 HLS 回放"
            state-label="回放中"
            placeholder-text="选择通道以加载录像"
            :protocols="['HLS']"
          />
          <TimelineBar
            v-model:rate="rate"
            :markers="markers"
            :progress-pct="progressPct"
            :playing="playing"
            @toggle="playing = !playing"
            @seek="onSeek"
          />
        </UiCard>

        <DataTable
          :columns="columns"
          :data="files"
          :loading="loading"
          empty-icon="video_library"
          empty-text="该通道在所选时段没有录像切片"
          empty-hint="尝试调整时间范围或确认录像计划是否生效"
          @row-click="(row) => (selectedFile = row)"
        >
          <template #startTime="{ row }">
            <span class="font-mono text-mono-md tabular-nums">{{ row.startTime }}</span>
          </template>
          <template #endTime="{ row }">
            <span class="font-mono text-mono-md tabular-nums">{{ row.endTime }}</span>
          </template>
          <template #fileSize="{ row }">
            <span class="font-mono text-mono-md tabular-nums">{{ formatSize(row.fileSize) }}</span>
          </template>
        </DataTable>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageHeader from '../components/PageHeader.vue'
import DataTable from '../components/DataTable.vue'
import VideoPlayer from '../components/VideoPlayer.vue'
import TimelineBar from '../components/TimelineBar.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import { getRecordPlans, getRecordFiles, getRecordPlay, getTimelineMarkers } from '../api'

const route = useRoute()
const loading = ref(false)
const plans = ref([])
const files = ref([])
const markers = ref([])
const activeChannelId = ref(null)
const selectedFile = ref(null)
const playUrl = ref('')
const protocol = ref('HLS')
const playing = ref(false)
const rate = ref('1.0x')
const playTime = ref('2026-12-04 14:20:11')
const progressPct = ref(63)

const columns = [
  { prop: 'startTime', label: '开始时间', width: 180 },
  { prop: 'endTime', label: '结束时间', width: 180 },
  { prop: 'fileSize', label: '大小', width: 120, align: 'right' },
  { prop: 'filePath', label: '对象路径' }
]

const grouped = computed(() => {
  const map = new Map()
  for (const p of plans.value) {
    if (!map.has(p.orgName)) map.set(p.orgName, [])
    map.get(p.orgName).push(p)
  }
  return [...map.entries()].map(([orgName, list]) => ({ orgName, plans: list }))
})

const activePlan = computed(() => plans.value.find((p) => p.channelId === activeChannelId.value))

function formatSize(bytes) {
  if (!bytes) return '—'
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

async function loadChannel() {
  if (!activeChannelId.value) return
  loading.value = true
  try {
    const [f, m] = await Promise.all([
      getRecordFiles({ channelId: activeChannelId.value, page: 1, size: 50 }),
      getTimelineMarkers().catch(() => ({ data: [] }))
    ])
    files.value = f.data?.records || []
    markers.value = m.data || []
    if (files.value.length) {
      selectedFile.value = files.value[0]
      const play = await getRecordPlay(files.value[0].id)
      playUrl.value = play.data?.hls || ''
    } else {
      selectedFile.value = null
      playUrl.value = ''
    }
  } catch (e) {
    ElMessage.error(e?.msg || '加载录像失败')
  } finally {
    loading.value = false
  }
}

function onSeek(delta) {
  progressPct.value = Math.min(100, Math.max(0, progressPct.value + delta / 6))
}

function exportSlice() {
  if (!selectedFile.value) return
  ElMessage.success(`已加入导出队列：${selectedFile.value.filePath}`)
}

watch(activeChannelId, loadChannel)

onMounted(async () => {
  try {
    const res = await getRecordPlans()
    plans.value = res.data || []
    const q = Number(route.query.channelId)
    activeChannelId.value = plans.value.find((p) => p.channelId === q)?.channelId ?? plans.value[0]?.channelId ?? null
  } catch (e) {
    ElMessage.error(e?.msg || '加载录像计划失败')
  }
})
</script>
```

- [ ] **Step 2: Alarms.vue**

对照 `docs/design/prototypes/tenant/07-alarms.html`。左：实时告警事件流（可筛选、可处理）；右：选中告警的抓拍与联动录像详情。`getAlarmSummary` 后端无接口，real 模式下 4 张 StatCard 显示"暂无数据"：

```vue
<template>
  <div class="flex flex-col gap-gutter-lg">
    <PageHeader title="异常告警中心" subtitle="WebSocket 实时通道已连接 · 点击左侧任意告警可实时联动右侧证据">
      <template #actions>
        <UiButton variant="secondary" icon="done_all" @click="markAllRead">全部标记已读</UiButton>
        <UiButton icon="tune" disabled>配置告警规则</UiButton>
      </template>
    </PageHeader>

    <div class="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-gutter-md">
      <StatCard label="待处理告警" icon="error" :value="summary ? `${summary.pending} 条` : ''"
        :note="summary ? `含 ${summary.pendingCritical} 条严重离线` : ''" status="offline" :unavailable="!summary" />
      <StatCard label="今日 AI 识别事件" icon="smart_toy" :value="summary ? `${summary.todayAiEvents} 条` : ''"
        :note="summary ? '区域入侵 / 离岗' : ''" status="online" :unavailable="!summary" />
      <StatCard label="平均响应耗时" icon="timer" :value="summary ? `${summary.avgResponseMinutes} 分钟` : ''"
        :note="summary ? `达标率 ${summary.compliancePct}%` : ''" status="online" :unavailable="!summary" />
      <StatCard label="已开启通知渠道" icon="mark_chat_read" :value="summary ? `${summary.notifyChannels} 路` : ''"
        :note="summary ? 'App / 企微 / 短信' : ''" status="online" :unavailable="!summary" />
    </div>

    <div class="grid grid-cols-1 xl:grid-cols-[1fr_380px] gap-gutter-lg">
      <div class="flex flex-col gap-gutter-md">
        <UiTypography variant="title-md">实时告警事件流</UiTypography>
        <FilterChips v-model="filter" :options="filterOptions" />

        <div v-if="loading" class="flex flex-col gap-gutter-sm">
          <UiCard v-for="i in 4" :key="i" class="h-24 animate-pulse" />
        </div>
        <div v-else-if="!filtered.length" class="flex flex-col items-center gap-gutter-sm py-gutter-xl">
          <span class="material-symbols-outlined text-[32px] text-light-outline">notifications_off</span>
          <UiTypography variant="body-md" tone="on-surface-variant">当前筛选条件下没有告警</UiTypography>
        </div>
        <div v-else class="flex flex-col gap-gutter-sm">
          <UiCard
            v-for="a in filtered"
            :key="a.id"
            variant="interactive"
            :class="selected?.id === a.id ? '!border-light-primary ring-1 ring-light-primary' : ''"
            @click="selected = a"
          >
            <div class="flex items-start justify-between gap-gutter-md">
              <div class="flex flex-col gap-gutter-xs min-w-0">
                <div class="flex items-center gap-gutter-sm">
                  <StatusPill :status="levelOf(a)" :label="a.extra?.levelLabel || a.alarmType" />
                  <span class="font-mono text-mono-md text-light-on-surface-variant tabular-nums">{{ timeOf(a) }}</span>
                </div>
                <UiTypography variant="title-md">{{ a.extra?.channelName || '未知通道' }}（{{ a.extra?.channelCode || '—' }}）</UiTypography>
                <UiTypography variant="body-md" tone="on-surface-variant">{{ a.alarmContent }}</UiTypography>
              </div>
              <UiButton
                v-if="a.status === 0"
                :variant="a.extra?.level === 'critical' ? 'danger' : 'secondary'"
                class="shrink-0"
                :loading="handling === a.id"
                @click.stop="handle(a)"
              >
                {{ a.extra?.actionLabel || '处理' }}
              </UiButton>
              <UiButton v-else variant="ghost" class="shrink-0" @click.stop="goPlayback(a)">回放片段</UiButton>
            </div>
          </UiCard>
        </div>
      </div>

      <UiCard class="flex flex-col gap-gutter-md self-start">
        <UiTypography variant="title-md">告警抓拍与联动录像</UiTypography>
        <template v-if="selected">
          <div class="aspect-video bg-light-inverse-surface rounded-sm flex items-center justify-center">
            <span class="material-symbols-outlined text-[32px] text-light-inverse-on-surface opacity-60">image</span>
          </div>
          <dl class="flex flex-col gap-gutter-sm">
            <div v-for="d in detailRows" :key="d.label" class="flex justify-between gap-gutter-md">
              <dt class="font-label text-label-sm text-light-on-surface-variant shrink-0">{{ d.label }}</dt>
              <dd class="font-body text-body-md text-light-on-surface text-right">{{ d.value }}</dd>
            </div>
          </dl>
          <UiButton variant="secondary" icon="history" @click="goPlayback(selected)">查看联动录像</UiButton>
        </template>
        <template v-else>
          <UiTypography variant="body-md" tone="on-surface-variant">在左侧选择一条告警以查看抓拍与联动录像</UiTypography>
        </template>
      </UiCard>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageHeader from '../components/PageHeader.vue'
import StatCard from '../components/StatCard.vue'
import FilterChips from '../components/FilterChips.vue'
import StatusPill from '../components/StatusPill.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import { getAlarmList, getAlarmSummary, handleAlarm } from '../api'

const router = useRouter()
const loading = ref(true)
const alarms = ref([])
const summary = ref(null)
const filter = ref('all')
const selected = ref(null)
const handling = ref(null)

const levelOf = (a) => (a.status === 1 ? 'online' : a.extra?.level === 'critical' ? 'offline' : 'warning')
const timeOf = (a) => (a.alarmTime || '').slice(11, 19)

const filterOptions = computed(() => [
  { label: '全部', value: 'all', count: alarms.value.length },
  { label: '未处理', value: 'pending', count: alarms.value.filter((a) => a.status === 0).length }
])

const filtered = computed(() =>
  filter.value === 'pending' ? alarms.value.filter((a) => a.status === 0) : alarms.value)

const detailRows = computed(() => {
  const a = selected.value
  if (!a) return []
  return [
    { label: '事件编号', value: a.extra?.eventNo || '—' },
    { label: '所属门店', value: a.extra?.orgName || '—' },
    { label: '触发通道', value: a.extra?.channelCode || '—' },
    { label: '告警类型', value: a.alarmType },
    { label: '触发时间', value: a.alarmTime },
    { label: '处理状态', value: a.status === 1 ? '已处理' : '待处理' }
  ]
})

async function load() {
  loading.value = true
  try {
    const res = await getAlarmList({ page: 1, size: 50 })
    alarms.value = res.data?.records || []
    selected.value = alarms.value[0] || null
    try { summary.value = (await getAlarmSummary()).data } catch { summary.value = null }
  } catch (e) {
    ElMessage.error(e?.msg || '加载告警失败')
  } finally {
    loading.value = false
  }
}

async function handle(a) {
  handling.value = a.id
  try {
    await handleAlarm(a.id)
    a.status = 1
    ElMessage.success('已标记为已处理')
  } catch (e) {
    ElMessage.error(e?.msg || '处理失败')
  } finally {
    handling.value = null
  }
}

function markAllRead() {
  alarms.value.forEach((a) => { a.status = 1 })
  ElMessage.success('已全部标记为已读')
}

function goPlayback(a) {
  router.push({ path: '/playback', query: { channelId: a.channelId } })
}

onMounted(load)
</script>
```

- [ ] **Step 3: 提交**

```bash
git add frontend-tenant/src/views/Playback.vue frontend-tenant/src/views/Alarms.vue
git commit -m "feat(tenant): 实现录像回放中心与异常告警中心页面"
```

---

## Task 10: 云存与配额（Billing）

**Files:**
- Modify: `frontend-tenant/src/views/Billing.vue`

现有 `Billing.vue` 只有 32 行的占位表格，按原型 08 整体改写。

- [ ] **Step 1: 改写 Billing.vue**

对照 `docs/design/prototypes/tenant/08-billing-quota.html`。结构：PageHeader（当前租户 + 下个账单日 + 「申请开具发票」+「扩容通道与云存」）→ 当前订阅套餐卡 → 通道配额卡（进度条 + 增购）→ 云存用量卡（进度条 + 调整保留天数）→ 月度账单表格。账单字段按「数据契约」映射：`billNo`→账单编号、`extra.period`→计费周期、`extra.items`→明细项、`totalAmount`→金额、`extra.statusLabel`→状态：

```vue
<template>
  <div class="flex flex-col gap-gutter-lg">
    <PageHeader :title="'计费与套餐配额'" :subtitle="subtitle">
      <template #actions>
        <UiButton variant="secondary" icon="receipt_long" disabled>申请开具发票</UiButton>
        <UiButton icon="upgrade" disabled>扩容通道与云存</UiButton>
      </template>
    </PageHeader>

    <UiCard class="flex flex-wrap items-center justify-between gap-gutter-lg">
      <div class="flex flex-col gap-gutter-xs">
        <div class="flex items-center gap-gutter-sm">
          <UiTypography variant="title-lg">当前订阅套餐</UiTypography>
          <StatusPill status="online" label="生效中" />
        </div>
        <UiTypography variant="headline-md">{{ sub ? `${sub.packageName} · ${sub.channels} 路` : '—' }}</UiTypography>
        <UiTypography variant="body-md" tone="on-surface-variant">
          含 30 天 MinIO 云端循环录像、AI 离岗识别与 WebSocket 实时告警。
        </UiTypography>
        <UiTypography variant="label-sm" tone="outline">{{ sub?.autoRenew ? '自动续费已开启' : '自动续费未开启' }}</UiTypography>
      </div>
      <div class="flex flex-col items-end">
        <span class="font-display text-display-lg text-light-on-surface tabular-nums">
          ¥ {{ sub ? sub.pricePerMonth.toLocaleString() : '—' }}
        </span>
        <span class="font-label text-label-sm text-light-on-surface-variant">/ 月</span>
      </div>
    </UiCard>

    <div class="grid grid-cols-1 lg:grid-cols-2 gap-gutter-md">
      <UiCard class="flex flex-col gap-gutter-md">
        <UiTypography variant="title-md">视频接入通道配额</UiTypography>
        <div class="flex items-baseline gap-gutter-sm">
          <span class="font-display text-headline-lg text-light-on-surface tabular-nums">{{ sub?.usedChannels ?? '—' }}</span>
          <span class="font-body text-body-md text-light-on-surface-variant">/ {{ sub?.channels ?? '—' }} 路</span>
        </div>
        <div class="h-2 rounded-full bg-light-surface-container overflow-hidden">
          <div class="h-full rounded-full" :class="channelPct >= 90 ? 'bg-warning' : 'bg-light-primary'" :style="{ width: channelPct + '%' }" />
        </div>
        <UiTypography variant="body-md" tone="on-surface-variant">
          剩余可接入 {{ sub ? sub.channels - sub.usedChannels : '—' }} 路摄像机，超出后按 ¥{{ sub?.overagePricePerChannel ?? '—' }}/路/月 自动计费。
        </UiTypography>
        <div class="flex items-center justify-between">
          <StatusPill :status="channelPct >= 90 ? 'warning' : 'online'" :label="`配额${channelPct >= 90 ? '接近上限' : '充足'} (${channelPct}%)`" />
          <UiButton variant="secondary" disabled>增购通道</UiButton>
        </div>
      </UiCard>

      <UiCard class="flex flex-col gap-gutter-md">
        <UiTypography variant="title-md">MinIO 云端录像存储</UiTypography>
        <div class="flex items-baseline gap-gutter-sm">
          <span class="font-display text-headline-lg text-light-on-surface tabular-nums">{{ sub?.storageUsedTb ?? '—' }}</span>
          <span class="font-body text-body-md text-light-on-surface-variant">/ {{ sub?.storageQuotaTb ?? '—' }} TB</span>
        </div>
        <div class="h-2 rounded-full bg-light-surface-container overflow-hidden">
          <div class="h-full rounded-full bg-light-primary" :style="{ width: storagePct + '%' }" />
        </div>
        <UiTypography variant="body-md" tone="on-surface-variant">
          当前按 1080P H.265 码率写入，预计还可稳定保留 {{ sub?.storageRetainDays ?? '—' }} 天。
        </UiTypography>
        <div class="flex items-center justify-between">
          <StatusPill status="online" :label="`已用 ${storagePct}% · 策略：${sub?.storagePolicy ?? '—'}`" />
          <UiButton variant="secondary" disabled>调整保留天数</UiButton>
        </div>
      </UiCard>
    </div>

    <div class="flex flex-col gap-gutter-md">
      <div class="flex items-baseline gap-gutter-sm">
        <UiTypography variant="title-md">月度账单与扣费记录</UiTypography>
        <UiTypography variant="label-sm" tone="outline">近 {{ bills.length }} 个账期</UiTypography>
      </div>
      <DataTable
        :columns="columns"
        :data="bills"
        :loading="loading"
        empty-icon="receipt_long"
        empty-text="还没有账单记录"
        empty-hint="账单在账期结束后自动生成"
      >
        <template #billNo="{ row }">
          <span class="font-mono text-mono-md">{{ row.billNo }}</span>
        </template>
        <template #period="{ row }">{{ row.extra?.period || row.billMonth }}</template>
        <template #items="{ row }">{{ row.extra?.items || '—' }}</template>
        <template #totalAmount="{ row }">
          <span class="font-mono text-mono-md tabular-nums">¥ {{ Number(row.totalAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</span>
        </template>
        <template #status="{ row }">
          <StatusPill :status="row.status === 1 ? 'online' : 'warning'" :label="row.extra?.statusLabel || (row.status === 1 ? '已结算' : '待支付')" />
        </template>
        <template #actions="{ row }">
          <UiButton variant="ghost" @click="openDetail(row)">查看详情</UiButton>
        </template>
      </DataTable>
    </div>

    <el-dialog v-model="detailOpen" title="账单详情" width="480px">
      <dl v-if="detail" class="flex flex-col gap-gutter-sm">
        <div v-for="d in detailRows" :key="d.label" class="flex justify-between gap-gutter-md">
          <dt class="font-label text-label-sm text-light-on-surface-variant">{{ d.label }}</dt>
          <dd class="font-body text-body-md text-light-on-surface text-right">{{ d.value }}</dd>
        </div>
      </dl>
      <template #footer>
        <UiButton variant="ghost" @click="detailOpen = false">关闭</UiButton>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../components/PageHeader.vue'
import DataTable from '../components/DataTable.vue'
import StatusPill from '../components/StatusPill.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import { getBillList, getBillDetail, getCurrentTenant, getSubscription } from '../api'

const loading = ref(true)
const bills = ref([])
const sub = ref(null)
const tenant = ref(null)
const detail = ref(null)
const detailOpen = ref(false)

const columns = [
  { prop: 'billNo', label: '账单编号', width: 160 },
  { prop: 'period', label: '计费周期', width: 200 },
  { prop: 'items', label: '明细项' },
  { prop: 'totalAmount', label: '金额', width: 140, align: 'right' },
  { prop: 'status', label: '状态', width: 120 },
  { prop: 'actions', label: '操作', width: 110, align: 'right' }
]

const subtitle = computed(() =>
  `当前租户：${tenant.value?.tenantName || '—'}（${tenant.value?.tenantCode || '—'}）· 下个账单日 ${sub.value?.nextBillDate || '—'}`)

const channelPct = computed(() =>
  sub.value ? Math.round((sub.value.usedChannels / sub.value.channels) * 100) : 0)

const storagePct = computed(() =>
  sub.value ? Math.round((sub.value.storageUsedTb / sub.value.storageQuotaTb) * 100) : 0)

const detailRows = computed(() => {
  const b = detail.value
  if (!b) return []
  return [
    { label: '账单编号', value: b.billNo },
    { label: '账期', value: b.billMonth },
    { label: '计费周期', value: b.extra?.period || '—' },
    { label: '明细项', value: b.extra?.items || '—' },
    { label: '账单金额', value: `¥ ${Number(b.totalAmount).toFixed(2)}` },
    { label: '已付金额', value: `¥ ${Number(b.paidAmount ?? 0).toFixed(2)}` },
    { label: '状态', value: b.extra?.statusLabel || (b.status === 1 ? '已结算' : '待支付') }
  ]
})

async function openDetail(row) {
  try {
    const res = await getBillDetail(row.id)
    detail.value = { ...row, ...(res.data || {}) }
  } catch {
    detail.value = row
  }
  detailOpen.value = true
}

onMounted(async () => {
  loading.value = true
  try {
    const [b, t] = await Promise.all([getBillList({ page: 1, size: 20 }), getCurrentTenant()])
    bills.value = b.data?.records || []
    tenant.value = t.data || null
    try { sub.value = (await getSubscription()).data } catch { sub.value = null }
  } catch (e) {
    ElMessage.error(e?.msg || '加载账单失败')
  } finally {
    loading.value = false
  }
})
</script>
```

- [ ] **Step 2: 提交**

```bash
git add frontend-tenant/src/views/Billing.vue
git commit -m "feat(tenant): 按新设计重写计费与套餐配额页面"
```

---

## Task 11: 门店与团队权限、系统设置

**Files:**
- Create: `frontend-tenant/src/views/Stores.vue`
- Create: `frontend-tenant/src/views/Settings.vue`

- [ ] **Step 1: Stores.vue**

对照 `docs/design/prototypes/tenant/09-stores-team.html`。上：门店卡片（编码 + 通道数 + 健康状态 + 地址 + 店长）；下：团队成员权限矩阵表格。门店健康与成员最近登录时间后端无字段，real 模式下从 `extra` 缺失时显示"—"：

```vue
<template>
  <div class="flex flex-col gap-gutter-lg">
    <PageHeader title="门店与团队权限" subtitle="管理连锁门店组织架构与 RBAC 角色授权（店主 / 店长 / 巡检员）">
      <template #actions>
        <UiButton variant="secondary" icon="add_business" @click="orgDialog = true">新建门店分组</UiButton>
        <UiButton icon="person_add" @click="invite">邀请团队成员</UiButton>
      </template>
    </PageHeader>

    <div v-if="loading" class="grid grid-cols-1 md:grid-cols-3 gap-gutter-md">
      <UiCard v-for="i in 3" :key="i" class="h-32 animate-pulse" />
    </div>
    <div v-else class="grid grid-cols-1 md:grid-cols-3 gap-gutter-md">
      <UiCard v-for="o in orgs" :key="o.id" class="flex flex-col gap-gutter-sm">
        <div class="flex items-start justify-between gap-gutter-sm">
          <div class="flex flex-col">
            <UiTypography variant="title-md">{{ o.orgName }}</UiTypography>
            <UiTypography variant="mono-md" tone="on-surface-variant">
              {{ o.orgCode || '—' }} · {{ o.extra?.channelCount ?? '—' }} 路
            </UiTypography>
          </div>
          <StatusPill :status="healthOf(o)" :label="o.extra?.healthLabel || '状态未知'" />
        </div>
        <UiTypography variant="body-md" tone="on-surface-variant">
          {{ o.extra?.address || '—' }} · 店长：{{ o.extra?.manager || '—' }}
        </UiTypography>
      </UiCard>
    </div>

    <div class="flex flex-col gap-gutter-md">
      <div class="flex items-baseline gap-gutter-sm">
        <UiTypography variant="title-md">团队成员权限矩阵</UiTypography>
        <UiTypography variant="label-sm" tone="outline">共 {{ members.length }} 名成员</UiTypography>
      </div>
      <DataTable
        :columns="columns"
        :data="members"
        :loading="loading"
        empty-icon="group"
        empty-text="还没有团队成员"
        empty-hint="点击右上角「邀请团队成员」添加"
      >
        <template #realName="{ row }">
          <span class="font-title text-title-md text-light-on-surface">{{ row.realName || row.username }}</span>
        </template>
        <template #roleName="{ row }">{{ row.extra?.roleName || '—' }}</template>
        <template #scope="{ row }">{{ row.extra?.scope || '—' }}</template>
        <template #lastLoginAt="{ row }">
          <span class="font-mono text-mono-md tabular-nums">{{ row.extra?.lastLoginAt || '—' }}</span>
        </template>
        <template #actions="{ row }">
          <UiButton v-if="row.extra?.editable" variant="ghost" @click="editMember(row)">编辑权限</UiButton>
          <UiTypography v-else variant="label-sm" tone="outline">{{ row.extra?.ownerLabel || '—' }}</UiTypography>
        </template>
      </DataTable>
    </div>

    <el-dialog v-model="orgDialog" title="新建门店分组" width="480px">
      <div class="flex flex-col gap-gutter-md">
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">门店名称</span>
          <el-input v-model="newOrg.orgName" placeholder="例如 城西银泰店" />
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">门店编码</span>
          <el-input v-model="newOrg.orgCode" placeholder="例如 STORE-HZ04" />
        </label>
      </div>
      <template #footer>
        <UiButton variant="ghost" @click="orgDialog = false">取消</UiButton>
        <UiButton :loading="creating" @click="createOrgGroup">创建</UiButton>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../components/PageHeader.vue'
import DataTable from '../components/DataTable.vue'
import StatusPill from '../components/StatusPill.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import { getOrgList, getUserList, createOrg, inviteMember } from '../api'

const loading = ref(true)
const orgs = ref([])
const members = ref([])
const orgDialog = ref(false)
const creating = ref(false)
const newOrg = reactive({ orgName: '', orgCode: '' })

const columns = [
  { prop: 'realName', label: '成员姓名', width: 140 },
  { prop: 'roleName', label: '角色权限', width: 160 },
  { prop: 'scope', label: '授权门店范围' },
  { prop: 'lastLoginAt', label: '最近登录', width: 160 },
  { prop: 'actions', label: '操作', width: 120, align: 'right' }
]

const healthOf = (o) => ({
  'all-online': 'online',
  'high-latency': 'warning',
  offline: 'offline'
}[o.extra?.health] || 'neutral')

async function load() {
  loading.value = true
  try {
    const [o, u] = await Promise.all([getOrgList(), getUserList({ page: 1, size: 50 })])
    orgs.value = o.data || []
    members.value = u.data?.records || []
  } catch (e) {
    ElMessage.error(e?.msg || '加载失败')
  } finally {
    loading.value = false
  }
}

async function createOrgGroup() {
  if (!newOrg.orgName) { ElMessage.warning('请填写门店名称'); return }
  creating.value = true
  try {
    await createOrg({ orgName: newOrg.orgName, orgCode: newOrg.orgCode, parentId: 0, sort: orgs.value.length + 1 })
    ElMessage.success('门店分组已创建')
    orgDialog.value = false
    newOrg.orgName = ''
    newOrg.orgCode = ''
    await load()
  } catch (e) {
    ElMessage.error(e?.msg || '创建失败')
  } finally {
    creating.value = false
  }
}

async function invite() {
  try {
    await inviteMember({})
    ElMessage.success('邀请已发送')
  } catch (e) {
    ElMessage.warning(e?.msg || '邀请功能后端接口未提供')
  }
}

function editMember(row) {
  ElMessage.info(`编辑 ${row.realName} 的权限（后端接口待补齐）`)
}

onMounted(load)
</script>
```

- [ ] **Step 2: Settings.vue**

对照 `docs/design/prototypes/tenant/10-settings-security.html`。四组：账号与登录安全（含改密码，**唯一有真实接口的写操作**）、GB28181 信令接入参数（密钥查看/重置，后端无接口）、异常告警推送渠道、云端录像与存储策略。`getTenantSettings` / `updateTenantSettings` / `rotateGb28181Secret` 走 `mockOnly`，real 模式下提示未提供：

```vue
<template>
  <div class="flex flex-col gap-gutter-lg">
    <PageHeader :title="'系统设置与安全'" :subtitle="subtitle">
      <template #actions>
        <UiButton icon="save" :loading="saving" @click="save">保存设置更改</UiButton>
      </template>
    </PageHeader>

    <UiCard v-if="!settings" class="flex items-center gap-gutter-sm">
      <span class="material-symbols-outlined text-title-lg text-light-outline">info</span>
      <UiTypography variant="body-md" tone="on-surface-variant">
        系统设置接口后端尚未提供，当前仅可修改登录密码。
      </UiTypography>
    </UiCard>

    <!-- 账号与登录安全 -->
    <UiCard class="flex flex-col gap-gutter-md">
      <div class="flex items-center justify-between">
        <UiTypography variant="title-md">账号与登录安全</UiTypography>
        <StatusPill v-if="settings?.twoFactorEnabled" status="online" label="已开启双因素校验" />
      </div>
      <dl class="grid grid-cols-1 md:grid-cols-2 gap-gutter-md">
        <div class="flex flex-col gap-gutter-xs">
          <dt class="font-label text-label-sm text-light-on-surface-variant">管理员姓名</dt>
          <dd class="font-body text-body-md">{{ settings?.adminName || me?.realName || '—' }}</dd>
        </div>
        <div class="flex flex-col gap-gutter-xs">
          <dt class="font-label text-label-sm text-light-on-surface-variant">绑定手机号</dt>
          <dd class="font-body text-body-md">{{ settings?.phone || '—' }}</dd>
        </div>
      </dl>
      <div class="flex items-center justify-between pt-gutter-sm border-t border-light-outline-variant">
        <div class="flex flex-col">
          <UiTypography variant="body-md">微信小程序免密快捷登录</UiTypography>
          <UiTypography variant="label-sm" tone="outline">允许已授权微信账号一键登录门店巡检小程序</UiTypography>
        </div>
        <el-switch v-model="form.wechatQuickLogin" :disabled="!settings" />
      </div>
    </UiCard>

    <!-- 修改密码：唯一有真实后端接口的写操作 -->
    <UiCard class="flex flex-col gap-gutter-md">
      <UiTypography variant="title-md">修改登录密码</UiTypography>
      <div class="grid grid-cols-1 md:grid-cols-2 gap-gutter-md">
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">原密码</span>
          <el-input v-model="pwd.oldPassword" type="password" show-password />
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">新密码（10-72 位，含字母与数字）</span>
          <el-input v-model="pwd.newPassword" type="password" show-password />
        </label>
      </div>
      <div class="flex justify-end">
        <UiButton variant="secondary" icon="lock" :loading="changing" @click="changePwd">更新密码</UiButton>
      </div>
    </UiCard>

    <!-- GB28181 信令接入参数 -->
    <UiCard class="flex flex-col gap-gutter-md">
      <div class="flex items-center justify-between">
        <UiTypography variant="title-md">GB28181 信令接入参数</UiTypography>
        <UiButton variant="secondary" icon="key" :loading="rotating" @click="rotate">重置接入密钥</UiButton>
      </div>
      <dl class="grid grid-cols-1 md:grid-cols-3 gap-gutter-md">
        <div class="flex flex-col gap-gutter-xs">
          <dt class="font-label text-label-sm text-light-on-surface-variant">SIP 服务器域 ID</dt>
          <dd class="font-mono text-mono-md">{{ settings?.sip?.domainId || '—' }}</dd>
        </div>
        <div class="flex flex-col gap-gutter-xs">
          <dt class="font-label text-label-sm text-light-on-surface-variant">SIP 信令接入端口</dt>
          <dd class="font-mono text-mono-md">{{ settings?.sip?.endpoint || '—' }}</dd>
        </div>
        <div class="flex flex-col gap-gutter-xs">
          <dt class="font-label text-label-sm text-light-on-surface-variant">租户设备注册鉴权密钥</dt>
          <dd class="flex items-center gap-gutter-sm">
            <span class="font-mono text-mono-md">{{ settings?.sip?.secretMasked || '—' }}</span>
            <UiButton v-if="settings" variant="ghost" icon="content_copy" icon-only aria-label="复制密钥" @click="copySecret" />
          </dd>
        </div>
      </dl>
    </UiCard>

    <!-- 告警推送渠道 -->
    <UiCard class="flex flex-col gap-gutter-md">
      <UiTypography variant="title-md">异常告警推送渠道</UiTypography>
      <div class="flex items-center justify-between">
        <div class="flex flex-col">
          <UiTypography variant="body-md">WebSocket 实时弹窗提醒</UiTypography>
          <UiTypography variant="label-sm" tone="outline">Web 控制台在线时立即弹出离线或人形告警</UiTypography>
        </div>
        <el-switch v-model="form.wsPopup" :disabled="!settings" />
      </div>
      <div class="flex items-center justify-between">
        <div class="flex flex-col">
          <UiTypography variant="body-md">微信服务通知推送</UiTypography>
          <UiTypography variant="label-sm" tone="outline">设备离线超过 3 分钟自动向店长发送模板消息</UiTypography>
        </div>
        <el-switch v-model="form.wechatTemplate" :disabled="!settings" />
      </div>
    </UiCard>

    <!-- 云端录像与存储策略 -->
    <UiCard class="flex flex-col gap-gutter-md">
      <UiTypography variant="title-md">云端录像与存储策略</UiTypography>
      <div class="flex flex-col gap-gutter-sm">
        <UiTypography variant="label-lg" tone="on-surface-variant">默认录像模式</UiTypography>
        <el-radio-group v-model="form.recordMode" :disabled="!settings">
          <el-radio value="continuous">24 小时连续云端切片 (H.265)</el-radio>
          <el-radio value="motion">仅移动侦测 / 营业时段录像</el-radio>
        </el-radio-group>
      </div>
      <div class="flex items-center justify-between">
        <div class="flex flex-col">
          <UiTypography variant="body-md">空间满时自动循环覆盖</UiTypography>
          <UiTypography variant="label-sm" tone="outline">
            达到 {{ settings?.storage?.quotaTb ?? '—' }} TB 上限时自动清理最早日期切片
          </UiTypography>
        </div>
        <el-switch v-model="form.autoOverwrite" :disabled="!settings" />
      </div>
    </UiCard>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../components/PageHeader.vue'
import StatusPill from '../components/StatusPill.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import {
  getCurrentTenant, getMe, changePassword,
  getTenantSettings, updateTenantSettings, rotateGb28181Secret
} from '../api'

const settings = ref(null)
const tenant = ref(null)
const me = ref(null)
const saving = ref(false)
const rotating = ref(false)
const changing = ref(false)
const pwd = reactive({ oldPassword: '', newPassword: '' })
const form = reactive({ wechatQuickLogin: true, wsPopup: true, wechatTemplate: true, recordMode: 'continuous', autoOverwrite: true })

const subtitle = computed(() =>
  `配置 ${tenant.value?.tenantName || '当前租户'}（${tenant.value?.tenantCode || '—'}）的账号安全、GB28181 接入密钥与实时告警推送偏好`)

async function load() {
  try {
    const [t, u] = await Promise.all([getCurrentTenant(), getMe()])
    tenant.value = t.data || null
    me.value = u.data || null
  } catch (e) {
    ElMessage.error(e?.msg || '加载租户信息失败')
  }
  try {
    const s = await getTenantSettings()
    settings.value = s.data || null
    if (settings.value) {
      form.wechatQuickLogin = settings.value.wechatQuickLogin
      form.wsPopup = settings.value.notify.wsPopup
      form.wechatTemplate = settings.value.notify.wechatTemplate
      form.recordMode = settings.value.storage.recordMode
      form.autoOverwrite = settings.value.storage.autoOverwrite
    }
  } catch {
    settings.value = null
  }
}

async function save() {
  saving.value = true
  try {
    await updateTenantSettings({ ...form })
    ElMessage.success('已保存账号安全、告警推送与云存策略')
  } catch (e) {
    ElMessage.warning(e?.msg || '保存失败')
  } finally {
    saving.value = false
  }
}

async function rotate() {
  rotating.value = true
  try {
    const r = await rotateGb28181Secret()
    if (settings.value) settings.value.sip.secretMasked = r.data?.secretMasked || settings.value.sip.secretMasked
    ElMessage.success('已生成新的 GB28181 设备注册鉴权密钥')
  } catch (e) {
    ElMessage.warning(e?.msg || '重置失败')
  } finally {
    rotating.value = false
  }
}

async function copySecret() {
  try {
    await navigator.clipboard.writeText(settings.value?.sip?.secretMasked || '')
    ElMessage.success('已复制租户接入密钥到剪贴板')
  } catch {
    ElMessage.warning('浏览器不支持剪贴板写入')
  }
}

async function changePwd() {
  if (!pwd.oldPassword || !pwd.newPassword) { ElMessage.warning('请填写原密码与新密码'); return }
  changing.value = true
  try {
    await changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码已更新，请重新登录')
    localStorage.removeItem('token')
    location.href = '/login'
  } catch (e) {
    ElMessage.error(e?.msg || '修改失败')
  } finally {
    changing.value = false
  }
}

onMounted(load)
</script>
```

- [ ] **Step 3: 提交**

```bash
git add frontend-tenant/src/views/Stores.vue frontend-tenant/src/views/Settings.vue
git commit -m "feat(tenant): 实现门店与团队权限、系统设置与安全页面"
```

---

## Task 12: 构建验证与端到端核对

**Files:**
- Modify: `frontend-tenant/README.md`

- [ ] **Step 1: 构建必须通过**

Run: `cd frontend-tenant && npm run build 2>&1 | tail -30`

Expected: 退出码 0，输出 `✓ built in`，`dist/` 生成。**这是本轮修复的判据** —— 改动前该命令必然失败（7 个路由文件缺失）。

若失败，按报错逐个修：缺文件补文件，Tailwind 类名不生效查 `tailwind.config.js` 的 `content` 覆盖范围，Element Plus 样式冲突查 `main.js` 的 CSS 引入顺序。

- [ ] **Step 2: dev server 启动**

Run: `cd frontend-tenant && npm run dev`（后台运行）

Expected: `Local: http://localhost:3100/`，无控制台报错。

- [ ] **Step 3: 逐页截图与原型对比**

用 Playwright 依次访问并截图，与 `docs/design/prototypes/tenant/` 对应文件并排比对：

| 路由 | 对照原型 |
|---|---|
| `/login` | `01-login.html` |
| `/register` | `02-register-subscribe.html` |
| `/forgot-password` | `03-forgot-password.html` |
| `/home` | `04-device-overview.html` |
| `/live/101` | `05-live-ptz.html` |
| `/playback` | `06-playback.html` |
| `/alarms` | `07-alarms.html` |
| `/billing` | `08-billing-quota.html` |
| `/stores` | `09-stores-team.html` |
| `/settings` | `10-settings-security.html` |
| `/devices` | 无原型，参照 `../mobile/02-device-list.html` 的筛选胶囊与状态行 |

检查项：侧栏 6 项与激活态、224px 宽度、4 张 KPI 卡、卡片 16px 圆角、状态色（绿/橙/红）、字体（Plus Jakarta Sans 标题 / Inter 正文 / JetBrains Mono 编号）、等宽数字对齐。

需先在浏览器 `localStorage` 写入 `token`（任意非空值）以通过路由守卫，否则会跳到 `/login`。

- [ ] **Step 4: 验证 mock 开关的两个分支**

Run: `cd frontend-tenant && VITE_USE_MOCK=false npx vite build 2>&1 | tail -10`

Expected: 同样构建成功（`real.js` 不含 mock 专属函数，但 `api/index.js` 用 `mockOnly` 包装，不会静态引用不存在的导出）。

然后在 `VITE_USE_MOCK=false` 下启动 dev server，访问 `/home`，确认：
- 「在线摄像机」KPI 显示真实数字
- 「NVR 网关健康度」「云端存储用量」「平均推流延迟」3 张 KPI 显示"暂无数据 / 后端接口未提供"
- `/register` 提交时提示"后端接口未提供：register"，**不得**假装成功

- [ ] **Step 5: 更新 README.md**

```markdown
# VSaaS 客户端（租户操作台）

面向**客户/租户业务用户**：看监控、回放、告警、本租户账单。

- 端口：`3100`
- 设计系统与原型：`../docs/design/`（Apple HIG 极简亮色）
- 与 `frontend-ops`（平台运维台）分离

```bash
cd frontend-tenant
npm install
npm run dev
```

## 数据层开关

| 环境 | 文件 | `VITE_USE_MOCK` | 行为 |
|---|---|---|---|
| 开发 | `.env.development` | `true` | 读 `src/mock/`，不请求后端 |
| 生产 | `.env.production` | `false` | 走 `src/api/real.js` 请求真实后端 |

页面只从 `src/api/index.js` import。不做静默回退：real 模式下请求失败即抛错，
避免联调时 mock 掩盖真实问题。

## 后端接口缺口

以下能力后端当前没有接口，`real.js` 中不提供对应函数，页面会明确提示"后端接口未提供"：

- 租户自助注册、短信验证码、找回密码
- 云台 PTZ 控制
- NVR 网关健康度、云存用量、平均推流延迟
- 门店关联通道数、成员最近登录时间
- GB28181 接入密钥查看/重置、告警推送渠道、录像存储策略
- 邀请团队成员

补齐后端后在 `real.js` 中添加对应函数即可，页面代码无需改动。

> ⚠️ **本目录未纳入 CI。** 上线前必须逐接口联调，并为 tenant/ops 补齐构建流水线。
```

同时删除原 README 中「演示账号：`admin` / `admin123`」一句 —— 后端 `PasswordPolicy` 要求密码 10-72 位且含字母数字，该口令无法通过校验，且原 README 自身已标注禁止在真实环境使用。

- [ ] **Step 6: 提交**

```bash
git add frontend-tenant/README.md
git commit -m "docs(tenant): 更新 README 说明 mock 开关与后端接口缺口"
```

- [ ] **Step 7: 最终确认工作区状态**

Run: `git status --short && git log --oneline -14`

Expected: 工作区干净；本轮提交在归档提交 `5a47812` 之后，共约 12 个提交。

---

## 完成标准

1. `npm run build` 通过（改动前必然失败）
2. 11 个页面全部可访问，与原型视觉一致
3. `VITE_USE_MOCK=true` 时全部功能可演示；`=false` 时后端缺口如实提示，不假装成功
4. 后端缺口清单记录在 `README.md` 与本计划中，B4/B5 补齐后可直接接上

## 后续批次（不在本计划范围）

| 批次 | 内容 | 阻塞点 |
|---|---|---|
| B2 | 门店/设备关联接口 + `sys_user.last_login_at` 字段 + Flyway V5 | 无 |
| B3 | 系统设置接口 + 监控指标采集（NVR 健康 / 云存用量 / 推流延迟） | 无 |
| B4 | 租户自助注册 + 短信验证码 + 找回密码 | 短信网关选型与密钥 |
| B5 | 云台 PTZ + 邀请成员 | WVP PTZ 接口文档、短信网关 |
