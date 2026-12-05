---
name: "vSaaS — 连锁门店视频云平台设计系统"
description: "参考 Apple Human Interface Guidelines（HIG）的极简亮色 SaaS 设计系统，以浅灰分组底色、纯白卡片、Apple 系统蓝与大圆角为核心。"
---

## Overview

vSaaS 采用参考 **Apple Human Interface Guidelines（HIG）** 的现代极简风格：以经典的 Apple 浅灰（`#F5F5F7`）作为分组底色，纯白卡片配合极细分割线与柔和圆角自然浮现，主操作与导航激活态采用克制的 Apple 系统蓝，让多门店视频监控与设备运维界面如原生桌面/iOS 应用般直观、通透、低干扰。

## Colors

以 Apple 系统蓝（System Blue）作为唯一主交互与导航激活色，搭配中性浅灰分组背景（`#F5F5F7`）与纯白内容卡片（`#FFFFFF`），状态色严格遵循 Apple 语义规范（绿=在线、橙=高延迟警告、红=离线/严重告警）。所有前景与背景均满足 WCAG AA 对比度标准。

```yaml
colors:
  success: "#1E7E34"
  on-success: "#FFFFFF"
  success-container: "#E3F5E8"
  on-success-container: "#0F5123"
  warning: "#9F4800"
  on-warning: "#FFFFFF"
  warning-container: "#FFF0E0"
  on-warning-container: "#662E00"
  light:
    primary: "#005EC4"
    on-primary: "#FFFFFF"
    primary-container: "#0071E3"
    on-primary-container: "#F7FBFF"
    secondary: "#005EC4"
    on-secondary: "#FFFFFF"
    secondary-container: "#E5F1FF"
    on-secondary-container: "#003B7D"
    tertiary: "#5E5CE6"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#ECEBFF"
    on-tertiary-container: "#2C2A8A"
    error: "#C41222"
    on-error: "#FFFFFF"
    error-container: "#FFE5E7"
    on-error-container: "#8B000E"
    background: "#F5F5F7"
    on-background: "#1D1D1F"
    surface: "#F5F5F7"
    surface-dim: "#E5E5EA"
    surface-bright: "#FFFFFF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F2F2F7"
    surface-container: "#E5E5EA"
    surface-container-high: "#D1D1D6"
    surface-container-highest: "#C7C7CC"
    on-surface: "#1D1D1F"
    surface-variant: "#E5F1FF"
    on-surface-variant: "#515154"
    outline: "#6E6E73"
    outline-variant: "#D2D2D7"
    inverse-surface: "#1D1D1F"
    inverse-on-surface: "#F5F5F7"
    inverse-primary: "#66A9FF"
    shadow: "#000000"
    scrim: "#000000"
  dark:
    primary: "#66A9FF"
    on-primary: "#002B5C"
    primary-container: "#0A84FF"
    on-primary-container: "#1F1F1F"
    secondary: "#66A9FF"
    on-secondary: "#002B5C"
    secondary-container: "#0A84FF"
    on-secondary-container: "#1F1F1F"
    tertiary: "#9D9BFF"
    on-tertiary: "#1E1C66"
    tertiary-container: "#5E5CE6"
    on-tertiary-container: "#FFFFFF"
    error: "#FF6961"
    on-error: "#5C0009"
    error-container: "#8B000E"
    on-error-container: "#FFE5E7"
    background: "#1C1C1E"
    on-background: "#F5F5F7"
    surface: "#1C1C1E"
    surface-dim: "#141416"
    surface-bright: "#2C2C2E"
    surface-container-lowest: "#141416"
    surface-container-low: "#2C2C2E"
    surface-container: "#3A3A3C"
    surface-container-high: "#48484A"
    surface-container-highest: "#636366"
    on-surface: "#F5F5F7"
    surface-variant: "#2C2C2E"
    on-surface-variant: "#AEAEB2"
    outline: "#8E8E93"
    outline-variant: "#3A3A3C"
    inverse-surface: "#F5F5F7"
    inverse-on-surface: "#1D1D1F"
    inverse-primary: "#005EC4"
    shadow: "#000000"
    scrim: "#000000"
```

## Typography

采用 **Plus Jakarta Sans** 作为展示与标题字体，**Inter** 作为正文与界面控件字体，**JetBrains Mono** 用于设备编号、IP 地址、流媒体延迟（ms）、云存容量等技术参数展示（配合 `tabular-nums` 保证数字对齐）。字号遵循约 1.25 的紧凑比例尺。

```yaml
typography:
  display-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 44px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 36px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 32px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: -0.15px
  title-lg:
    fontFamily: "Inter"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  title-md:
    fontFamily: "Inter"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Inter"
    fontSize: 15px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Inter"
    fontSize: 13px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Inter"
    fontSize: 13px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Inter"
    fontSize: 11px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
  mono-md:
    fontFamily: "JetBrains Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0px
```

## Layout & Spacing

采用 **Compact NOC（紧凑运维密度）** 布局模型：左侧固定宽度导航栏（224px）配合主工作区 12 列流式网格，卡片间距保持在 `12px–16px` 之间，让单屏能够同时呈现 4 项核心健康指标与 6 路摄像机状态网格而不显拥挤。所有间距严格基于 `4px` 基准步长。

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 24px
  page-margin: 20px
```

## Elevation & Depth

采用 **Soft Modular（柔和模块化）** 层级策略：以 `surface`（`#FAF9F7`）为画布底色，功能卡片使用 `surface-container-lowest`（`#FFFFFF`）搭配 `1px` 低对比度细边框（`outline-variant`）与极轻的环境投影（`0 1px 3px rgba(26,28,27,0.04)`），避免厚重阴影或高对比粗边框造成视觉噪点。

## Shapes

参考 Apple 连续圆角（Squircle）比例：卡片容器使用 `16px`（`rounded-md`）舒展圆角，按钮、输入框与导航选项使用 `10px`（`rounded-DEFAULT`）圆角，视频预览框使用 `6px`（`rounded-sm`）圆角，状态徽章与筛选胶囊使用全圆角 `9999px`（`rounded-full`）。

```yaml
rounded:
  sm: 6px
  DEFAULT: 10px
  md: 16px
  lg: 20px
  full: 9999px
```

## Motion & Micro-interaction

动效克制且响应迅速。按钮、标签切换等局部状态反馈在 `100ms` 内完成；抽屉或模态层进入使用 `220ms` 减速曲线，退出使用 `150ms` 加速曲线。实时监控画面与数据指标不做装饰性循环动画，严格遵循 `prefers-reduced-motion`。

```yaml
motion:
  state-change:
    duration: 100ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 220ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **语气风格**：清晰、务实、直接。面向连锁店主，使用通俗易懂的运维表达（如“设备在线率”、“云存剩余”、“延迟 42ms”），避免堆砌晦涩的底层协议缩写。
- **操作文案**：按钮与操作统一使用“动词 + 对象”格式（如“接入新设备”、“刷新流状态”、“查看异常回放”），不使用“确定”、“提交”等泛化词。
- **空状态与异常**：当设备离线时明确给出原因与下一步建议（例如“NVR 网关心跳超时 · 建议检查门店路由器供电”）。
- **数字与时间**：所有延迟、在线率、存储容量与时间戳均使用等宽数字（`tabular-nums`），日期格式统一为 `MM-DD HH:mm:ss`。

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Searchbar** → `@components/searchbar.html` — `searchbar-standard`, `searchbar-with-suggestions`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
