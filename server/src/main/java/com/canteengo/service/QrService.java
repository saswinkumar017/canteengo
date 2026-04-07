package com.canteengo.service;

import com.canteengo.dto.response.OrderVerificationResponse;
import com.canteengo.model.entity.Order;
import com.canteengo.security.dto.AuthenticatedUser;

import java.util.Optional;
import java.util.UUID;

public interface QrService {

    record GenerateRequest(UUID orderId) {}

    record TokenResponse(UUID id, UUID orderId, String token, Boolean isUsed, java.time.LocalDateTime expiresAt) {}

    record ValidateRequest(String token) {}

    TokenResponse generate(GenerateRequest request);

    Optional<TokenResponse> validate(ValidateRequest request);

    Optional<TokenResponse> getByOrderId(UUID orderId);

    void generateQrToken(Order order);

    OrderVerificationResponse verifyAndConsumeQrToken(String token, AuthenticatedUser currentUser);

    TokenResponse getQrTokenForOrder(UUID orderId, AuthenticatedUser currentUser);
}
