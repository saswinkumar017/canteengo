package com.canteengo.controller;

import com.canteengo.dto.request.QrVerificationRequest;
import com.canteengo.dto.response.ApiResponse;
import com.canteengo.dto.response.OrderVerificationResponse;
import com.canteengo.dto.response.QrTokenResponse;
import com.canteengo.security.dto.AuthenticatedUser;
import com.canteengo.security.annotation.RequireFoodcourtScope;
import com.canteengo.service.QrService;
import com.canteengo.service.QrService.GenerateRequest;
import com.canteengo.service.QrService.TokenResponse;
import com.canteengo.service.QrService.ValidateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/qr")
@RequiredArgsConstructor
@Tag(name = "QR Tokens", description = "QR token generation and verification for order pickup")
public class QrController {

    private final QrService qrService;

    @PostMapping("/generate")
    @PreAuthorize("hasRole('CANTEEN_ADMIN') or hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Generate a QR token for an order (admin)")
    public ResponseEntity<ApiResponse<QrTokenResponse>> generateToken(
            @RequestParam UUID orderId) {
        TokenResponse token = qrService.generate(new GenerateRequest(orderId));
        QrTokenResponse response = QrTokenResponse.builder()
                .orderId(token.orderId())
                .token(token.token())
                .isUsed(token.isUsed())
                .expiresAt(token.expiresAt())
                .build();
        return ResponseEntity.ok(ApiResponse.success(response, "QR token generated"));
    }

    @PostMapping("/validate")
    @PreAuthorize("hasRole('CANTEEN_ADMIN') or hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Validate a QR token without consuming it")
    public ResponseEntity<ApiResponse<QrTokenResponse>> validateToken(
            @Valid @RequestBody QrVerificationRequest request) {
        return qrService.validate(new ValidateRequest(request.getToken()))
                .<ResponseEntity<ApiResponse<QrTokenResponse>>>map(token -> {
                    QrTokenResponse response = QrTokenResponse.builder()
                            .orderId(token.orderId())
                            .token(token.token())
                            .isUsed(token.isUsed())
                            .expiresAt(token.expiresAt())
                            .build();
                    return ResponseEntity.ok(ApiResponse.success(response));
                })
                .orElse(ResponseEntity.ok(ApiResponse.success(null, "Token not found or expired")));
    }

    @GetMapping("/order/{orderId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Get QR token for a specific order")
    public ResponseEntity<ApiResponse<QrTokenResponse>> getTokenByOrder(
            @PathVariable UUID orderId,
            AuthenticatedUser currentUser) {
        TokenResponse token = qrService.getQrTokenForOrder(orderId, currentUser);
        QrTokenResponse response = QrTokenResponse.builder()
                .orderId(token.orderId())
                .token(token.token())
                .isUsed(token.isUsed())
                .expiresAt(token.expiresAt())
                .build();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/verify")
    @RequireFoodcourtScope
    @Operation(summary = "Verify and consume a QR token to mark order as picked up")
    public ResponseEntity<ApiResponse<OrderVerificationResponse>> verifyToken(
            @Valid @RequestBody QrVerificationRequest request,
            AuthenticatedUser currentUser) {
        OrderVerificationResponse response = qrService.verifyAndConsumeQrToken(request.getToken(), currentUser);
        return ResponseEntity.ok(ApiResponse.success(response, response.getMessage()));
    }

}
