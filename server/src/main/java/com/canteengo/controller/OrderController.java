package com.canteengo.controller;

import com.canteengo.dto.request.CreateAppOrderRequest;
import com.canteengo.dto.request.CreatePosOrderRequest;
import com.canteengo.dto.request.LookupOrderRequest;
import com.canteengo.dto.request.UpdateOrderStatusRequest;
import com.canteengo.model.enums.OrderSource;
import com.canteengo.model.enums.OrderStatus;
import com.canteengo.dto.response.ApiResponse;
import com.canteengo.dto.response.OrderVerificationResponse;
import com.canteengo.dto.response.PageResponse;
import com.canteengo.security.dto.AuthenticatedUser;
import com.canteengo.service.OrderService;
import com.canteengo.service.OrderService.OrderResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Order management for customers and foodcourt admins")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Create a new order (customer app)")
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(
            @Valid @RequestBody CreateAppOrderRequest request,
            AuthenticatedUser currentUser) {
        OrderResponse response = orderService.createAppOrder(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Order created successfully"));
    }

    @PostMapping("/pos")
    @PreAuthorize("hasRole('CANTEEN_ADMIN') or hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Create a POS order (cash payment, immediate confirmation)")
    public ResponseEntity<ApiResponse<OrderResponse>> createPosOrder(
            @Valid @RequestBody CreatePosOrderRequest request,
            AuthenticatedUser currentUser) {
        OrderResponse response = orderService.createPosOrder(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "POS order created successfully"));
    }

    @PostMapping("/app")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Create an app order with stock deduction")
    public ResponseEntity<ApiResponse<OrderResponse>> createAppOrder(
            @Valid @RequestBody CreateAppOrderRequest request,
            AuthenticatedUser currentUser) {
        OrderResponse response = orderService.createAppOrder(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "App order created successfully"));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Get current user's orders (paginated)")
    public ResponseEntity<ApiResponse<PageResponse<OrderResponse>>> getMyOrders(
            @PageableDefault(size = 20) Pageable pageable,
            AuthenticatedUser currentUser) {
        Page<OrderResponse> orders = orderService.getMyOrders(pageable, currentUser);
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(orders)));
    }

    @GetMapping("/me/{orderId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Get a specific order for the current user")
    public ResponseEntity<ApiResponse<OrderResponse>> getMyOrder(
            @PathVariable UUID orderId,
            AuthenticatedUser currentUser) {
        OrderResponse response = orderService.getOrderById(orderId, currentUser);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/foodcourt")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "List all orders for the foodcourt (paginated)")
    public ResponseEntity<ApiResponse<PageResponse<OrderResponse>>> listFoodcourtOrders(
            @PageableDefault(size = 20) Pageable pageable,
            AuthenticatedUser currentUser) {
        Page<OrderResponse> orders = orderService.listByFoodcourt(currentUser.foodcourtId(), pageable);
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(orders)));
    }

    @GetMapping("/canteen")
    @PreAuthorize("hasRole('CANTEEN_ADMIN')")
    @Operation(summary = "List orders for a specific canteen (paginated)")
    public ResponseEntity<ApiResponse<PageResponse<OrderResponse>>> getCanteenOrders(
            @RequestParam UUID canteenId,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) OrderSource source,
            @RequestParam(required = false) LocalDateTime startDate,
            @RequestParam(required = false) LocalDateTime endDate,
            @PageableDefault(size = 20) Pageable pageable,
            AuthenticatedUser currentUser) {
        Page<OrderResponse> orders = orderService.getCanteenOrders(
                canteenId, status, source, startDate, endDate, pageable, currentUser);
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(orders)));
    }

    @GetMapping("/foodcourt/pending")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Get confirmed orders awaiting preparation")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getPendingOrders(
            AuthenticatedUser currentUser) {
        List<OrderResponse> orders = orderService.getPendingOrders(currentUser.foodcourtId());
        return ResponseEntity.ok(ApiResponse.success(orders));
    }

    @GetMapping("/foodcourt/today")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Get today's confirmed orders for the foodcourt")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getTodaysOrders(
            AuthenticatedUser currentUser) {
        List<OrderResponse> orders = orderService.getTodaysOrders(currentUser.foodcourtId());
        return ResponseEntity.ok(ApiResponse.success(orders));
    }

    @GetMapping("/foodcourt/live")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Get all active (non-completed) orders for live kitchen view")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getLiveOrders(
            AuthenticatedUser currentUser) {
        List<OrderResponse> orders = orderService.getLiveOrders(currentUser);
        return ResponseEntity.ok(ApiResponse.success(orders));
    }

    @PutMapping("/{orderId}/status")
    @PreAuthorize("hasRole('CANTEEN_ADMIN') or hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Update order status (PREPARING, READY, PICKED_UP, CANCELLED)")
    public ResponseEntity<ApiResponse<OrderResponse>> updateOrderStatus(
            @PathVariable UUID orderId,
            @Valid @RequestBody UpdateOrderStatusRequest request,
            AuthenticatedUser currentUser) {
        OrderResponse response = orderService.updateOrderStatus(orderId, request.getStatus(), currentUser);
        return ResponseEntity.ok(ApiResponse.success(response, "Order status updated"));
    }

    @PostMapping("/{orderId}/confirm")
    @PreAuthorize("hasRole('CANTEEN_ADMIN') or hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Manually confirm an order (bypass payment)")
    public ResponseEntity<ApiResponse<OrderResponse>> confirmOrder(
            @PathVariable UUID orderId,
            AuthenticatedUser currentUser) {
        OrderResponse response = orderService.confirmOrderPayment(orderId);
        return ResponseEntity.ok(ApiResponse.success(response, "Order confirmed"));
    }

    @PostMapping("/verify/ref")
    @PreAuthorize("hasRole('CANTEEN_ADMIN') or hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Verify order by short ID for food pickup")
    public ResponseEntity<ApiResponse<OrderVerificationResponse>> verifyOrder(
            @Valid @RequestBody LookupOrderRequest request,
            AuthenticatedUser currentUser) {
        OrderVerificationResponse response = orderService.verifyOrderByShortId(request.getShortId(), currentUser);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
