package com.canteengo.controller;

import com.canteengo.dto.request.LoginRequest;
import com.canteengo.dto.request.RefreshTokenRequest;
import com.canteengo.dto.request.RegisterRequest;
import com.canteengo.dto.response.ApiResponse;
import com.canteengo.dto.response.AuthResponse;
import com.canteengo.dto.response.UserProfileResponse;
import com.canteengo.model.entity.User;
import com.canteengo.repository.UserRepository;
import com.canteengo.security.JwtUtil;
import com.canteengo.security.dto.TokenPair;
import com.canteengo.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "User authentication and token management")
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;

    @PostMapping("/login")
    @Operation(summary = "Login with email and password")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {
        AuthService.LoginRequest svcRequest = new AuthService.LoginRequest(
                request.getEmail(),
                request.getPassword(),
                request.getDeviceInfo(),
                getDeviceName(httpRequest),
                getClientIp(httpRequest)
        );
        TokenPair tokens = authService.login(svcRequest);
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow();
        return ResponseEntity.ok(ApiResponse.success(toAuthResponse(tokens, user), "Login successful"));
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new user account")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest) {
        AuthService.RegisterRequest svcRequest = new AuthService.RegisterRequest(
                request.getName(),
                request.getEmail(),
                request.getPhone(),
                request.getPassword()
        );
        TokenPair tokens = authService.register(svcRequest);
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow();
        return ResponseEntity.ok(ApiResponse.success(toAuthResponse(tokens, user), "Registration successful"));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token using refresh token")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @Valid @RequestBody RefreshTokenRequest request,
            HttpServletRequest httpRequest) {
        AuthService.RefreshRequest svcRequest = new AuthService.RefreshRequest(
                request.getRefreshToken(),
                request.getDeviceInfo(),
                getDeviceName(httpRequest),
                getClientIp(httpRequest)
        );
        TokenPair tokens = authService.refresh(svcRequest);
        var authenticatedUser = jwtUtil.parseRefreshToken(svcRequest.refreshToken());
        User user = userRepository.findById(authenticatedUser.userId())
                .orElseThrow();
        return ResponseEntity.ok(ApiResponse.success(toAuthResponse(tokens, user), "Token refreshed"));
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout and revoke refresh token")
    public ResponseEntity<ApiResponse<Void>> logout(
            @Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(new AuthService.LogoutRequest(request.getRefreshToken()));
        return ResponseEntity.ok(ApiResponse.success(null, "Logged out successfully"));
    }

    private AuthResponse toAuthResponse(TokenPair tokens, User user) {
        return AuthResponse.builder()
                .accessToken(tokens.accessToken())
                .refreshToken(tokens.refreshToken())
                .tokenType(tokens.tokenType())
                .accessTokenExpiresIn(tokens.expiresIn())
                .refreshTokenExpiresIn(tokens.expiresIn())
                .user(toUserProfile(user))
                .build();
    }

    private UserProfileResponse toUserProfile(User user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole().name())
                .collegeId(user.getCollege() != null ? user.getCollege().getId() : null)
                .canteenId(user.getCanteen() != null ? user.getCanteen().getId() : null)
                .foodcourtId(user.getFoodcourt() != null ? user.getFoodcourt().getId() : null)
                .isActive(user.getIsActive())
                .createdAt(user.getCreatedAt())
                .build();
    }

    private String getDeviceName(HttpServletRequest request) {
        String ua = request.getHeader("User-Agent");
        return ua != null ? ua.substring(0, Math.min(ua.length(), 200)) : "Unknown";
    }

    private String getClientIp(HttpServletRequest request) {
        String xfwd = request.getHeader("X-Forwarded-For");
        return xfwd != null ? xfwd.split(",")[0].trim() : request.getRemoteAddr();
    }
}
