package com.canteengo.domain.payment.impl;

import com.canteengo.domain.payment.PaymentQueryService;
import com.canteengo.dto.response.PaymentResponse;
import com.canteengo.exception.ResourceNotFoundException;
import com.canteengo.model.entity.Payment;
import com.canteengo.model.enums.PaymentStatus;
import com.canteengo.repository.PaymentRepository;
import com.canteengo.security.dto.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentQueryServiceImpl implements PaymentQueryService {

    private final PaymentRepository paymentRepository;

    @Override
    public PaymentResponse getByOrderId(UUID orderId, AuthenticatedUser currentUser) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));

        if (currentUser.role().name().equals("CUSTOMER")) {
            if (payment.getOrder().getUser() == null ||
                    !payment.getOrder().getUser().getId().equals(currentUser.userId())) {
                throw new com.canteengo.exception.AccessDeniedException("You do not have permission to view this payment");
            }
        } else if (currentUser.role().name().equals("CANTEEN_ADMIN")) {
            if (!payment.getOrder().getCanteen().getId().equals(currentUser.canteenId())) {
                throw new com.canteengo.exception.AccessDeniedException("You do not have permission to view this payment");
            }
        }

        return toPaymentResponse(payment);
    }

    @Override
    public Page<PaymentResponse> getCanteenPayments(
            UUID canteenId,
            PaymentStatus status,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable,
            AuthenticatedUser currentUser) {
        Page<Payment> payments;
        if (status != null && startDate != null && endDate != null) {
            payments = paymentRepository.findAllByCanteenIdAndStatusAndDateRange(
                    canteenId, status, startDate, endDate, pageable);
        } else if (status != null) {
            payments = paymentRepository.findAllByCanteenIdAndStatus(canteenId, status, pageable);
        } else {
            payments = paymentRepository.findAllByCanteenId(canteenId, pageable);
        }
        return payments.map(this::toPaymentResponse);
    }

    private PaymentResponse toPaymentResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .orderId(payment.getOrder().getId())
                .paymentMethod(payment.getPaymentMethod().name())
                .paymentStatus(payment.getPaymentStatus().name())
                .amount(payment.getAmount())
                .razorpayPaymentId(payment.getRazorpayPaymentId())
                .paidAt(payment.getPaidAt())
                .createdAt(payment.getCreatedAt())
                .build();
    }
}
