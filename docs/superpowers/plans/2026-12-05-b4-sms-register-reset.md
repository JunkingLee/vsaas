# B4：短信验证码 + 找回密码 + 租户自助注册 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为后端补齐短信验证码、找回/重置密码、租户自助注册三个公开接口，让 frontend-tenant 的 `Register.vue` 与 `ForgotPassword.vue` 在 `VITE_USE_MOCK=false` 时能真正跑通。

**Architecture:** 验证码存 Redis（原生 TTL），经 `SmsSender` 接口下发；当前实现为 `LogSmsSender`（降级模式，写日志），预留真实网关实现位。三个接口都在 `vsaas-auth`，均无需登录，因此必须防刷、防枚举、fail-closed。

**Tech Stack:** Spring Boot 3、MyBatis-Plus、JWT（jjwt）、Spring Data Redis（**新增依赖**）、Flyway、BCrypt。

---

## 背景与现状

### 后端现状（已核对）

- `vsaas-auth` 现有：`AuthController`（login / refresh / logout / me / password）、`LoginAttemptService`（**单实例内存**限流）、`AdminBootstrapRunner`、`SysUserMapper`
- `vsaas-common` **没有** `spring-boot-starter-data-redis` 依赖，全仓库 Java 代码从未使用过 Redis
- `docker/docker-compose.full.yml` 有 `redis:7-alpine`（端口 6379），但**没有任何 Spring 配置**（无 `spring.data.redis.*`、无环境变量）
- `SecurityProperties.publicPaths` 当前放行：`/api/auth/login`、`/api/auth/refresh`、`/api/srs/**`、`/ws/**`、`/api/billing/pay/notify/**`、`/error`、`/actuator/*`
- `PasswordPolicy.check`：10–72 位、需同时含字母和数字、拒绝常见弱口令
- `AuthController.changePassword` 的会话作废做法：`token_version = COALESCE(token_version,0) + 1` + `refresh_jti = NULL`
- 迁移文件在 `vsaas-common/src/main/resources/db/migration/`，当前到 V4；Flyway `baseline-on-migrate: true`、`baseline-version: 1`
- `POST /api/tenant/onboard` 是 `PLATFORM_ADMIN` 专用，租户无法调用

### 已确认的决策

| 决策 | 结论 |
|---|---|
| 降级模式 | 验证码随机生成并写日志；`SmsSender` 做成接口，预留真实网关实现 |
| 验证码存储 | Redis |
| prod 安全 | `prod` profile 下若 `vsaas.sms.mode=log` 则**启动失败**（fail-closed） |

### 不在本计划范围

- **支付衔接**（原型 02 第 3 步「支付与初始化」）—— 需先定「试用开通」还是「注册订单走现有支付链路」，本计划实现的是**注册即开通 7 天试用**（免支付）
- 真实短信网关对接（预留接口，不实现）
- B5 的云台 PTZ、邀请成员

---

## 安全设计（公开接口，必须逐条落实）

### 1. 防账号枚举

- `POST /api/auth/sms/send`：无论手机号是否绑定账号，**一律返回成功**且响应体相同。只有当手机号确实绑定了账号时才真正生成验证码。
- `POST /api/auth/password/reset`：验证码错误、用户不存在、租户编码不匹配 —— **统一返回同一句「验证码错误或已过期」**，不区分具体原因。
- `POST /api/auth/register`：租户编码是否已被占用**必须**明确报错（否则无法注册），但管理员手机号是否已注册**不**暴露。

### 2. 验证码只存哈希

Redis 中存 `SHA-256(验证码 + 手机号 + 用途)`，不存明文。日志泄露也无法反查（6 位数字空间 10^6，且加了 per-purpose salt 语义）。

### 3. 单次有效 + 次数限制

- 验证码 5 分钟过期（Redis TTL）
- 每个手机号同一用途同时只有 1 个有效验证码（发新码即覆盖旧码）
- 校验失败 5 次即作废该验证码，需重新发送
- 发送冷却 60 秒（同一手机号同一用途）

### 4. 限流

复用 `LoginAttemptService` 的双维度模式（按手机号 + 按 IP），但需新建独立计数，避免与登录计数互相干扰。

> **已知局限**：`LoginAttemptService` 是单实例内存实现，多实例部署需在网关层（APISIX limit-count）补限流。本计划沿用该模式并同样在注释中标注。

### 5. 重置密码后作废全部会话

与 `changePassword` 一致：`token_version + 1` + `refresh_jti = NULL`。否则攻击者持有的旧 refresh token 仍可续期。

### 6. fail-closed

`SmsSender` 的 `log` 实现必须在 `prod` profile 下拒绝启动。

---

## 新增接口

| 方法 | 路径 | 鉴权 | 说明 |
|---|---|---|---|
| POST | `/api/auth/sms/send` | 公开 | 发送验证码，body `{ phone, purpose }`，purpose ∈ `register` / `reset` |
| POST | `/api/auth/password/reset` | 公开 | 找回密码，body `{ tenantCode?, phone, code, newPassword }` |
| POST | `/api/auth/register` | 公开 | 租户自助注册，body `{ tenantName, adminPhone, code, adminPassword, channels }` |

`SecurityProperties.publicPaths` 需新增：`/api/auth/sms/send`、`/api/auth/password/reset`、`/api/auth/register`。

### 响应结构

统一 `Result<T>`。`sms/send` 与 `register` 的 data 返回**最小信息**（不发任何账号存在性信号）：

```json
{ "code": 200, "msg": "ok", "data": { "expiresIn": 300 } }
```

`register` 成功后返回租户编码，供前端跳转登录页预填：

```json
{ "code": 200, "msg": "ok", "data": { "tenantCode": "TEN-2048" } }
```

---

## 文件结构

```
vsaas-common/
├── pom.xml                                    改：新增 spring-boot-starter-data-redis
└── src/main/java/com/vsaas/common/
    └── security/SecurityProperties.java       改：publicPaths 增加 3 条

vsaas-auth/
├── pom.xml                                    不变（依赖 vsaas-common）
└── src/main/java/com/vsaas/auth/
    ├── controller/AuthController.java         改：新增 3 个接口方法
    ├── controller/SmsController.java          新：/api/auth/sms/send
    ├── service/SmsCodeService.java            新：Redis 存取、哈希、过期、次数限制
    ├── service/SmsSender.java                 新：接口
    ├── service/LogSmsSender.java              新：降级实现（写日志）
    ├── service/RegisterService.java           新：租户自助注册（事务）
    ├── service/SmsRateLimiter.java            新：发送限流
    ├── config/SmsProperties.java              新：配置属性
    ├── config/SmsModeGuard.java               新：prod + log 模式则启动失败
    ├── config/RedisConfig.java                新：StringRedisTemplate
    └── dto/                                   新：请求体
        ├── SmsSendRequest.java
        ├── ResetPasswordRequest.java
        └── RegisterRequest.java
└── src/main/resources/application.yml         改：新增 spring.data.redis 与 vsaas.sms

vsaas-common/src/main/resources/db/migration/
└── V5__self_service_register.sql              新：试用开通所需字段（若需要）
```

---

## Task 1: 引入 Redis 依赖与配置

**Files:**
- Modify: `vsaas-common/pom.xml`
- Create: `vsaas-auth/src/main/java/com/vsaas/auth/config/RedisConfig.java`
- Modify: `vsaas-auth/src/main/resources/application.yml`

- [ ] **Step 1: vsaas-common/pom.xml 新增 Redis 依赖**

在 `<dependencies>` 内、`spring-boot-starter-jdbc` 之后新增：

```xml
            <dependency>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-starter-data-redis</artifactId>
            </dependency>
```

版本由父 pom 的 `spring-boot-dependencies` 管理，不写 `<version>`。

- [ ] **Step 2: 验证依赖可解析**

Run: `cd /d/workspace/vsaas && mvn -q -pl vsaas-common -am dependency:tree -Dincludes=org.springframework.boot:spring-boot-starter-data-redis 2>&1 | tail -5`

Expected: 输出包含 `spring-boot-starter-data-redis` 且无 `BUILD FAILURE`。

- [ ] **Step 3: 创建 RedisConfig.java**

```java
package com.vsaas.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * 验证码存储用 StringRedisTemplate：键值都是字符串，避免引入序列化配置。
 * 只在 vsaas-auth 声明，其他服务暂不需要 Redis。
 */
@Configuration
public class RedisConfig {

    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory factory) {
        return new StringRedisTemplate(factory);
    }
}
```

- [ ] **Step 4: application.yml 新增 Redis 配置**

在 `spring:` 下、`flyway:` 之后新增：

```yaml
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:}
      database: ${REDIS_DB:0}
      timeout: 2s
```

- [ ] **Step 5: 更新 docker compose 的 auth 服务环境变量**

在 `docker/docker-compose.full.yml` 的 `auth` 服务 `environment` 中新增：

```yaml
      REDIS_HOST: redis
      REDIS_PORT: 6379
```

- [ ] **Step 6: 提交**

```bash
git add vsaas-common/pom.xml vsaas-auth/src/main/java/com/vsaas/auth/config/RedisConfig.java vsaas-auth/src/main/resources/application.yml docker/docker-compose.full.yml
git commit -m "build(auth): 引入 spring-boot-starter-data-redis 并配置连接"
```

---

## Task 2: SmsSender 接口与降级实现

**Files:**
- Create: `vsaas-auth/src/main/java/com/vsaas/auth/service/SmsSender.java`
- Create: `vsaas-auth/src/main/java/com/vsaas/auth/service/LogSmsSender.java`
- Create: `vsaas-auth/src/main/java/com/vsaas/auth/config/SmsProperties.java`
- Create: `vsaas-auth/src/main/java/com/vsaas/auth/config/SmsModeGuard.java`
- Modify: `vsaas-auth/src/main/resources/application.yml`

- [ ] **Step 1: 创建 SmsProperties.java**

```java
package com.vsaas.auth.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "vsaas.sms")
public class SmsProperties {
    /**
     * 下发方式：log（降级，写日志）| 后续可扩展 aliyun / tencent。
     * prod profile 下配成 log 会被 SmsModeGuard 拒绝启动。
     */
    private String mode = "log";
    /** 验证码有效期（秒） */
    private int ttlSeconds = 300;
    /** 同一手机号同一用途的发送冷却（秒） */
    private int cooldownSeconds = 60;
    /** 单个验证码的最大校验失败次数，超过即作废 */
    private int maxAttempts = 5;
}
```

- [ ] **Step 2: 创建 SmsSender.java**

```java
package com.vsaas.auth.service;

/**
 * 短信下发接口。当前只有 LogSmsSender（降级模式）。
 * 对接真实网关时新增实现类并按 vsaas.sms.mode 条件装配，业务代码无需改动。
 */
public interface SmsSender {

    /**
     * @param phone   接收手机号
     * @param code    验证码明文（仅在本次调用内存在，不得落库或写日志以外的地方）
     * @param purpose 用途：register / reset
     */
    void send(String phone, String code, String purpose);

    /** 实现标识，用于启动日志与健康检查 */
    String mode();
}
```

- [ ] **Step 3: 创建 LogSmsSender.java**

```java
package com.vsaas.auth.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 降级实现：把验证码写进服务端日志。
 *
 * 风险：拿到日志即可重置任意账号密码。日志必须仅运维可见。
 * prod profile 下由 SmsModeGuard 拒绝启动，不允许带入生产。
 */
@Slf4j
@Component
public class LogSmsSender implements SmsSender {

    @Override
    public void send(String phone, String code, String purpose) {
        log.warn("[SMS-LOG-MODE] purpose={} phone={} code={} —— 降级模式，验证码仅写日志，严禁生产环境使用",
                purpose, maskPhone(phone), code);
    }

    @Override
    public String mode() {
        return "log";
    }

    /** 手机号脱敏：138****0001 */
    static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) return "***";
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
```

- [ ] **Step 4: 创建 SmsModeGuard.java**

```java
package com.vsaas.auth.config;

import com.vsaas.auth.service.SmsSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * fail-closed：prod profile 下若短信处于降级模式，拒绝服务就绪。
 *
 * 用 ApplicationReadyEvent 而非 @PostConstruct：此时 SmsSender 已完成装配，
 * 能同时校验配置值与实际生效的实现类。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SmsModeGuard {

    private final SmsProperties props;
    private final SmsSender sender;
    private final Environment env;

    @EventListener(ApplicationReadyEvent.class)
    public void verify() {
        boolean prod = Arrays.asList(env.getActiveProfiles()).contains("prod");
        if (prod && "log".equals(props.getMode())) {
            throw new IllegalStateException(
                    "拒绝启动：prod profile 下 vsaas.sms.mode 不能为 log（降级模式会把验证码写进日志）。"
                            + "请配置真实短信网关，或确认当前不是生产环境。");
        }
        log.info("短信下发方式已启用: configured={} effective={}", props.getMode(), sender.mode());
    }
}
```

- [ ] **Step 5: application.yml 新增 vsaas.sms 配置**

在 `vsaas:` 下、`hook:` 之后新增：

```yaml
  sms:
    # log = 降级模式，验证码写服务端日志。prod profile 下该值会使启动失败。
    mode: ${VSAAS_SMS_MODE:log}
    ttl-seconds: 300
    cooldown-seconds: 60
    max-attempts: 5
```

- [ ] **Step 6: 验证编译**

Run: `cd /d/workspace/vsaas && mvn -q -pl vsaas-auth -am compile 2>&1 | tail -10`

Expected: 无 `BUILD FAILURE`。

- [ ] **Step 7: 提交**

```bash
git add vsaas-auth/src/main/java/com/vsaas/auth/service/SmsSender.java vsaas-auth/src/main/java/com/vsaas/auth/service/LogSmsSender.java vsaas-auth/src/main/java/com/vsaas/auth/config/SmsProperties.java vsaas-auth/src/main/java/com/vsaas/auth/config/SmsModeGuard.java vsaas-auth/src/main/resources/application.yml
git commit -m "feat(auth): 新增 SmsSender 接口与日志降级实现，prod 下 fail-closed"
```

---

## Task 3: 验证码存储与校验（SmsCodeService）

**Files:**
- Create: `vsaas-auth/src/main/java/com/vsaas/auth/service/SmsCodeService.java`
- Create: `vsaas-auth/src/main/java/com/vsaas/auth/service/SmsRateLimiter.java`
- Create: `vsaas-auth/src/main/java/com/vsaas/auth/dto/SmsSendRequest.java`

- [ ] **Step 1: 创建 SmsSendRequest.java**

```java
package com.vsaas.auth.dto;

import lombok.Data;

@Data
public class SmsSendRequest {
    /** 手机号 */
    private String phone;
    /** 用途：register | reset */
    private String purpose;
}
```

- [ ] **Step 2: 创建 SmsRateLimiter.java**

```java
package com.vsaas.auth.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 验证码发送限流：按手机号与按来源 IP 两个维度分别计数。
 *
 * 与 LoginAttemptService 同为内存实现，单实例有效；多实例部署请在网关层
 * （APISIX limit-count）同时限流。
 */
@Component
public class SmsRateLimiter {

    static final int MAX_PER_PHONE = 5;
    static final int MAX_PER_IP = 20;
    static final long WINDOW_MS = 60 * 60 * 1000L;
    private static final int MAX_ENTRIES = 50_000;

    private static final class Counter {
        int count;
        long windowStart;
    }

    private final ConcurrentHashMap<String, Counter> counters = new ConcurrentHashMap<>();

    /** 返回 true 表示当前被限流 */
    public boolean isLimited(String phone, String ip) {
        return over("p:" + phone, MAX_PER_PHONE) || over("i:" + ip, MAX_PER_IP);
    }

    public void record(String phone, String ip) {
        if (counters.size() > MAX_ENTRIES) evictExpired();
        bump("p:" + phone);
        bump("i:" + ip);
    }

    private boolean over(String key, int max) {
        Counter c = counters.get(key);
        if (c == null) return false;
        synchronized (c) {
            if (System.currentTimeMillis() - c.windowStart > WINDOW_MS) return false;
            return c.count >= max;
        }
    }

    private void bump(String key) {
        Counter c = counters.computeIfAbsent(key, k -> new Counter());
        synchronized (c) {
            long now = System.currentTimeMillis();
            if (now - c.windowStart > WINDOW_MS) {
                c.windowStart = now;
                c.count = 0;
            }
            c.count++;
        }
    }

    private void evictExpired() {
        long now = System.currentTimeMillis();
        counters.entrySet().removeIf(e -> now - e.getValue().windowStart > WINDOW_MS);
    }
}
```

- [ ] **Step 3: 创建 SmsCodeService.java**

```java
package com.vsaas.auth.service;

import com.vsaas.auth.config.SmsProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;

/**
 * 验证码的生成、存储与校验。
 *
 * 安全约定：
 * - Redis 中只存 SHA-256(用途:手机号:验证码)，不存明文
 * - 同一手机号同一用途同时只有 1 个有效码，发新码即覆盖
 * - 校验失败累计达上限即作废，需重新发送
 * - 校验成功后立即删除（单次有效）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmsCodeService {

    public static final String PURPOSE_REGISTER = "register";
    public static final String PURPOSE_RESET = "reset";

    private final StringRedisTemplate redis;
    private final SmsProperties props;
    private final SmsSender sender;
    private final SmsRateLimiter limiter;
    private final SecureRandom random = new SecureRandom();

    private static String codeKey(String purpose, String phone) {
        return "vsaas:sms:code:" + purpose + ":" + phone;
    }

    private static String attemptsKey(String purpose, String phone) {
        return "vsaas:sms:attempts:" + purpose + ":" + phone;
    }

    private static String cooldownKey(String purpose, String phone) {
        return "vsaas:sms:cooldown:" + purpose + ":" + phone;
    }

    /** 校验用途取值，非法用途直接拒绝，避免键空间被任意字符串撑爆 */
    public static void checkPurpose(String purpose) {
        if (!PURPOSE_REGISTER.equals(purpose) && !PURPOSE_RESET.equals(purpose)) {
            throw new com.vsaas.common.core.BusinessException(400, "验证码用途不合法");
        }
    }

    /**
     * 生成并下发验证码。
     *
     * @return 验证码明文，仅供调用方在本次请求内使用；调用方不得记录或返回给客户端
     */
    public String issue(String phone, String purpose, String ip) {
        checkPurpose(purpose);
        if (limiter.isLimited(phone, ip)) {
            throw new com.vsaas.common.core.BusinessException(429, "验证码发送过于频繁，请稍后再试");
        }
        if (Boolean.TRUE.equals(redis.hasKey(cooldownKey(purpose, phone)))) {
            throw new com.vsaas.common.core.BusinessException(429, "验证码发送过于频繁，请稍后再试");
        }

        String code = String.format("%06d", random.nextInt(1_000_000));
        redis.opsForValue().set(codeKey(purpose, phone), hash(purpose, phone, code),
                Duration.ofSeconds(props.getTtlSeconds()));
        redis.delete(attemptsKey(purpose, phone));
        redis.opsForValue().set(cooldownKey(purpose, phone), "1",
                Duration.ofSeconds(props.getCooldownSeconds()));
        limiter.record(phone, ip);

        sender.send(phone, code, purpose);
        return code;
    }

    /**
     * 校验验证码。成功即消费（单次有效）。
     * 失败原因不区分，统一返回 false，由调用方给出不泄露账号信息的提示。
     */
    public boolean verify(String phone, String purpose, String code) {
        checkPurpose(purpose);
        String stored = redis.opsForValue().get(codeKey(purpose, phone));
        if (stored == null) {
            return false;
        }
        String attemptsKey = attemptsKey(purpose, phone);
        String attemptsStr = redis.opsForValue().get(attemptsKey);
        int attempts = attemptsStr == null ? 0 : Integer.parseInt(attemptsStr);
        if (attempts >= props.getMaxAttempts()) {
            invalidate(purpose, phone);
            return false;
        }

        if (!constantTimeEquals(stored, hash(purpose, phone, code))) {
            redis.opsForValue().increment(attemptsKey);
            redis.expire(attemptsKey, Duration.ofSeconds(props.getTtlSeconds()));
            return false;
        }
        // 成功：单次有效
        invalidate(purpose, phone);
        return true;
    }

    private void invalidate(String purpose, String phone) {
        redis.delete(codeKey(purpose, phone));
        redis.delete(attemptsKey(purpose, phone));
    }

    /** SHA-256(用途:手机号:验证码)，十六进制。用途参与哈希，不同用途的同码不互相通用。 */
    static String hash(String purpose, String phone, String code) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((purpose + ":" + phone + ":" + code).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
```

- [ ] **Step 4: 验证编译**

Run: `cd /d/workspace/vsaas && mvn -q -pl vsaas-auth -am compile 2>&1 | tail -10`

Expected: 无 `BUILD FAILURE`。

- [ ] **Step 5: 提交**

```bash
git add vsaas-auth/src/main/java/com/vsaas/auth/service/SmsCodeService.java vsaas-auth/src/main/java/com/vsaas/auth/service/SmsRateLimiter.java vsaas-auth/src/main/java/com/vsaas/auth/dto/SmsSendRequest.java
git commit -m "feat(auth): 验证码存 Redis，仅存哈希，单次有效且限次"
```

---

## Task 4: 发送验证码接口

**Files:**
- Create: `vsaas-auth/src/main/java/com/vsaas/auth/controller/SmsController.java`
- Modify: `vsaas-common/src/main/java/com/vsaas/common/security/SecurityProperties.java`

- [ ] **Step 1: SecurityProperties 增加放行路径**

把 `publicPaths` 的初始值改为：

```java
    private List<String> publicPaths = new ArrayList<>(List.of(
            "/api/auth/login", "/api/auth/refresh",
            "/api/auth/sms/send", "/api/auth/password/reset", "/api/auth/register",
            "/api/srs/**", "/ws/**",
            "/api/billing/pay/notify/**",
            "/error", "/actuator/health/**", "/actuator/health", "/actuator/info",
            "/actuator/prometheus"));
```

- [ ] **Step 2: 创建 SmsController.java**

```java
package com.vsaas.auth.controller;

import com.vsaas.auth.dto.SmsSendRequest;
import com.vsaas.auth.service.SmsCodeService;
import com.vsaas.common.core.BusinessException;
import com.vsaas.common.core.Result;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * 验证码发送（公开接口）。
 *
 * 防枚举：无论手机号是否绑定账号，一律返回成功且响应体相同。
 * 只有手机号确实绑定账号（reset 用途）或可用于注册（register 用途）时才真正下发。
 */
@Slf4j
@RestController
@RequestMapping("/api/auth/sms")
@RequiredArgsConstructor
public class SmsController {

    private static final Pattern PHONE = Pattern.compile("1[3-9]\\d{9}");

    private final SmsCodeService smsCodeService;
    private final JdbcTemplate jdbc;

    @PostMapping("/send")
    public Result<Map<String, Object>> send(@RequestBody SmsSendRequest req, HttpServletRequest http) {
        if (req.getPhone() == null || !PHONE.matcher(req.getPhone().trim()).matches()) {
            throw new BusinessException(400, "手机号格式不正确");
        }
        String phone = req.getPhone().trim();
        String purpose = req.getPurpose();
        SmsCodeService.checkPurpose(purpose);

        // 是否真正下发取决于用途与账号状态，但响应必须一致，避免枚举。
        if (shouldIssue(phone, purpose)) {
            try {
                smsCodeService.issue(phone, purpose, clientIp(http));
            } catch (BusinessException e) {
                // 限流/冷却也统一成成功响应，否则可通过 429 探测手机号是否已注册
                log.warn("验证码下发被拒 phone={} purpose={} reason={}", mask(phone), purpose, e.getMessage());
            }
        } else {
            log.info("验证码无需下发 phone={} purpose={}", mask(phone), purpose);
        }
        return Result.success(Map.of("expiresIn", 300));
    }

    /**
     * register：手机号未被任何账号占用时才下发（已占用则静默跳过，避免暴露）。
     * reset：手机号绑定了至少一个启用状态的账号时才下发。
     */
    private boolean shouldIssue(String phone, String purpose) {
        if (SmsCodeService.PURPOSE_REGISTER.equals(purpose)) {
            Integer used = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM sys_user WHERE phone = ?", Integer.class, phone);
            return used == null || used == 0;
        }
        Integer bound = jdbc.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE phone = ? AND status = 1", Integer.class, phone);
        return bound != null && bound > 0;
    }

    private String clientIp(HttpServletRequest req) {
        return req.getRemoteAddr();
    }

    static String mask(String phone) {
        if (phone == null || phone.length() < 7) return "***";
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
```

- [ ] **Step 3: 验证编译**

Run: `cd /d/workspace/vsaas && mvn -q -pl vsaas-auth -am compile 2>&1 | tail -10`

Expected: 无 `BUILD FAILURE`。

- [ ] **Step 4: 提交**

```bash
git add vsaas-auth/src/main/java/com/vsaas/auth/controller/SmsController.java vsaas-common/src/main/java/com/vsaas/common/security/SecurityProperties.java
git commit -m "feat(auth): 新增验证码发送接口，响应统一避免账号枚举"
```

---

## Task 5: 找回密码接口

**Files:**
- Create: `vsaas-auth/src/main/java/com/vsaas/auth/dto/ResetPasswordRequest.java`
- Modify: `vsaas-auth/src/main/java/com/vsaas/auth/controller/AuthController.java`

- [ ] **Step 1: 创建 ResetPasswordRequest.java**

```java
package com.vsaas.auth.dto;

import lombok.Data;

@Data
public class ResetPasswordRequest {
    /** 租户编码；手机号在多个租户下重复时必填 */
    private String tenantCode;
    private String phone;
    private String code;
    private String newPassword;
}
```

- [ ] **Step 2: AuthController 注入 SmsCodeService**

在字段区新增：

```java
    private final SmsCodeService smsCodeService;
```

- [ ] **Step 3: AuthController 新增 resetPassword 方法**

放在 `changePassword` 之后：

```java
    /**
     * 找回密码（公开接口）。
     *
     * 安全约定：
     * - 验证码错误 / 用户不存在 / 租户编码不匹配 一律返回同一句提示，不泄露账号是否存在
     * - 重置成功后自增 token_version 并清空 refresh_jti，使该用户全部会话立即失效
     * - 验证码单次有效，校验成功后即被消费
     */
    @PostMapping("/password/reset")
    @Transactional
    public Result<Void> resetPassword(@RequestBody ResetPasswordRequest req) {
        String phone = req.getPhone() == null ? "" : req.getPhone().trim();
        if (phone.isEmpty() || req.getCode() == null || req.getCode().isBlank()) {
            throw new BusinessException(400, "验证码错误或已过期");
        }

        boolean ok = smsCodeService.verify(phone, SmsCodeService.PURPOSE_RESET, req.getCode().trim());
        if (!ok) {
            throw new BusinessException(400, "验证码错误或已过期");
        }

        // 验证码通过后才查账号：此时失败原因仍需统一，避免通过「账号不存在」探测
        SysUser user = findUserByPhone(req.getTenantCode(), phone);
        if (user == null || !Objects.equals(user.getStatus(), 1)) {
            throw new BusinessException(400, "验证码错误或已过期");
        }

        PasswordPolicy.check(req.getNewPassword());
        sysUserMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, user.getId())
                .set(SysUser::getPassword, passwordEncoder.encode(req.getNewPassword()))
                .setSql("token_version = COALESCE(token_version,0) + 1")
                .set(SysUser::getRefreshJti, null)
                .set(SysUser::getUpdatedAt, LocalDateTime.now()));
        log.info("密码已重置 userId={} tenantId={}", user.getId(), user.getTenantId());
        return Result.success();
    }
```

- [ ] **Step 4: AuthController 新增 findUserByPhone 辅助方法**

放在 `findUser` 之后：

```java
    /**
     * 按手机号定位账号。传了租户编码则限定该租户；
     * 未传且手机号在多个租户下重复时要求补充编码，避免重置到错误租户。
     */
    private SysUser findUserByPhone(String tenantCode, String phone) {
        if (!isBlank(tenantCode)) {
            List<Long> ids = jdbc.queryForList("SELECT id FROM sys_tenant WHERE tenant_code = ?", Long.class,
                    tenantCode.trim());
            if (ids.isEmpty()) return null;
            return sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getTenantId, ids.get(0)).eq(SysUser::getPhone, phone).last("LIMIT 1"));
        }
        List<SysUser> list = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getPhone, phone).last("LIMIT 2"));
        if (list.size() > 1) {
            throw new BusinessException(400, "该手机号绑定多个租户，请填写租户编码");
        }
        return list.isEmpty() ? null : list.get(0);
    }
```

- [ ] **Step 5: AuthController 补 import**

确认已存在，缺失则新增：

```java
import com.vsaas.auth.dto.ResetPasswordRequest;
import com.vsaas.auth.service.SmsCodeService;
import org.springframework.transaction.annotation.Transactional;
```

- [ ] **Step 6: 确认 SysUser 实体有 phone 字段**

Run: `grep -n "phone" /d/workspace/vsaas/vsaas-auth/src/main/java/com/vsaas/auth/entity/SysUser.java`

Expected: 输出包含 `private String phone;`。`sys_user` 表在 V1 迁移中已有 `phone VARCHAR(20)`；若实体缺失该字段，需同步补上（MyBatis-Plus 按字段名映射）。

- [ ] **Step 7: 验证编译**

Run: `cd /d/workspace/vsaas && mvn -q -pl vsaas-auth -am compile 2>&1 | tail -10`

Expected: 无 `BUILD FAILURE`。

- [ ] **Step 8: 提交**

```bash
git add vsaas-auth/src/main/java/com/vsaas/auth/dto/ResetPasswordRequest.java vsaas-auth/src/main/java/com/vsaas/auth/controller/AuthController.java vsaas-auth/src/main/java/com/vsaas/auth/entity/SysUser.java
git commit -m "feat(auth): 新增找回密码接口，重置后作废该用户全部会话"
```

---

## Task 6: 租户自助注册

**Files:**
- Create: `vsaas-auth/src/main/java/com/vsaas/auth/dto/RegisterRequest.java`
- Create: `vsaas-auth/src/main/java/com/vsaas/auth/service/RegisterService.java`
- Create: `vsaas-auth/src/main/java/com/vsaas/auth/controller/RegisterController.java`

设计要点：
- 复用 `TenantController.onboard` 的建租户逻辑（租户记录 + 套餐绑定 + 3 个内置角色 + 首个管理员），但**不要求 PLATFORM_ADMIN**
- 默认绑定 `billing_package` 的 `basic`（10 路 / 100GB / 7 天），与 V1 种子数据一致
- 试用 7 天：`expire_time = now + 7 days`
- 租户编码自动生成（`TEN-` + 4 位序号），避免与用户输入的冲突，也避免暴露已存在编码
- 管理员用户名为手机号

- [ ] **Step 1: 创建 RegisterRequest.java**

```java
package com.vsaas.auth.dto;

import lombok.Data;

@Data
public class RegisterRequest {
    /** 企业 / 连锁品牌名称 */
    private String tenantName;
    /** 管理员手机号，同时作为登录用户名 */
    private String adminPhone;
    /** 短信验证码 */
    private String code;
    /** 管理员登录密码 */
    private String adminPassword;
    /** 接入路数；当前仅用于展示与后续扩容，不影响套餐绑定 */
    private Integer channels;
}
```

- [ ] **Step 2: 创建 RegisterService.java**

```java
package com.vsaas.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vsaas.auth.dto.RegisterRequest;
import com.vsaas.auth.entity.SysUser;
import com.vsaas.auth.mapper.SysUserMapper;
import com.vsaas.common.core.BusinessException;
import com.vsaas.common.security.PasswordPolicy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 租户自助注册（公开接口）。
 *
 * 与 TenantController.onboard 的差异：不要求 PLATFORM_ADMIN，
 * 租户编码由系统生成（避免与用户输入冲突、避免暴露已占用编码），
 * 固定绑定 basic 套餐并给 7 天试用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RegisterService {

    private static final Pattern PHONE = Pattern.compile("1[3-9]\\d{9}");
    private static final int TRIAL_DAYS = 7;
    private static final String TRIAL_PACKAGE_CODE = "basic";

    private final SmsCodeService smsCodeService;
    private final SysUserMapper sysUserMapper;
    private final JdbcTemplate jdbc;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);

    @Transactional
    public Map<String, Object> register(RegisterRequest req) {
        String phone = req.getAdminPhone() == null ? "" : req.getAdminPhone().trim();
        if (!PHONE.matcher(phone).matches()) {
            throw new BusinessException(400, "手机号格式不正确");
        }
        if (req.getTenantName() == null || req.getTenantName().isBlank()) {
            throw new BusinessException(400, "企业名称不能为空");
        }
        if (req.getCode() == null || req.getCode().isBlank()) {
            throw new BusinessException(400, "验证码错误或已过期");
        }
        PasswordPolicy.check(req.getAdminPassword());

        // 验证码单次有效；校验失败即消费掉，不可重试
        if (!smsCodeService.verify(phone, SmsCodeService.PURPOSE_REGISTER, req.getCode().trim())) {
            throw new BusinessException(400, "验证码错误或已过期");
        }

        // 手机号已被占用：验证码已消费，这里给出明确提示（注册场景必须告知用户）
        Integer used = jdbc.queryForObject("SELECT COUNT(*) FROM sys_user WHERE phone = ?", Integer.class, phone);
        if (used != null && used > 0) {
            throw new BusinessException(400, "该手机号已注册，请直接登录");
        }

        String tenantCode = generateTenantCode();
        Long packageId = jdbc.query(
                "SELECT id FROM billing_package WHERE package_code = ?",
                rs -> rs.next() ? rs.getLong(1) : null, TRIAL_PACKAGE_CODE);

        LocalDateTime now = LocalDateTime.now();
        Long tenantId = jdbc.queryForObject(
                "INSERT INTO sys_tenant (tenant_code, tenant_name, status, package_id, expire_time, created_at, updated_at) "
                        + "VALUES (?, ?, 1, ?, ?, ?, ?) RETURNING id",
                Long.class, tenantCode, req.getTenantName().trim(), packageId,
                now.plusDays(TRIAL_DAYS), now, now);

        if (packageId != null) {
            jdbc.update("INSERT INTO billing_tenant_package (tenant_id, package_id, start_time, status) "
                    + "VALUES (?, ?, ?, 1)", tenantId, packageId, now);
        }

        String[][] roles = {{"TENANT_ADMIN", "租户管理员"}, {"OPERATOR", "操作员"}, {"VIEWER", "只读用户"}};
        for (String[] r : roles) {
            jdbc.update("INSERT INTO sys_role (tenant_id, role_code, role_name, status) VALUES (?, ?, ?, 1)",
                    tenantId, r[0], r[1]);
        }

        jdbc.update("INSERT INTO sys_user (tenant_id, username, password, real_name, phone, status, token_version) "
                        + "VALUES (?, ?, ?, ?, ?, 1, 0)",
                tenantId, phone, encoder.encode(req.getAdminPassword()), "租户管理员", phone);
        Long userId = jdbc.queryForObject("SELECT id FROM sys_user WHERE tenant_id = ? AND username = ?",
                Long.class, tenantId, phone);
        jdbc.update("INSERT INTO sys_user_role (user_id, role_id) SELECT ?, id FROM sys_role "
                + "WHERE tenant_id = ? AND role_code = 'TENANT_ADMIN'", userId, tenantId);

        log.info("租户自助注册完成 tenantId={} tenantCode={} userId={}", tenantId, tenantCode, userId);
        return Map.of("tenantCode", tenantCode);
    }

    /** TEN- + 4 位序号，取当前最大 id + 1，冲突时递增重试。 */
    private String generateTenantCode() {
        Long maxId = jdbc.queryForObject("SELECT COALESCE(MAX(id), 0) FROM sys_tenant", Long.class);
        long next = (maxId == null ? 0 : maxId) + 1;
        for (int i = 0; i < 20; i++) {
            String code = String.format("TEN-%04d", next + i);
            Integer exists = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM sys_tenant WHERE tenant_code = ?", Integer.class, code);
            if (exists != null && exists == 0) return code;
        }
        throw new BusinessException(500, "租户编码生成失败，请重试");
    }

    /** 供 controller 预检用：手机号是否已被占用 */
    boolean phoneTaken(String phone) {
        List<SysUser> list = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getPhone, phone).last("LIMIT 1"));
        return !list.isEmpty();
    }
}
```

- [ ] **Step 3: 创建 RegisterController.java**

```java
package com.vsaas.auth.controller;

import com.vsaas.auth.dto.RegisterRequest;
import com.vsaas.auth.service.RegisterService;
import com.vsaas.common.core.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 租户自助注册（公开接口）。 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class RegisterController {

    private final RegisterService registerService;

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody RegisterRequest req) {
        return Result.success(registerService.register(req));
    }
}
```

- [ ] **Step 4: 验证编译**

Run: `cd /d/workspace/vsaas && mvn -q -pl vsaas-auth -am compile 2>&1 | tail -10`

Expected: 无 `BUILD FAILURE`。

- [ ] **Step 5: 提交**

```bash
git add vsaas-auth/src/main/java/com/vsaas/auth/dto/RegisterRequest.java vsaas-auth/src/main/java/com/vsaas/auth/service/RegisterService.java vsaas-auth/src/main/java/com/vsaas/auth/controller/RegisterController.java
git commit -m "feat(auth): 新增租户自助注册接口，绑定 basic 套餐并给 7 天试用"
```

---

## Task 7: 前后端联调

**Files:**
- Modify: `frontend-tenant/src/api/real.js`

- [ ] **Step 1: real.js 补齐三个接口**

在认证区替换/新增：

```js
export const sendSmsCode = (data) => request.post('/api/auth/sms/send', data)
export const resetPassword = (data) => request.post('/api/auth/password/reset', data)
export const register = (data) => request.post('/api/auth/register', data)
```

同时删除 `real.js` 顶部注释中这三项的「后端暂无」说明。

- [ ] **Step 2: 确认前端请求体字段与后端 DTO 对齐**

| 前端 | 后端 DTO | 一致? |
|---|---|---|
| `sendSmsCode({ phone })` | `SmsSendRequest{phone, purpose}` | **需补 purpose** |
| `resetPassword({ tenantCode, phone, smsCode, newPassword })` | `ResetPasswordRequest{tenantCode, phone, code, newPassword}` | **smsCode → code** |
| `register({ companyName, phone, smsCode, password, channels, plan })` | `RegisterRequest{tenantName, adminPhone, code, adminPassword, channels}` | **需改名** |

- [ ] **Step 3: 改 ForgotPassword.vue 的请求字段**

把 `submit()` 中的 `resetPassword({ ...form })` 改为：

```js
    await resetPassword({
      tenantCode: form.tenantCode,
      phone: form.phone,
      code: form.smsCode,
      newPassword: form.newPassword
    })
```

- [ ] **Step 4: 改 Register.vue 的请求字段**

把 `sendCode()` 中的 `sendSmsCode(form.phone)` 改为：

```js
    await sendSmsCode({ phone: form.phone, purpose: 'register' })
```

把 `submit()` 中的 `register({ ...form, channels: channels.value, plan: selected.value })` 改为：

```js
    await register({
      tenantName: form.companyName,
      adminPhone: form.phone,
      code: form.smsCode,
      adminPassword: form.password,
      channels: channels.value
    })
```

- [ ] **Step 5: 改 ForgotPassword.vue 的 sendCode**

```js
    await sendSmsCode({ phone: form.phone, purpose: 'reset' })
```

- [ ] **Step 6: 确认 api/index.js 的 mockOnly 自动切换**

`real.js` 新增这三个函数后，`api/index.js` 的 `mockOnly('register')` 等会因 `real[name]` 存在而自动改用真实实现，无需改动 `api/index.js`。

Run: `cd /d/workspace/vsaas/frontend-tenant && npm run build 2>&1 | tail -5`

Expected: `✓ built in`，无错误。

- [ ] **Step 7: 提交**

```bash
git add frontend-tenant/src/api/real.js frontend-tenant/src/views/Register.vue frontend-tenant/src/views/ForgotPassword.vue
git commit -m "feat(tenant): 注册与找回密码对接真实后端接口"
```

---

## Task 8: 端到端验证

**前置**：需要 Postgres + Redis + auth 服务。启动方式：

```bash
cd /d/workspace/vsaas
docker compose -f docker/docker-compose.full.yml up -d postgres redis
mvn -pl vsaas-auth -am spring-boot:run
```

- [ ] **Step 1: 确认 Redis 可用**

Run: `docker exec vsaas-redis redis-cli ping`

Expected: `PONG`

- [ ] **Step 2: 验证 Redis 存的是哈希而非明文**

发码后立即检查：

```bash
curl -s -X POST http://localhost:8001/api/auth/sms/send \
  -H 'Content-Type: application/json' \
  -d '{"phone":"13800138000","purpose":"register"}'
docker exec vsaas-redis redis-cli keys 'vsaas:sms:*'
docker exec vsaas-redis redis-cli get 'vsaas:sms:code:register:13800138000'
```

Expected:
- 响应 `{"code":200,...,"data":{"expiresIn":300}}`
- keys 包含 `vsaas:sms:code:register:13800138000`、`vsaas:sms:cooldown:register:13800138000`
- `get` 返回 64 位十六进制串（**不是** 6 位数字）

- [ ] **Step 3: 验证防枚举**

对**未注册**手机号发 reset 用途验证码：

```bash
curl -s -X POST http://localhost:8001/api/auth/sms/send \
  -H 'Content-Type: application/json' \
  -d '{"phone":"13900139000","purpose":"reset"}'
docker exec vsaas-redis redis-cli exists 'vsaas:sms:code:reset:13900139000'
```

Expected: 响应与 Step 2 **完全相同**（`{"code":200,...}`），但 `exists` 返回 `0`（未真正下发）。两次响应必须无法区分。

- [ ] **Step 4: 验证 prod fail-closed**

Run: `cd /d/workspace/vsaas && SPRING_PROFILES_ACTIVE=prod VSAAS_SMS_MODE=log mvn -pl vsaas-auth spring-boot:run 2>&1 | grep -i "拒绝启动" | head -3`

Expected: 输出包含「拒绝启动：prod profile 下 vsaas.sms.mode 不能为 log」，进程退出。

- [ ] **Step 5: 验证注册全流程**

从服务端日志取验证码（降级模式）：

```bash
# 1. 发码
curl -s -X POST http://localhost:8001/api/auth/sms/send \
  -H 'Content-Type: application/json' \
  -d '{"phone":"13700137000","purpose":"register"}'
# 2. 从日志读 code
# 3. 注册
curl -s -X POST http://localhost:8001/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"tenantName":"测试连锁","adminPhone":"13700137000","code":"<日志中的码>","adminPassword":"Test123456","channels":16}'
# 4. 用新账号登录
curl -s -X POST http://localhost:8001/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"13700137000","password":"Test123456"}'
```

Expected:
- 注册返回 `{"code":200,...,"data":{"tenantCode":"TEN-xxxx"}}`
- 登录返回 200 且含 `accessToken`
- `sys_tenant` 新增一行，`expire_time` 为 7 天后，`package_id` 指向 basic
- `sys_role` 新增 3 行（TENANT_ADMIN / OPERATOR / VIEWER）
- `sys_user` 新增一行，`phone` = 13700137000

- [ ] **Step 6: 验证验证码单次有效**

用同一个验证码连续注册两次：

Expected: 第二次返回 `{"code":400,"msg":"验证码错误或已过期"}`。

- [ ] **Step 7: 验证找回密码全流程**

```bash
# 1. 发码（reset 用途）
curl -s -X POST http://localhost:8001/api/auth/sms/send \
  -H 'Content-Type: application/json' \
  -d '{"phone":"13700137000","purpose":"reset"}'
# 2. 用日志中的码重置
curl -s -X POST http://localhost:8001/api/auth/password/reset \
  -H 'Content-Type: application/json' \
  -d '{"phone":"13700137000","code":"<日志中的码>","newPassword":"NewPass123456"}'
# 3. 旧密码应失效
curl -s -X POST http://localhost:8001/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"13700137000","password":"Test123456"}'
# 4. 新密码应可用
curl -s -X POST http://localhost:8001/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"13700137000","password":"NewPass123456"}'
```

Expected: 步骤 3 返回 401（用户名或密码错误），步骤 4 返回 200。

- [ ] **Step 8: 验证重置后旧 refresh token 失效**

在步骤 7 之前先登录拿到 `refreshToken`，重置后用它刷新：

Expected: 返回 401「登录已失效，请重新登录」。

- [ ] **Step 9: 验证限流**

同一手机号连续发码 6 次：

Expected: 前 5 次返回 200，第 6 次起服务端日志出现「验证码下发被拒」，但**响应仍是 200**（防枚举）。

- [ ] **Step 10: 验证前端 real 模式**

```bash
cd /d/workspace/vsaas/frontend-tenant
VITE_USE_MOCK=false npm run dev
```

浏览器访问 `http://localhost:3100/register`，完成注册；再访问 `/forgot-password` 完成重置。

Expected: 两个页面都走通，不再提示「后端接口未提供」。

---

## 完成标准

1. `mvn -pl vsaas-auth -am compile` 与 `npm run build` 均通过
2. Redis 中只存验证码哈希，不存明文
3. `sms/send` 对已注册与未注册手机号返回**完全相同**的响应
4. `password/reset` 对验证码错误、用户不存在、租户不匹配返回**同一句**提示
5. 重置密码后该用户全部 refresh token 立即失效
6. 验证码单次有效、5 次失败即作废、60 秒发送冷却
7. `prod` + `log` 模式启动失败
8. 前端 `VITE_USE_MOCK=false` 下注册与找回密码走通

## 已知局限

- **限流是单实例内存实现**（沿用 `LoginAttemptService` 模式）。多实例部署需在网关层（APISIX limit-count）补限流，否则攻击者可按实例数放大配额。
- **降级模式把验证码写进日志**，拿到日志即可重置任意账号密码。`prod` 下由 `SmsModeGuard` 拒绝启动，但**预发/测试环境若误配 `prod` 之外的 profile 仍可能泄露** —— 建议日志采集侧限制该 WARN 级别的可见范围。
- **注册即开通 7 天试用，未接入支付**。原型 02 的第 3 步「支付与初始化」需先定支付衔接方式（B 方案需新增「注册订单」概念）。
- **注册接口未做图形验证码或人机校验**，仅靠 IP/手机号限流。若上线后遭遇批量注册，需补人机校验。
