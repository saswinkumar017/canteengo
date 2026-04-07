package com.canteengo.service;

import com.canteengo.dto.request.CreateAppOrderRequest;
import com.canteengo.dto.request.CreatePosOrderRequest;
import com.canteengo.dto.response.OrderVerificationResponse;
import com.canteengo.model.entity.Order;
import com.canteengo.model.enums.OrderSource;
import com.canteengo.model.enums.OrderStatus;
import com.canteengo.security.dto.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderService {

    record CreateOrderItemRequest(UUID foodId, Integer quantity) {}

    record CreateOrderRequest(UUID canteenId, UUID foodcourtId, String orderSource, String paymentMethod, List<CreateOrderItemRequest> items, String notes) {}

    record UpdateStatusRequest(String status, String notes) {}

    record OrderItemResponse(UUID id, UUID foodId, String foodName, Integer quantity, BigDecimal unitPrice, BigDecimal subtotal) {}

    record VerifiedOrderItemResponse(String foodName, Integer quantity, BigDecimal subtotal) {}

    record OrderResponse(UUID id, String shortId, UUID userId, String userName, UUID canteenId, String canteenName, UUID foodcourtId, String foodcourtName, String orderSource, String orderStatus, String paymentMethod, String paymentStatus, BigDecimal totalAmount, String notes, List<OrderItemResponse> items, LocalDateTime createdAt) {}

    record RevenueReport(LocalDateTime startDate, LocalDateTime endDate, BigDecimal totalRevenue, Long orderCount) {}

    OrderResponse create(AuthenticatedUser currentUser, CreateOrderRequest request);

    Optional<OrderResponse> getById(UUID id, UUID canteenId, UUID foodcourtId);

    Page<OrderResponse> listByCanteen(UUID canteenId, Pageable pageable);

    Page<OrderResponse> listByFoodcourt(UUID foodcourtId, Pageable pageable);

    Page<OrderResponse> listByUser(UUID userId, Pageable pageable);

    OrderResponse updateOrderStatus(UUID id, OrderStatus newStatus, AuthenticatedUser currentUser);

    RevenueReport getRevenueReport(UUID canteenId, LocalDateTime start, LocalDateTime end);

    List<OrderResponse> getPendingOrders(UUID foodcourtId);

    OrderResponse createPosOrder(CreatePosOrderRequest request, AuthenticatedUser currentUser);

    OrderResponse createAppOrder(CreateAppOrderRequest request, AuthenticatedUser currentUser);

    OrderResponse confirmOrderPayment(UUID orderId);

    OrderVerificationResponse verifyOrderByShortId(String shortId, AuthenticatedUser currentUser);

    List<OrderResponse> getTodaysOrders(UUID foodcourtId);

    Page<OrderResponse> getMyOrders(Pageable pageable, AuthenticatedUser currentUser);

    OrderResponse getOrderById(UUID orderId, AuthenticatedUser currentUser);

    List<OrderResponse> getLiveOrders(AuthenticatedUser currentUser);

    Page<OrderResponse> getCanteenOrders(
            UUID canteenId,
            OrderStatus status,
            OrderSource source,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable,
            AuthenticatedUser currentUser);
}
