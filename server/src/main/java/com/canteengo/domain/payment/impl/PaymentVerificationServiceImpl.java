package com.canteengo.domain.payment.impl;

import com.canteengo.domain.payment.PaymentVerificationService;
import com.canteengo.domain.payment.PaymentVerificationService.PaymentVerificationRequest;
import com.canteengo.event.OrderPaymentSuccessEvent;
import com.canteengo.exception.BusinessRuleException;
import com.canteengo.exception.PaymentVerificationException;
import com.canteengo.exception.ResourceNotFoundException;
import com.canteengo.model.entity.Order;
import com.canteengo.model.entity.OrderItem;
import com.canteengo.model.entity.Payment;
import com.canteengo.model.enums.OrderStatus;
import com.canteengo.model.enums.PaymentStatus;
import com.canteengo.repository.OrderItemRepository;
import com.canteengo.repository.OrderRepository;
import com.canteengo.repository.PaymentRepository;
import com.canteengo.security.dto.AuthenticatedUser;
import com.canteengo.service.QrService;
import com.canteengo.shared.ShortIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentVerificationServiceImpl implements PaymentVerificationService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final QrService qrService;
    private final ShortIdGenerator shortIdGenerator;
    private final ApplicationEventPublisher eventPublisher;
    private final String razorpaySecret;

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public Payment verify(PaymentVerificationRequest request, AuthenticatedUser currentUser) {
        Order order = orderRepository
                .findByIdAndUserIdForUpdate(UUID.fromString(request.orderId()), currentUser.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (order.getOrderStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new BusinessRuleException("Order already processed");
        }

        Payment payment = paymentRepository
                .findByOrderIdForUpdate(order.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment record not found"));

        if (payment.getPaymentStatus() == PaymentStatus.PAID) {
            log.info("Payment already processed for order: {}, returning existing payment", order.getId());
            return payment;
        }

        if (!payment.getRazorpayOrderId().equals(request.razorpayOrderId())) {
            throw new PaymentVerificationException("Payment verification failed");
        }

        String payload = request.razorpayOrderId() + "|" + request.razorpayPaymentId();
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(razorpaySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hmacBytes = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            String expected = bytesToHex(hmacBytes);

            if (!MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8),
                    request.razorpaySignature().getBytes(StandardCharsets.UTF_8))) {
                log.warn("HMAC verification failed for order: {}", order.getId());
                throw new PaymentVerificationException("Payment verification failed");
            }
        } catch (Exception e) {
            if (e instanceof PaymentVerificationException) throw (PaymentVerificationException) e;
            log.warn("HMAC verification error for order: {} — {}", order.getId(), e.getMessage());
            throw new PaymentVerificationException("Payment verification failed");
        }

        payment.setPaymentStatus(PaymentStatus.PAID);
        payment.setRazorpayPaymentId(request.razorpayPaymentId());
        payment.setRazorpaySignature(request.razorpaySignature());
        payment.setPaidAt(LocalDateTime.now());
        paymentRepository.save(payment);

        String shortId = shortIdGenerator.generateAndAssign(order.getFoodcourt().getId());
        order.setShortId(shortId);
        order.setOrderStatus(OrderStatus.CONFIRMED);
        order.setPaymentStatus(PaymentStatus.PAID);
        orderRepository.save(order);

        qrService.generateQrToken(order);

        List<OrderItem> items = orderItemRepository.findAllByOrderId(order.getId());
        publishPaymentSuccessEvent(order, items);

        return payment;
    }

    private void publishPaymentSuccessEvent(Order order, List<OrderItem> items) {
        OrderPaymentSuccessEvent event = OrderPaymentSuccessEvent.from(order, items);
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        eventPublisher.publishEvent(event);
                    }
                }
        );
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    }
}
