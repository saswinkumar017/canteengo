package com.canteengo.domain.payment;

import com.canteengo.dto.response.PaymentResponse;
import com.canteengo.model.entity.Payment;
import com.canteengo.model.enums.PaymentStatus;
import com.canteengo.security.dto.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.UUID;

public interface PaymentQueryService {
    PaymentResponse getByOrderId(UUID orderId, AuthenticatedUser currentUser);

    Page<PaymentResponse> getCanteenPayments(
            UUID canteenId,
            PaymentStatus status,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable,
            AuthenticatedUser currentUser);
}
