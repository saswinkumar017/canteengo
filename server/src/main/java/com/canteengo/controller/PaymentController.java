package com.canteengo.controller;

import com.canteengo.dto.request.PaymentVerificationRequest;
import com.canteengo.dto.response.ApiResponse;
import com.canteengo.dto.response.OrderConfirmationResponse;
import com.canteengo.dto.response.PageResponse;
import com.canteengo.dto.response.PaymentResponse;
import com.canteengo.model.enums.PaymentStatus;
import com.canteengo.security.annotation.CurrentUser;
import com.canteengo.security.annotation.RequireCanteenScope;
import com.canteengo.security.dto.AuthenticatedUser;
import com.canteengo.service.PaymentService;
import com.canteengo.service.PaymentService.VerifyPaymentRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Payments")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/payments/verify")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Verify a payment after Razorpay callback")
    public ResponseEntity<ApiResponse<OrderConfirmationResponse>> verifyPayment(
            @RequestBody @Valid PaymentVerificationRequest request,
            @CurrentUser AuthenticatedUser currentUser) {
        VerifyPaymentRequest verifyRequest = new VerifyPaymentRequest(
                request.getOrderId(),
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature()
        );
        OrderConfirmationResponse result = paymentService.verify(verifyRequest, currentUser);
        return ResponseEntity.ok(ApiResponse.success(result, "Payment verified successfully"));
    }

    @PostMapping("/webhooks/razorpay")
    @Operation(summary = "Handle Razorpay webhook events")
    public ResponseEntity<ApiResponse<Void>> handleWebhook(
            @RequestBody String webhookBody,
            @RequestHeader("X-Razorpay-Signature") String signature) {
        paymentService.handleRazorpayWebhook(webhookBody, signature);
        return ResponseEntity.ok(ApiResponse.success(null, "Webhook received"));
    }

    @GetMapping("/payments/order/{orderId}")
    @PreAuthorize("hasRole('CUSTOMER') or hasRole('CANTEEN_ADMIN')")
    @Operation(summary = "Get payment details by order ID")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPaymentByOrderId(
            @PathVariable UUID orderId,
            @CurrentUser AuthenticatedUser currentUser) {
        PaymentResponse result = paymentService.getPaymentByOrderId(orderId, currentUser);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/payments/canteen")
    @RequireCanteenScope
    @Operation(summary = "List payments for canteen with optional filters")
    public ResponseEntity<ApiResponse<PageResponse<PaymentResponse>>> getCanteenPayments(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) @DateTimeFormat LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat LocalDateTime endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @CurrentUser AuthenticatedUser currentUser) {
        Page<PaymentResponse> result = paymentService.getCanteenPayments(
                currentUser.canteenId(),
                status,
                startDate,
                endDate,
                PageRequest.of(page, size),
                currentUser
        );
        return ResponseEntity.ok(ApiResponse.success(PageResponse.<PaymentResponse>from(result)));
    }
}
