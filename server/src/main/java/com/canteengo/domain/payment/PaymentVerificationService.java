package com.canteengo.domain.payment;

import com.canteengo.model.entity.Order;
import com.canteengo.model.entity.Payment;
import com.canteengo.model.enums.PaymentStatus;
import com.canteengo.security.dto.AuthenticatedUser;

public interface PaymentVerificationService {
    Payment verify(PaymentVerificationRequest request, AuthenticatedUser currentUser);

    record PaymentVerificationRequest(String orderId, String razorpayOrderId, String razorpayPaymentId, String razorpaySignature) {}
}
