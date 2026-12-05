# 前端说明（方案 A：双 Web）

| 工程 | 对象 | 端口 | 说明 |
|------|------|------|------|
| **frontend-tenant** | 客户 / 租户用户 | 3100 | 监控中心：设备、预览、回放、告警、账单 |
| **frontend-ops** | 平台运维 | 3200 | 运维台：租户、套餐、全局账单、巡检 |
| frontend/ | 历史单体 | — | 逐步废弃，请使用上述两套 |
| docs/design/ | 静态原型与设计系统 | — | 视觉参考，见 [docs/design/README.md](../docs/design/README.md) |

```bash
cd frontend-tenant && npm i && npm run dev
cd frontend-ops && npm i && npm run dev
```
