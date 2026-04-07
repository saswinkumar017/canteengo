package com.canteengo.service;

import com.canteengo.domain.payment.PaymentInitiationService;
import com.canteengo.domain.payment.PaymentQueryService;
import com.canteengo.domain.payment.PaymentVerificationService;
import com.canteengo.domain.payment.PaymentVerificationService.PaymentVerificationRequest;
import com.canteengo.domain.payment.PaymentWebhookService;
import com.canteengo.dto.response.OrderConfirmationResponse;
import com.canteengo.dto.response.PaymentResponse;
import com.canteengo.exception.BusinessRuleException;
import com.canteengo.exception.ResourceNotFoundException;
import com.canteengo.model.entity.Canteen;
import com.canteengo.model.entity.Foodcourt;
import com.canteengo.model.entity.Order;
import com.canteengo.model.entity.OrderItem;
import com.canteengo.model.enums.PaymentStatus;
import com.canteengo.repository.CanteenRepository;
import com.canteengo.repository.FoodcourtRepository;
import com.canteengo.repository.OrderItemRepository;
import com.canteengo.repository.OrderRepository;
import com.canteengo.repository.PaymentRepository;
import com.canteengo.security.dto.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentInitiationService paymentInitiationService;
    private final PaymentVerificationService paymentVerificationService;
    private final PaymentWebhookService paymentWebhookService;
    private final PaymentQueryService paymentQueryService;
    private final OrderItemRepository orderItemRepository;
    private final CanteenRepository canteenRepository;
    private final FoodcourtRepository foodcourtRepository;

    @Override
    @Transactional
    public String initiatePayment(Order order) {
        return paymentInitiationService.initiate(order).getRazorpayOrderId();
    }

    @Override
    @Transactional
    public OrderConfirmationResponse verify(VerifyPaymentRequest request, AuthenticatedUser currentUser) {
        PaymentVerificationRequest domainRequest = new PaymentVerificationRequest(
                request.orderId().toString(),
                request.razorpayOrderId(),
                request.razorpayPaymentId(),
                request.razorpaySignature()
        );

        var payment = paymentVerificationService.verify(domainRequest, currentUser);
        Order order = payment.getOrder();

        List<OrderItem> items = orderItemRepository.findAllByOrderId(order.getId());

        String canteenName = canteenRepository
                .findById(order.getCanteen().getId())
                .map(Canteen::getName).orElse("");
        String foodcourtName = foodcourtRepository
                .findById(order.getFoodcourt().getId())
                .map(Foodcourt::getName).orElse("");

        List<OrderConfirmationResponse.OrderItemResponse> itemResponses = items.stream()
                .map(item -> new OrderConfirmationResponse.OrderItemResponse(
                        item.getFood().getId(),
                        item.getFood().getName(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getSubtotal()
                ))
                .collect(Collectors.toList());

        return OrderConfirmationResponse.builder()
                .id(order.getId())
                .shortId(order.getShortId())
                .orderStatus(order.getOrderStatus().name())
                .paymentStatus(order.getPaymentStatus().name())
                .totalAmount(order.getTotalAmount())
                .canteenName(canteenName)
                .foodcourtName(foodcourtName)
                .items(itemResponses)
                .createdAt(order.getCreatedAt())
                .message("Payment confirmed. Show QR or reference " + order.getShortId() + " at the foodcourt counter.")
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByOrderId(UUID orderId, AuthenticatedUser currentUser) {
        return paymentQueryService.getByOrderId(orderId, currentUser);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PaymentResponse> getCanteenPayments(
            UUID canteenId,
            PaymentStatus status,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable,
            AuthenticatedUser currentUser) {
        return paymentQueryService.getCanteenPayments(
                canteenId, status, startDate, endDate, pageable, currentUser);
    }

    @Override
    @Transactional
    public void handleRazorpayWebhook(String webhookBody, String signature) {
        paymentWebhookService.handleWebhook(webhookBody, signature);
    }
}
