package com.ummm.shared.security;
import java.lang.annotation.*;
/** On staff endpoints: @RequirePermission(Permissions.ENQUIRY_VIEW). Enforced by Dev1's filter/aspect. */
@Target({ElementType.METHOD, ElementType.TYPE}) @Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission { String value(); }
