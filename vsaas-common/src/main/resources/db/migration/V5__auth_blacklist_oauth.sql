-- auth blacklist + oauth binding

CREATE TABLE IF NOT EXISTS auth_blacklist (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT,
    subject_type    VARCHAR(16)  NOT NULL,
    subject_value   VARCHAR(128) NOT NULL,
    reason          VARCHAR(256),
    status          SMALLINT     NOT NULL DEFAULT 1,
    expire_at       TIMESTAMP,
    created_by      BIGINT,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_auth_blacklist_active
    ON auth_blacklist (subject_type, subject_value)
    WHERE status = 1;

CREATE INDEX IF NOT EXISTS idx_auth_blacklist_lookup
    ON auth_blacklist (subject_type, subject_value, status);

CREATE TABLE IF NOT EXISTS auth_oauth_binding (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT       NOT NULL,
    user_id         BIGINT       NOT NULL,
    provider        VARCHAR(32)  NOT NULL,
    open_id         VARCHAR(128) NOT NULL,
    union_id        VARCHAR(128),
    nickname        VARCHAR(128),
    avatar_url      VARCHAR(512),
    raw_profile     TEXT,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_oauth_provider_openid UNIQUE (provider, open_id)
);

CREATE INDEX IF NOT EXISTS idx_oauth_user ON auth_oauth_binding (user_id);
CREATE INDEX IF NOT EXISTS idx_oauth_tenant ON auth_oauth_binding (tenant_id, provider);
