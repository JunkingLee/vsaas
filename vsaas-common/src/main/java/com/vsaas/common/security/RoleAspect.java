package com.vsaas.common.security;

import com.vsaas.common.core.BusinessException;
import com.vsaas.common.tenant.TenantContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class RoleAspect {

    @Around("@within(com.vsaas.common.security.RequireRole) || @annotation(com.vsaas.common.security.RequireRole)")
    public Object check(ProceedingJoinPoint pjp) throws Throwable {
        MethodSignature sig = (MethodSignature) pjp.getSignature();
        // 方法上的注解优先于类上的
        RequireRole rr = AnnotatedElementUtils.findMergedAnnotation(sig.getMethod(), RequireRole.class);
        if (rr == null) {
            rr = AnnotatedElementUtils.findMergedAnnotation(pjp.getTarget().getClass(), RequireRole.class);
        }
        AuthPrincipal p = TenantContext.principal();
        if (p == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        if (rr != null) {
            boolean ok = p.internal() ? rr.allowInternal() : p.hasAnyRole(rr.value());
            if (!ok) {
                throw new BusinessException(403, "权限不足");
            }
        }
        return pjp.proceed();
    }
}
