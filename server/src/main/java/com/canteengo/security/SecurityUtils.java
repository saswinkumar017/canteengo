package com.canteengo.security;

import com.canteengo.model.entity.User;
import com.canteengo.security.dto.AuthenticatedUser;
import com.canteengo.exception.ScopeViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class SecurityUtils {

    public AuthenticatedUser getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ScopeViolationException("No authenticated user in security context");
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof AuthenticatedUser authenticatedUser) {
            return authenticatedUser;
        }
        throw new ScopeViolationException("Unexpected principal type: " + principal.getClass().getName());
    }

    public UUID getCurrentUserId() {
        return getCurrentUser().userId();
    }

    public UUID getCurrentCollegeId() {
        UUID collegeId = getCurrentUser().collegeId();
        if (collegeId == null) {
            throw new ScopeViolationException("User does not have a college scope");
        }
        return collegeId;
    }

    public UUID getCurrentCanteenId() {
        UUID canteenId = getCurrentUser().canteenId();
        if (canteenId == null) {
            throw new ScopeViolationException("User does not have a canteen scope");
        }
        return canteenId;
    }

    public UUID getCurrentFoodcourtId() {
        UUID foodcourtId = getCurrentUser().foodcourtId();
        if (foodcourtId == null) {
            throw new ScopeViolationException("User does not have a foodcourt scope");
        }
        return foodcourtId;
    }

    public boolean hasCanteenScope() {
        return getCurrentUser().canteenId() != null;
    }

    public boolean hasFoodcourtScope() {
        return getCurrentUser().foodcourtId() != null;
    }

    public boolean isDeveloper() {
        return getCurrentUser().role().name().equals("DEVELOPER");
    }

    public AuthenticatedUser fromUserEntity(User user) {
        return new AuthenticatedUser(
                user.getId(),
                user.getCollege() != null ? user.getCollege().getId() : null,
                user.getCanteen() != null ? user.getCanteen().getId() : null,
                user.getFoodcourt() != null ? user.getFoodcourt().getId() : null,
                user.getRole()
        );
    }
}
