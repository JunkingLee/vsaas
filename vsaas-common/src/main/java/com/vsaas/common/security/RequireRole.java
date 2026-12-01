package com.vsaas.common.security;

import java.lang.annotation.*;

/** 方法/类级角色要求，满足任一角色即可；平台管理员始终放行。 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireRole {
    String[] value();

    /** 是否允许持内部密钥的服务间调用（默认不允许） */
    boolean allowInternal() default false;
}
