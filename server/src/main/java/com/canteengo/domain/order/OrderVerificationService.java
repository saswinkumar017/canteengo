package com.canteengo.domain.order;

import com.canteengo.model.entity.Order;
import com.canteengo.security.dto.AuthenticatedUser;

public interface OrderVerificationService {
    OrderVerificationResult verifyByShortId(String shortId, AuthenticatedUser currentUser);

    record OrderVerificationResult(Order order, boolean alreadyDelivered, String message) {}
}
