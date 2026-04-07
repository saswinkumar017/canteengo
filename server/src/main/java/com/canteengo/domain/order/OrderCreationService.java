package com.canteengo.domain.order;

import com.canteengo.dto.request.CreateAppOrderRequest;
import com.canteengo.dto.request.CreatePosOrderRequest;
import com.canteengo.model.entity.Order;
import com.canteengo.security.dto.AuthenticatedUser;

public interface OrderCreationService {
    Order createOrder(AuthenticatedUser currentUser, OrderCreationRequest request);
    Order createPosOrder(CreatePosOrderRequest request, AuthenticatedUser currentUser);
    Order createAppOrder(CreateAppOrderRequest request, AuthenticatedUser currentUser);
}
