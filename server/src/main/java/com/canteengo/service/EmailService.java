package com.canteengo.service;

import com.canteengo.event.OrderPaymentSuccessEvent;
import com.canteengo.model.entity.Order;
import com.canteengo.model.entity.OrderItem;

import java.util.List;

public interface EmailService {
    void sendOrderConfirmation(Order order, List<OrderItem> items);
    void sendOrderConfirmation(OrderPaymentSuccessEvent event);
}
