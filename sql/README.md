# VSaaS 数据库初始化

生产与测试环境的 schema 由 **Flyway 自动迁移**：脚本位于 `vsaas-common/src/main/resources/db/migration/`，
所有带数据源的服务（auth / tenant / user / device / record / alarm / billing）启动时都会执行，
已有库通过 `baseline-on-migrate` 自动接管，无需手工干预。

| 版本 | 内容 |
| --- | --- |
| V1 | 全量基线（等价于 `sql/01` + `sql/02`，不含演示数据） |
| V2 | 审计表 `sys_audit_log` + 分布式锁 `shedlock` |
| V3 | 安全与计费加固（`token_version`、`billing_pay_order`、账单唯一索引、常用索引） |
| V4 | refresh token 轮换字段 `refresh_jti`、菜单种子错别字修正、套餐绑定索引 |

本目录脚本仅用于**手工初始化 / 本地开发**（`docker-compose.yml`、`docker-compose.full.yml`、
`docker-compose.release.yml` 的 initdb 挂载），执行顺序：

```bash
psql -U vsaas -d vsaas -f sql/01-schema-core.sql
psql -U vsaas -d vsaas -f sql/02-schema-billing-rbac.sql
psql -U vsaas -d vsaas -f sql/03-schema-security.sql
# 仅本地演示：psql -U vsaas -d vsaas -f sql/seed-demo.sql
```

演示账号 `admin` / `admin123` 只存在于 `seed-demo.sql`，**生产禁止导入**；
生产首个平台管理员由 auth 服务按 `VSAAS_BOOTSTRAP_ADMIN_PASSWORD` 创建。
