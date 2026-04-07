package com.canteengo.domain.payment;

import com.canteengo.model.entity.Order;
import com.canteengo.model.entity.Payment;

public interface PaymentInitiationService {
    Payment initiate(Order order);
}
