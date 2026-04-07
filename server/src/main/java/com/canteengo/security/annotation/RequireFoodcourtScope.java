package com.canteengo.security.annotation;

import com.canteengo.model.enums.UserRole;

import java.lang.annotation.*;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireFoodcourtScope {
    UserRole[] roles() default {};
}
