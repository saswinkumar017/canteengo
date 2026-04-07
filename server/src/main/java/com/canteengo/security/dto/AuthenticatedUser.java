package com.canteengo.security.dto;

import com.canteengo.model.enums.UserRole;

import java.util.UUID;

public record AuthenticatedUser(
        UUID userId,
        UUID collegeId,
        UUID canteenId,
        UUID foodcourtId,
        UserRole role
) {
}
