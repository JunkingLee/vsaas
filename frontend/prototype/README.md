# Web 管理端视觉原型 v1

静态 HTML，用于评审信息架构与视觉风格，**不接后端**。

## 预览

```bash
open frontend/prototype/index.html
# 或
npx --yes serve frontend/prototype -p 5175
```

## 页面

| 文件 | 说明 |
|------|------|
| index.html | 原型目录 |
| login.html | 登录 |
| dashboard.html | 工作台 |
| devices.html | 设备 |
| live.html | 预览 |
| playback.html | 回放 |
| alarms.html | 告警 |
| billing.html | 计费 |
| users.html | 用户 |

## 设计要点

- 深色控制台（运维/监控场景）
- 主色蓝 `#3B82F6`，侧栏固定导航
- 指标卡片 + 中等密度表格 + 状态徽章
- 确认后按此风格重构 Vue3 + Element Plus 正式页
