# VSaaS 运维台（平台 Ops）

面向**内部运维 / 平台管理员**：租户、套餐、全局账单、设备巡检、系统状态。

- 端口：`3200`
- 风格：深色控制台
- 与 `frontend-tenant` 分离

```bash
cd frontend-ops
npm install
npm run dev
```

生产建议：独立域名 + 仅内网/VPN。
