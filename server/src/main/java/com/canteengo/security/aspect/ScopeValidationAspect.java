package com.canteengo.security.aspect;

import com.canteengo.exception.ScopeViolationException;
import com.canteengo.security.SecurityUtils;
import com.canteengo.security.annotation.RequireCanteenScope;
import com.canteengo.security.annotation.RequireFoodcourtScope;
import com.canteengo.security.dto.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class ScopeValidationAspect {

    private final SecurityUtils securityUtils;

    @Around("@annotation(requireCanteenScope)")
    public Object validateCanteenScope(ProceedingJoinPoint joinPoint, RequireCanteenScope requireCanteenScope) throws Throwable {
        AuthenticatedUser user = securityUtils.getCurrentUser();

        if (requireCanteenScope.roles().length > 0) {
            boolean roleMatch = Arrays.stream(requireCanteenScope.roles())
                    .anyMatch(r -> r == user.role());
            if (!roleMatch) {
                log.warn("User {} attempted access without required canteen role", user.userId());
                throw new ScopeViolationException("Insufficient role for canteen-scoped operation");
            }
        }

        if (!securityUtils.hasCanteenScope()) {
            log.warn("User {} attempted canteen-scoped access without canteen scope", user.userId());
            throw new ScopeViolationException("Canteen scope required for this operation");
        }

        return joinPoint.proceed();
    }

    @Around("@annotation(requireFoodcourtScope)")
    public Object validateFoodcourtScope(ProceedingJoinPoint joinPoint, RequireFoodcourtScope requireFoodcourtScope) throws Throwable {
        AuthenticatedUser user = securityUtils.getCurrentUser();

        if (requireFoodcourtScope.roles().length > 0) {
            boolean roleMatch = Arrays.stream(requireFoodcourtScope.roles())
                    .anyMatch(r -> r == user.role());
            if (!roleMatch) {
                log.warn("User {} attempted access without required foodcourt role", user.userId());
                throw new ScopeViolationException("Insufficient role for foodcourt-scoped operation");
            }
        }

        if (!securityUtils.hasFoodcourtScope()) {
            log.warn("User {} attempted foodcourt-scoped access without foodcourt scope", user.userId());
            throw new ScopeViolationException("Foodcourt scope required for this operation");
        }

        return joinPoint.proceed();
    }
}
