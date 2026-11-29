package com.ummm.shared.security;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Enforces @RequirePermission on controller methods and classes (RTE-15, SRS 1.3).
 * The JWT filter gives each permission the prefix PERM_. Owner: Dev1.
 * Set ummm.security.enforce-permissions=false only for emergency local debugging.
 */
@Aspect
@Component
public class RequirePermissionAspect {
    private final boolean enforce;

    public RequirePermissionAspect(@Value("${ummm.security.enforce-permissions:true}") boolean enforce) {
        this.enforce = enforce;
    }

    @Before("@annotation(com.ummm.shared.security.RequirePermission) || @within(com.ummm.shared.security.RequirePermission)")
    public void check(JoinPoint joinPoint) {
        if (!enforce) return;
        RequirePermission required = find(joinPoint);
        if (required == null) return;

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth instanceof AnonymousAuthenticationToken) {
            throw new InsufficientAuthenticationException("Authentication is required");
        }
        String needed = "PERM_" + required.value();
        boolean allowed = auth.getAuthorities().stream().anyMatch(a -> needed.equals(a.getAuthority()));
        if (!allowed) throw new AccessDeniedException("Missing permission " + required.value());
    }

    private RequirePermission find(JoinPoint joinPoint) {
        var method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        RequirePermission onMethod = AnnotationUtils.findAnnotation(method, RequirePermission.class);
        if (onMethod != null) return onMethod;
        return AnnotationUtils.findAnnotation(joinPoint.getTarget().getClass(), RequirePermission.class);
    }
}