-- notify service tables

CREATE TABLE IF NOT EXISTS notify_template (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT,
    code            VARCHAR(64)  NOT NULL,
    channel         VARCHAR(16)  NOT NULL,
    title_tpl       VARCHAR(256),
    body_tpl        TEXT         NOT NULL,
    status          SMALLINT     NOT NULL DEFAULT 1,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_notify_tpl UNIQUE (tenant_id, code, channel)
);

CREATE TABLE IF NOT EXISTS notify_message (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT       NOT NULL,
    user_id         BIGINT,
    template_code   VARCHAR(64),
    title           VARCHAR(256) NOT NULL,
    body            TEXT         NOT NULL,
    level           VARCHAR(16)  NOT NULL DEFAULT 'INFO',
    biz_type        VARCHAR(32),
    biz_id          VARCHAR(64),
    payload_json    TEXT,
    read_flag       SMALLINT     NOT NULL DEFAULT 0,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_notify_msg_user ON notify_message (tenant_id, user_id, read_flag, id DESC);
CREATE INDEX IF NOT EXISTS idx_notify_msg_biz ON notify_message (tenant_id, biz_type, biz_id);

CREATE TABLE IF NOT EXISTS notify_delivery (
    id              BIGSERIAL PRIMARY KEY,
    message_id      BIGINT       NOT NULL,
    tenant_id       BIGINT       NOT NULL,
    user_id         BIGINT,
    channel         VARCHAR(16)  NOT NULL,
    target          VARCHAR(256),
    status          VARCHAR(16)  NOT NULL,
    try_count       INT          NOT NULL DEFAULT 0,
    error_msg       VARCHAR(512),
    sent_at         TIMESTAMP,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_notify_delivery_msg ON notify_delivery (message_id);
CREATE INDEX IF NOT EXISTS idx_notify_delivery_status ON notify_delivery (status, created_at);

CREATE TABLE IF NOT EXISTS notify_preference (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT       NOT NULL,
    user_id         BIGINT       NOT NULL,
    channel         VARCHAR(16)  NOT NULL,
    enabled         SMALLINT     NOT NULL DEFAULT 1,
    quiet_start     VARCHAR(8),
    quiet_end       VARCHAR(8),
    updated_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_notify_pref UNIQUE (tenant_id, user_id, channel)
);

CREATE TABLE IF NOT EXISTS notify_device_token (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT       NOT NULL,
    user_id         BIGINT       NOT NULL,
    platform        VARCHAR(16)  NOT NULL,
    push_token      VARCHAR(512) NOT NULL,
    status          SMALLINT     NOT NULL DEFAULT 1,
    updated_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_notify_device UNIQUE (user_id, platform, push_token)
);

INSERT INTO notify_template (tenant_id, code, channel, title_tpl, body_tpl, status)
VALUES
 (NULL, 'ALARM_CREATED', 'IN_APP', '设备告警', '通道 ${channelId} 触发 ${alarmType}', 1),
 (NULL, 'ALARM_CREATED', 'WS',     '设备告警', '通道 ${channelId} 触发 ${alarmType}', 1),
 (NULL, 'ALARM_CREATED', 'SMS',    NULL,      '【VSaaS】通道${channelId}告警:${alarmType}', 1),
 (NULL, 'BILL_OVERDUE',  'IN_APP', '账单逾期', '租户账单 ${billMonth} 已逾期，请尽快缴费', 1),
 (NULL, 'BILL_OVERDUE',  'SMS',    NULL,      '【VSaaS】您的账单${billMonth}已逾期', 1)
ON CONFLICT DO NOTHING;
