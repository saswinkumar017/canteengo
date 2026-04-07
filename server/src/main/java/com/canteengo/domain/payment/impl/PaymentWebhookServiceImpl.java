package com.canteengo.domain.payment.impl;

import com.canteengo.domain.payment.PaymentWebhookService;
import com.canteengo.event.OrderPaymentSuccessEvent;
import com.canteengo.model.entity.Order;
import com.canteengo.model.entity.OrderItem;
import com.canteengo.model.entity.Payment;
import com.canteengo.model.enums.OrderStatus;
import com.canteengo.model.enums.PaymentStatus;
import com.canteengo.repository.OrderItemRepository;
import com.canteengo.repository.OrderRepository;
import com.canteengo.repository.PaymentRepository;
import com.canteengo.repository.QrTokenRepository;
import com.canteengo.service.QrService;
import com.canteengo.shared.ShortIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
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
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentWebhookServiceImpl implements PaymentWebhookService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final QrService qrService;
    private final QrTokenRepository qrTokenRepository;
    private final ShortIdGenerator shortIdGenerator;
    private final ApplicationEventPublisher eventPublisher;
    private final String webhookSecret;

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void handleWebhook(String webhookBody, String signature) {
        try {
            String expected = hmacSha256(webhookBody, webhookSecret);
            if (!MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8))) {
                log.warn("Razorpay webhook signature mismatch");
                return;
            }
        } catch (Exception e) {
            log.warn("Razorpay webhook HMAC error: {}", e.getMessage());
            return;
        }

        JSONObject event = new JSONObject(webhookBody);
        String eventType = event.getString("event");
        JSONObject payload = event.getJSONObject("payload");

        if (!"payment.captured".equals(eventType)) {
            log.info("Unhandled webhook event: {}", eventType);
            return;
        }

        JSONObject orderObject = payload.getJSONObject("order");
        String razorpayOrderId = orderObject.getString("id");
        String razorpayPaymentId = payload.getJSONObject("payment").getString("entity");

        Payment existingPayment = paymentRepository.findByRazorpayPaymentId(razorpayPaymentId).orElse(null);
        if (existingPayment != null && existingPayment.getPaymentStatus() == PaymentStatus.PAID) {
            log.info("Webhook: payment already processed razorpayPaymentId={}", razorpayPaymentId);
            return;
        }

        Payment payment = paymentRepository.findByRazorpayOrderIdForUpdate(razorpayOrderId).orElse(null);
        if (payment == null) {
            log.warn("Webhook: payment not found for razorpayOrderId={}", razorpayOrderId);
            return;
        }

        if (payment.getPaymentStatus() == PaymentStatus.PAID) {
            log.info("Webhook: payment already processed razorpayOrderId={}", razorpayOrderId);
            return;
        }

        payment.setPaymentStatus(PaymentStatus.PAID);
        payment.setRazorpayPaymentId(razorpayPaymentId);
        payment.setPaidAt(LocalDateTime.now());
        paymentRepository.save(payment);

        Order order = payment.getOrder();
        String shortId = shortIdGenerator.generateAndAssign(order.getFoodcourt().getId());
        order.setShortId(shortId);
        order.setOrderStatus(OrderStatus.CONFIRMED);
        order.setPaymentStatus(PaymentStatus.PAID);
        orderRepository.save(order);

        if (!qrTokenRepository.existsByOrderIdAndIsUsedFalse(order.getId())) {
            qrService.generateQrToken(order);
        }

        List<OrderItem> items = orderItemRepository.findAllByOrderId(order.getId());
        publishPaymentSuccessEvent(order, items);

        log.info("Webhook: payment captured for order {}", order.getId());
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

    private String hmacSha256(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hmacBytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return bytesToHex(hmacBytes);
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
