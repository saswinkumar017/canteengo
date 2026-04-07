package com.canteengo.service;

import com.canteengo.dto.response.PaymentResponse;
import com.canteengo.model.entity.Order;
import com.canteengo.model.enums.PaymentStatus;
import com.canteengo.security.dto.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.UUID;

public interface PaymentService {

    record VerifyPaymentRequest(
            UUID orderId,
            String razorpayOrderId,
            String razorpayPaymentId,
            String razorpaySignature
    ) {}

    String initiatePayment(Order order);

    com.canteengo.dto.response.OrderConfirmationResponse verify(VerifyPaymentRequest request, AuthenticatedUser currentUser);

    PaymentResponse getPaymentByOrderId(UUID orderId, AuthenticatedUser currentUser);

    Page<PaymentResponse> getCanteenPayments(
            UUID canteenId,
            PaymentStatus status,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable,
            AuthenticatedUser currentUser);

    void handleRazorpayWebhook(String webhookBody, String signature);
}
