-- 安全与计费加固迁移（幂等，可重复执行）

-- 1) 令牌版本：登出/改密后使旧 refresh token 失效
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS token_version INT NOT NULL DEFAULT 0;

-- 2) 同一租户同一月份只能有一张账单，防止并发/重复生成
CREATE UNIQUE INDEX IF NOT EXISTS uq_bill_tenant_month ON billing_bill(tenant_id, bill_month);

-- 3) 支付单：回调幂等与对账依据
CREATE TABLE IF NOT EXISTS billing_pay_order (
    id            BIGSERIAL PRIMARY KEY,
    tenant_id     BIGINT NOT NULL,
    bill_id       BIGINT NOT NULL,
    out_trade_no  VARCHAR(64) NOT NULL UNIQUE,
    provider      VARCHAR(16) NOT NULL,
    amount        DECIMAL(12,2) NOT NULL,
    status        SMALLINT NOT NULL DEFAULT 0,
    trade_no      VARCHAR(64),
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    paid_at       TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_pay_order_bill ON billing_pay_order(bill_id);
CREATE INDEX IF NOT EXISTS idx_pay_order_tenant ON billing_pay_order(tenant_id);

-- 4) 常用查询索引（列表、过期清理、离线检测）
CREATE INDEX IF NOT EXISTS idx_alarm_tenant_time ON alarm_record(tenant_id, alarm_time DESC);
CREATE INDEX IF NOT EXISTS idx_record_file_tenant_ch_time ON record_file(tenant_id, channel_id, start_time);
CREATE INDEX IF NOT EXISTS idx_usage_tenant_time ON billing_usage(tenant_id, usage_time);
CREATE INDEX IF NOT EXISTS idx_sys_user_role_user ON sys_user_role(user_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_user_role ON sys_user_role(user_id, role_id);
