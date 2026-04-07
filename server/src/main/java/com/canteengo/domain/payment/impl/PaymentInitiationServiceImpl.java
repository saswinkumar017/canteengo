package com.canteengo.domain.payment.impl;

import com.canteengo.domain.payment.PaymentInitiationService;
import com.canteengo.exception.BusinessRuleException;
import com.canteengo.model.entity.Order;
import com.canteengo.model.entity.Payment;
import com.canteengo.model.enums.PaymentMethod;
import com.canteengo.model.enums.PaymentStatus;
import com.canteengo.repository.PaymentRepository;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentInitiationServiceImpl implements PaymentInitiationService {

    private final PaymentRepository paymentRepository;
    private final RazorpayClient razorpayClient;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    @CircuitBreaker(name = "razorpay", fallbackMethod = "initiateFallback")
    @Retry(name = "razorpay")
    @TimeLimiter(name = "razorpay")
    public Payment initiate(Order order) {
        JSONObject razorpayOrder = new JSONObject();
        razorpayOrder.put("amount",
                order.getTotalAmount().multiply(java.math.BigDecimal.valueOf(100)).intValue());
        razorpayOrder.put("currency", "INR");
        razorpayOrder.put("receipt", order.getId().toString());

        try {
            com.razorpay.Order rzpOrder = razorpayClient.orders.create(razorpayOrder);
            String razorpayOrderId = rzpOrder.get("id");
            log.info("Razorpay order created: razorpayOrderId={}, orderId={}", razorpayOrderId, order.getId());

            Payment payment = Payment.builder()
                    .order(order)
                    .paymentMethod(PaymentMethod.ONLINE)
                    .paymentStatus(PaymentStatus.PENDING)
                    .amount(order.getTotalAmount())
                    .razorpayOrderId(razorpayOrderId)
                    .build();
            return paymentRepository.save(payment);
        } catch (RazorpayException e) {
            log.error("Razorpay order creation failed: {}", e.getMessage());
            throw new BusinessRuleException("Payment initiation failed. Please try again.");
        }
    }

    public Payment initiateFallback(Order order, Exception e) {
        log.error("Razorpay circuit breaker fallback triggered for order {}: {}", order.getId(), e.getMessage());
        throw new BusinessRuleException("Payment service is temporarily unavailable. Please try again shortly.");
    }
}
