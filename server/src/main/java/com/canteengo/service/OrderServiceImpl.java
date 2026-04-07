package com.canteengo.service;

import com.canteengo.domain.order.OrderCreationRequest;
import com.canteengo.domain.order.OrderCreationService;
import com.canteengo.domain.order.OrderQueryService;
import com.canteengo.domain.order.OrderQueryService.RevenueSummary;
import com.canteengo.domain.order.OrderStatusService;
import com.canteengo.domain.order.OrderVerificationService;
import com.canteengo.domain.order.OrderVerificationService.OrderVerificationResult;
import com.canteengo.dto.request.CreateAppOrderRequest;
import com.canteengo.dto.request.CreateOrderRequest;
import com.canteengo.dto.request.CreatePosOrderRequest;
import com.canteengo.dto.request.OrderItemRequest;
import com.canteengo.dto.response.OrderVerificationResponse;
import com.canteengo.exception.BusinessRuleException;
import com.canteengo.exception.ResourceNotFoundException;
import com.canteengo.model.entity.Order;
import com.canteengo.model.entity.OrderItem;
import com.canteengo.model.entity.User;
import com.canteengo.model.enums.OrderSource;
import com.canteengo.model.enums.OrderStatus;
import com.canteengo.model.enums.PaymentMethod;
import com.canteengo.model.enums.PaymentStatus;
import com.canteengo.repository.OrderItemRepository;
import com.canteengo.repository.OrderRepository;
import com.canteengo.repository.UserRepository;
import com.canteengo.security.dto.AuthenticatedUser;
import com.canteengo.shared.ShortIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderCreationService orderCreationService;
    private final OrderStatusService orderStatusService;
    private final OrderQueryService orderQueryService;
    private final OrderVerificationService orderVerificationService;
    private final ShortIdGenerator shortIdGenerator;
    private final OrderItemRepository orderItemRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public OrderResponse create(AuthenticatedUser currentUser, CreateOrderRequest request) {
        List<OrderCreationRequest.OrderItemRequest> items = request.items().stream()
                .map(i -> new OrderCreationRequest.OrderItemRequest(i.foodId(), i.quantity()))
                .collect(Collectors.toList());

        OrderCreationRequest domainRequest = new OrderCreationRequest(
                request.canteenId(), request.foodcourtId(),
                request.orderSource(), request.paymentMethod(),
                items, request.notes(), false);

        Order order = orderCreationService.createOrder(currentUser, domainRequest);
        return toOrderResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse createPosOrder(CreatePosOrderRequest request, AuthenticatedUser currentUser) {
        Order order = orderCreationService.createPosOrder(request, currentUser);
        return toOrderResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse createAppOrder(CreateAppOrderRequest request, AuthenticatedUser currentUser) {
        Order order = orderCreationService.createAppOrder(request, currentUser);
        return toOrderResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse confirmOrderPayment(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (order.getShortId() == null || order.getShortId().isBlank()) {
            String shortId = shortIdGenerator.generateAndAssign(order.getFoodcourt().getId());
            order.setShortId(shortId);
        }

        order = orderStatusService.confirmPayment(order);
        return toOrderResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(UUID id, OrderStatus newStatus, AuthenticatedUser currentUser) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        order = orderStatusService.updateStatus(order, newStatus, currentUser);
        return toOrderResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderVerificationResponse verifyOrderByShortId(String shortId, AuthenticatedUser currentUser) {
        OrderVerificationResult result = orderVerificationService.verifyByShortId(shortId, currentUser);
        Order order = result.order();

        if (result.alreadyDelivered()) {
            return buildAlreadyDeliveredResponse(order);
        }

        return buildOrderVerificationResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrderResponse> getById(UUID id, UUID canteenId, UUID foodcourtId) {
        return orderQueryService.findById(id, canteenId, foodcourtId)
                .map(this::toOrderResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderResponse> listByCanteen(UUID canteenId, Pageable pageable) {
        return orderQueryService.findByCanteen(canteenId, pageable)
                .map(this::toOrderResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderResponse> listByFoodcourt(UUID foodcourtId, Pageable pageable) {
        return orderQueryService.findByFoodcourt(foodcourtId, pageable)
                .map(this::toOrderResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderResponse> listByUser(UUID userId, Pageable pageable) {
        return orderQueryService.findByUser(userId, pageable)
                .map(this::toOrderResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public RevenueReport getRevenueReport(UUID canteenId, LocalDateTime start, LocalDateTime end) {
        RevenueSummary summary = orderQueryService.getRevenueSummary(canteenId, start, end);
        return new RevenueReport(summary.startDate(), summary.endDate(), summary.totalRevenue(), summary.orderCount());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getPendingOrders(UUID foodcourtId) {
        return orderQueryService.findPendingOrders(foodcourtId).stream()
                .map(this::toOrderResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getTodaysOrders(UUID foodcourtId) {
        return orderQueryService.findTodaysOrders(foodcourtId).stream()
                .map(this::toOrderResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderResponse> getMyOrders(Pageable pageable, AuthenticatedUser currentUser) {
        return orderQueryService.findByUser(currentUser.userId(), pageable)
                .map(this::toOrderResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(UUID orderId, AuthenticatedUser currentUser) {
        Order order = orderRepository.findByIdAndUserId(orderId, currentUser.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        return toOrderResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getLiveOrders(AuthenticatedUser currentUser) {
        return orderQueryService.findLiveOrders(currentUser.foodcourtId()).stream()
                .map(this::toOrderResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderResponse> getCanteenOrders(
            UUID canteenId,
            OrderStatus status,
            OrderSource source,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable,
            AuthenticatedUser currentUser) {
        return orderQueryService.findCanteenOrders(canteenId, status, source, startDate, endDate, pageable)
                .map(this::toOrderResponse);
    }

    private OrderVerificationResponse buildAlreadyDeliveredResponse(Order order) {
        User deliveredByUser = null;
        if (order.getCompletedByUserId() != null) {
            deliveredByUser = userRepository.findById(order.getCompletedByUserId()).orElse(null);
        }
        return OrderVerificationResponse.builder()
                .alreadyDelivered(true)
                .message("Order already picked up")
                .orderId(order.getId())
                .shortId(order.getShortId())
                .orderStatus(order.getOrderStatus().name())
                .canteenId(order.getCanteen().getId())
                .foodcourtId(order.getFoodcourt().getId())
                .totalAmount(order.getTotalAmount())
                .createdAt(order.getCreatedAt())
                .deliveredAt(order.getCompletedAt())
                .deliveredBy(deliveredByUser != null ? deliveredByUser.getName() : null)
                .build();
    }

    private OrderVerificationResponse buildOrderVerificationResponse(Order order) {
        List<OrderItem> items = order.getItems() != null ? order.getItems()
                : orderItemRepository.findAllByOrderId(order.getId());
        List<OrderVerificationResponse.OrderItemResponse> itemResponses = items.stream()
                .map(item -> OrderVerificationResponse.OrderItemResponse.builder()
                        .foodName(item.getFood().getName())
                        .quantity(item.getQuantity())
                        .subtotal(item.getSubtotal())
                        .build())
                .collect(Collectors.toList());

        return OrderVerificationResponse.builder()
                .alreadyDelivered(false)
                .orderId(order.getId())
                .shortId(order.getShortId())
                .orderStatus(order.getOrderStatus().name())
                .canteenId(order.getCanteen().getId())
                .foodcourtId(order.getFoodcourt().getId())
                .totalAmount(order.getTotalAmount())
                .items(itemResponses)
                .createdAt(order.getCreatedAt())
                .build();
    }

    private OrderResponse toOrderResponse(Order order) {
        List<OrderItem> items = order.getItems() != null ? order.getItems()
                : orderItemRepository.findAllByOrderId(order.getId());
        List<OrderItemResponse> itemResponses = items.stream()
                .map(this::toOrderItemResponse)
                .collect(Collectors.toList());

        return new OrderResponse(
                order.getId(),
                order.getShortId(),
                order.getUser() != null ? order.getUser().getId() : null,
                order.getUser() != null ? order.getUser().getName() : null,
                order.getCanteen().getId(),
                order.getCanteen().getName(),
                order.getFoodcourt().getId(),
                order.getFoodcourt().getName(),
                order.getOrderSource().name(),
                order.getOrderStatus().name(),
                order.getPaymentMethod().name(),
                order.getPaymentStatus().name(),
                order.getTotalAmount(),
                order.getNotes(),
                itemResponses,
                order.getCreatedAt()
        );
    }

    private OrderItemResponse toOrderItemResponse(OrderItem item) {
        return new OrderItemResponse(
                item.getId(),
                item.getFood().getId(),
                item.getFood().getName(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getSubtotal()
        );
    }
}
