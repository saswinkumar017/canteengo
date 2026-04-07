package com.canteengo.service;

import com.canteengo.security.dto.AuthenticatedUser;
import com.canteengo.security.dto.TokenPair;

import java.util.UUID;

public interface AuthService {

    record LoginRequest(String email, String password, String deviceId, String deviceName, String ipAddress) {}

    record RegisterRequest(String name, String email, String phone, String password) {}

    record StaffRegisterRequest(String name, String email, String phone, String password, UUID collegeId, UUID canteenId, UUID foodcourtId, String role) {}

    record RefreshRequest(String refreshToken, String deviceId, String deviceName, String ipAddress) {}

    record LogoutRequest(String refreshToken) {}

    TokenPair login(LoginRequest request);

    TokenPair register(RegisterRequest request);

    TokenPair registerStaff(StaffRegisterRequest request);

    TokenPair refresh(RefreshRequest request);

    void logout(LogoutRequest request);
}
