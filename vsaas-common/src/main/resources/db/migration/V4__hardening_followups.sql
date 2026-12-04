-- 商用加固补充迁移（幂等，可重复执行）

-- 1) refresh token 轮换：记录当前唯一有效的 refresh token 标识（jti）。
--    每次刷新都会换新 jti，旧令牌重放即失效，可发现并阻断被盗 refresh token。
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS refresh_jti VARCHAR(64);

-- 2) 修正历史菜单种子数据中的错别字
UPDATE sys_menu SET menu_name = '角色管理' WHERE menu_name = '觙色管理';

-- 3) 套餐绑定查询索引（配额、计费均按 tenant_id + status 查询）
CREATE INDEX IF NOT EXISTS idx_tenant_package_tenant ON billing_tenant_package(tenant_id, status);
