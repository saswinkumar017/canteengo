package com.canteengo.domain.order.impl;

import com.canteengo.domain.order.OrderCreationRequest;
import com.canteengo.domain.order.OrderCreationService;
import com.canteengo.dto.request.CreateAppOrderRequest;
import com.canteengo.dto.request.CreatePosOrderRequest;
import com.canteengo.dto.request.OrderItemRequest;
import com.canteengo.exception.BusinessRuleException;
import com.canteengo.exception.ResourceNotFoundException;
import com.canteengo.exception.ValidationException;
import com.canteengo.model.entity.*;
import com.canteengo.model.enums.OrderSource;
import com.canteengo.model.enums.OrderStatus;
import com.canteengo.model.enums.PaymentMethod;
import com.canteengo.model.enums.PaymentStatus;
import com.canteengo.repository.*;
import com.canteengo.security.SecurityUtils;
import com.canteengo.security.dto.AuthenticatedUser;
import com.canteengo.shared.ShortIdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderCreationServiceImpl implements OrderCreationService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final FoodRepository foodRepository;
    private final UserRepository userRepository;
    private final CanteenRepository canteenRepository;
    private final FoodcourtRepository foodcourtRepository;
    private final SecurityUtils securityUtils;
    private final ShortIdGenerator shortIdGenerator;

    @Override
    @Transactional
    public Order createOrder(AuthenticatedUser currentUser, OrderCreationRequest request) {
        validateItems(request.items());
        validateCanteenAndFoodcourt(request);

        Canteen canteen = getCanteen(request.canteenId(), currentUser);
        Foodcourt foodcourt = getFoodcourt(request.foodcourtId(), canteen);
        User user = getUser(currentUser);

        OrderCreationResult result = buildOrderAndItems(canteen, foodcourt, user, request.items(), request.notes(), OrderStatus.PENDING_PAYMENT, PaymentStatus.PENDING, PaymentMethod.valueOf(request.paymentMethod()), OrderSource.valueOf(request.orderSource()), null);

        log.info("Order created (pending payment): id={}, userId={}, total={}", result.order().getId(), currentUser.userId(), result.totalAmount());
        return result.order();
    }

    @Override
    @Transactional
    public Order createPosOrder(CreatePosOrderRequest request, AuthenticatedUser currentUser) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new ValidationException("At least one order item is required");
        }

        Canteen canteen = canteenRepository.findById(request.getCanteenId())
                .orElseThrow(() -> new ResourceNotFoundException("Canteen not found"));
        Foodcourt foodcourt = foodcourtRepository.findById(request.getFoodcourtId())
                .orElseThrow(() -> new ResourceNotFoundException("Foodcourt not found"));

        User createdBy = currentUser.userId() != null
                ? userRepository.findById(currentUser.userId()).orElse(null) : null;

        OrderCreationResult result = buildPosOrderAndItems(canteen, foodcourt, createdBy, request.getItems(), request.getNotes());

        log.info("POS order created: orderId={}, shortId={}, total={}", result.order().getId(), result.order().getShortId(), result.totalAmount());
        return result.order();
    }

    @Override
    @Transactional
    public Order createAppOrder(CreateAppOrderRequest request, AuthenticatedUser currentUser) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new ValidationException("At least one order item is required");
        }

        Canteen canteen = canteenRepository.findByIdAndCollegeIdAndIsActiveTrue(request.getCanteenId(),
                securityUtils.getCurrentCollegeId())
                .orElseThrow(() -> new ResourceNotFoundException("Canteen not found"));
        Foodcourt foodcourt = foodcourtRepository.findByIdAndCanteenIdAndIsActiveTrue(request.getFoodcourtId(), canteen.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Foodcourt not found"));

        User user = userRepository.findById(currentUser.userId())
                .filter(u -> u.getIsActive())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        OrderCreationResult result = buildAppOrderAndItems(canteen, foodcourt, user, request.getItems(), request.getNotes(), request.getQrRequired() != null && request.getQrRequired(), request.getPaymentMethod());

        log.info("APP order created: orderId={}, userId={}, total={}", result.order().getId(), currentUser.userId(), result.totalAmount());
        return result.order();
    }

    private void validateItems(List<OrderCreationRequest.OrderItemRequest> items) {
        if (items == null || items.isEmpty()) {
            throw new ValidationException("At least one order item is required");
        }
    }

    private void validateCanteenAndFoodcourt(OrderCreationRequest request) {
        if (request.canteenId() == null || request.foodcourtId() == null) {
            throw new ValidationException("Canteen and foodcourt are required");
        }
    }

    private Canteen getCanteen(UUID canteenId, AuthenticatedUser currentUser) {
        return canteenRepository.findByIdAndCollegeIdAndIsActiveTrue(canteenId,
                currentUser.collegeId() != null ? currentUser.collegeId() : securityUtils.getCurrentCollegeId())
                .orElseThrow(() -> new ResourceNotFoundException("Canteen not found"));
    }

    private Foodcourt getFoodcourt(UUID foodcourtId, Canteen canteen) {
        return foodcourtRepository.findByIdAndCanteenIdAndIsActiveTrue(foodcourtId, canteen.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Foodcourt not found"));
    }

    private User getUser(AuthenticatedUser currentUser) {
        if (currentUser.userId() == null) return null;
        return userRepository.findById(currentUser.userId())
                .filter(u -> u.getIsActive())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private OrderCreationResult buildOrderAndItems(Canteen canteen, Foodcourt foodcourt, User user,
                                                    List<OrderCreationRequest.OrderItemRequest> itemRequests,
                                                    String notes, OrderStatus status, PaymentStatus paymentStatus,
                                                    PaymentMethod paymentMethod, OrderSource source, Boolean qrRequired) {
        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (OrderCreationRequest.OrderItemRequest itemRequest : itemRequests) {
            Food food = foodRepository.findByIdAndIsAvailableTrue(itemRequest.foodId())
                    .orElseThrow(() -> new ResourceNotFoundException("Food not found: " + itemRequest.foodId()));

            if (itemRequest.quantity() <= 0) {
                throw new ValidationException("Quantity must be positive for food: " + food.getName());
            }

            if (status == OrderStatus.PENDING_PAYMENT) {
                int rows = foodRepository.decrementStockAtomic(food.getId(), itemRequest.quantity());
                if (rows == 0) {
                    throw new BusinessRuleException("Insufficient stock for food: " + food.getName());
                }
            }

            BigDecimal subtotal = food.getPrice().multiply(BigDecimal.valueOf(itemRequest.quantity()));
            totalAmount = totalAmount.add(subtotal);

            OrderItem item = OrderItem.builder()
                    .food(food)
                    .foodcourt(foodcourt)
                    .quantity(itemRequest.quantity())
                    .unitPrice(food.getPrice())
                    .subtotal(subtotal)
                    .build();
            orderItems.add(item);
        }

        Order order = Order.builder()
                .user(user)
                .canteen(canteen)
                .foodcourt(foodcourt)
                .orderSource(source)
                .paymentMethod(paymentMethod)
                .orderStatus(status)
                .paymentStatus(paymentStatus)
                .totalAmount(totalAmount)
                .notes(notes)
                .qrRequired(qrRequired != null && qrRequired)
                .build();

        if (user != null) {
            order.setCreatedBy(user);
        }

        order = orderRepository.save(order);

        for (OrderItem item : orderItems) {
            item.setOrder(order);
        }
        orderItemRepository.saveAll(orderItems);

        return new OrderCreationResult(order, totalAmount);
    }

    private OrderCreationResult buildPosOrderAndItems(Canteen canteen, Foodcourt foodcourt, User createdBy,
                                                       List<OrderItemRequest> itemRequests, String notes) {
        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (OrderItemRequest itemRequest : itemRequests) {
            Food food = foodRepository.findByIdAndIsAvailableTrue(itemRequest.getFoodId())
                    .orElseThrow(() -> new ResourceNotFoundException("Food not found: " + itemRequest.getFoodId()));

            int rows = foodRepository.decrementStockAtomic(food.getId(), itemRequest.getQuantity());
            if (rows == 0) {
                throw new BusinessRuleException("Insufficient stock for food: " + food.getName());
            }

            BigDecimal subtotal = food.getPrice().multiply(BigDecimal.valueOf(itemRequest.getQuantity()));
            totalAmount = totalAmount.add(subtotal);

            OrderItem item = OrderItem.builder()
                    .food(food)
                    .foodcourt(foodcourt)
                    .quantity(itemRequest.getQuantity())
                    .unitPrice(food.getPrice())
                    .subtotal(subtotal)
                    .build();
            orderItems.add(item);
        }

        String shortId = shortIdGenerator.generateAndAssign(foodcourt.getId());

        Order order = Order.builder()
                .shortId(shortId)
                .qrRequired(false)
                .user(null)
                .canteen(canteen)
                .foodcourt(foodcourt)
                .orderSource(OrderSource.POS)
                .paymentMethod(PaymentMethod.CASH)
                .orderStatus(OrderStatus.CONFIRMED)
                .paymentStatus(PaymentStatus.PAID)
                .totalAmount(totalAmount)
                .notes(notes)
                .createdBy(createdBy)
                .build();

        order = orderRepository.save(order);

        for (OrderItem item : orderItems) {
            item.setOrder(order);
        }
        orderItemRepository.saveAll(orderItems);

        return new OrderCreationResult(order, totalAmount);
    }

    private OrderCreationResult buildAppOrderAndItems(Canteen canteen, Foodcourt foodcourt, User user,
                                                       List<OrderItemRequest> itemRequests, String notes, boolean qrRequired, String paymentMethodStr) {
        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (OrderItemRequest itemRequest : itemRequests) {
            Food food = foodRepository.findByIdAndIsAvailableTrue(itemRequest.getFoodId())
                    .orElseThrow(() -> new ResourceNotFoundException("Food not found: " + itemRequest.getFoodId()));

            int rows = foodRepository.decrementStockAtomic(food.getId(), itemRequest.getQuantity());
            if (rows == 0) {
                throw new BusinessRuleException("Insufficient stock for food: " + food.getName());
            }

            BigDecimal subtotal = food.getPrice().multiply(BigDecimal.valueOf(itemRequest.getQuantity()));
            totalAmount = totalAmount.add(subtotal);

            OrderItem item = OrderItem.builder()
                    .food(food)
                    .foodcourt(foodcourt)
                    .quantity(itemRequest.getQuantity())
                    .unitPrice(food.getPrice())
                    .subtotal(subtotal)
                    .build();
            orderItems.add(item);
        }

        Order order = Order.builder()
                .qrRequired(qrRequired)
                .user(user)
                .canteen(canteen)
                .foodcourt(foodcourt)
                .orderSource(OrderSource.APP)
                .paymentMethod(paymentMethodStr != null ? PaymentMethod.valueOf(paymentMethodStr) : PaymentMethod.ONLINE)
                .orderStatus(OrderStatus.PENDING_PAYMENT)
                .paymentStatus(PaymentStatus.PENDING)
                .totalAmount(totalAmount)
                .notes(notes)
                .createdBy(user)
                .build();

        order = orderRepository.save(order);

        for (OrderItem item : orderItems) {
            item.setOrder(order);
        }
        orderItemRepository.saveAll(orderItems);

        return new OrderCreationResult(order, totalAmount);
    }

    public record OrderCreationResult(Order order, BigDecimal totalAmount) {}
}
