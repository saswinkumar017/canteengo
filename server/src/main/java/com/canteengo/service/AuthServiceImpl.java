package com.canteengo.service;

import com.canteengo.exception.BusinessRuleException;
import com.canteengo.exception.ResourceNotFoundException;
import com.canteengo.exception.ValidationException;
import com.canteengo.model.entity.Canteen;
import com.canteengo.model.entity.College;
import com.canteengo.model.entity.Foodcourt;
import com.canteengo.model.entity.RefreshToken;
import com.canteengo.model.entity.User;
import com.canteengo.model.enums.UserRole;
import com.canteengo.repository.CanteenRepository;
import com.canteengo.repository.CollegeRepository;
import com.canteengo.repository.FoodcourtRepository;
import com.canteengo.repository.RefreshTokenRepository;
import com.canteengo.repository.UserRepository;
import com.canteengo.security.TokenPairBuilder;
import com.canteengo.security.dto.TokenPair;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final CollegeRepository collegeRepository;
    private final CanteenRepository canteenRepository;
    private final FoodcourtRepository foodcourtRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenPairBuilder tokenPairBuilder;

    @Override
    @Transactional
    public TokenPair login(LoginRequest request) {
        if (request.email() == null || request.email().isBlank()) {
            throw new ValidationException("Email is required");
        }
        if (request.password() == null || request.password().isBlank()) {
            throw new ValidationException("Password is required");
        }

        User user = userRepository.findByEmailAndIsActiveTrue(request.email())
                .orElseThrow(() -> {
                    log.warn("Login failed: user not found for email={}", request.email());
                    return new ValidationException("Invalid email or password");
                });

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            log.warn("Login failed: invalid password for email={}", request.email());
            throw new ValidationException("Invalid email or password");
        }

        log.info("User logged in: userId={}, email={}", user.getId(), user.getEmail());

        RefreshToken refreshToken = createRefreshToken(user, request.deviceId(), request.deviceName(), request.ipAddress());
        refreshTokenRepository.save(refreshToken);

        return tokenPairBuilder.generateTokenPair(user);
    }

    @Override
    @Transactional
    public TokenPair register(RegisterRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new ValidationException("Name is required");
        }
        if (request.email() == null || request.email().isBlank()) {
            throw new ValidationException("Email is required");
        }
        if (request.password() == null || request.password().length() < 8) {
            throw new ValidationException("Password must be at least 8 characters");
        }

        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessRuleException("Email is already registered");
        }
        if (request.phone() != null && userRepository.existsByPhone(request.phone())) {
            throw new BusinessRuleException("Phone number is already registered");
        }

        User user = User.builder()
                .name(request.name())
                .email(request.email())
                .phone(request.phone())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(UserRole.CUSTOMER)
                .isActive(true)
                .build();

        user = userRepository.save(user);
        log.info("User registered: userId={}, email={}, role={}", user.getId(), user.getEmail(), user.getRole());

        RefreshToken refreshToken = createRefreshToken(user, null, null, null);
        refreshTokenRepository.save(refreshToken);

        return tokenPairBuilder.generateTokenPair(user);
    }

    @Override
    @Transactional
    public TokenPair registerStaff(StaffRegisterRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new ValidationException("Name is required");
        }
        if (request.email() == null || request.email().isBlank()) {
            throw new ValidationException("Email is required");
        }
        if (request.password() == null || request.password().length() < 8) {
            throw new ValidationException("Password must be at least 8 characters");
        }
        if (request.role() == null) {
            throw new ValidationException("Role is required");
        }

        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessRuleException("Email is already registered");
        }
        if (request.phone() != null && userRepository.existsByPhone(request.phone())) {
            throw new BusinessRuleException("Phone number is already registered");
        }

        College college = null;
        if (request.collegeId() != null) {
            college = collegeRepository.findByIdAndIsActiveTrue(request.collegeId())
                    .orElseThrow(() -> new ResourceNotFoundException("College not found"));
        }

        Canteen canteen = null;
        if (request.canteenId() != null) {
            canteen = canteenRepository.findByIdAndCollegeIdAndIsActiveTrue(request.canteenId(), request.collegeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Canteen not found"));
        }

        Foodcourt foodcourt = null;
        if (request.foodcourtId() != null && canteen != null) {
            foodcourt = foodcourtRepository.findByIdAndCanteenIdAndIsActiveTrue(request.foodcourtId(), canteen.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Foodcourt not found"));
        }

        User user = User.builder()
                .name(request.name())
                .email(request.email())
                .phone(request.phone())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(UserRole.valueOf(request.role()))
                .college(college)
                .canteen(canteen)
                .foodcourt(foodcourt)
                .isActive(true)
                .build();

        user = userRepository.save(user);
        log.info("Staff registered: userId={}, email={}, role={}", user.getId(), user.getEmail(), user.getRole());

        RefreshToken refreshToken = createRefreshToken(user, null, null, null);
        refreshTokenRepository.save(refreshToken);

        return tokenPairBuilder.generateTokenPair(user);
    }

    @Override
    @Transactional
    public TokenPair refresh(RefreshRequest request) {
        if (request.refreshToken() == null || request.refreshToken().isBlank()) {
            throw new ValidationException("Refresh token is required");
        }

        RefreshToken storedToken = refreshTokenRepository.findValidToken(request.refreshToken(), LocalDateTime.now())
                .orElseThrow(() -> {
                    log.warn("Refresh token validation failed");
                    return new ValidationException("Invalid or expired refresh token");
                });

        User user = storedToken.getUser();

        storedToken.setIsRevoked(true);
        storedToken.setRevokedAt(LocalDateTime.now());
        refreshTokenRepository.save(storedToken);

        RefreshToken newRefreshToken = createRefreshToken(user, request.deviceId(), request.deviceName(), request.ipAddress());
        refreshTokenRepository.save(newRefreshToken);

        log.info("Tokens refreshed for userId={}", user.getId());
        return tokenPairBuilder.generateTokenPair(user);
    }

    @Override
    @Transactional
    public void logout(LogoutRequest request) {
        if (request.refreshToken() == null || request.refreshToken().isBlank()) {
            return;
        }

        int revoked = refreshTokenRepository.revokeToken(request.refreshToken(), LocalDateTime.now());
        if (revoked > 0) {
            log.info("Refresh token revoked");
        }
    }

    private RefreshToken createRefreshToken(User user, String deviceId, String deviceName, String ipAddress) {
        String rawToken = UUID.randomUUID().toString() + "-" + UUID.randomUUID().toString();

        return RefreshToken.builder()
                .token(rawToken)
                .user(user)
                .deviceId(deviceId)
                .deviceName(deviceName)
                .ipAddress(ipAddress)
                .role(user.getRole())
                .collegeId(user.getCollege() != null ? user.getCollege().getId() : null)
                .canteenId(user.getCanteen() != null ? user.getCanteen().getId() : null)
                .foodcourtId(user.getFoodcourt() != null ? user.getFoodcourt().getId() : null)
                .isRevoked(false)
                .expiresAt(LocalDateTime.now().plusDays(7))
                .build();
    }
}
