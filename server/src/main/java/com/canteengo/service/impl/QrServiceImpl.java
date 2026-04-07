package com.canteengo.service.impl;

import com.canteengo.dto.response.OrderVerificationResponse;
import com.canteengo.exception.BusinessRuleException;
import com.canteengo.exception.ResourceNotFoundException;
import com.canteengo.model.entity.Order;
import com.canteengo.model.entity.QrToken;
import com.canteengo.model.entity.User;
import com.canteengo.model.enums.OrderStatus;
import com.canteengo.model.enums.UserRole;
import com.canteengo.repository.OrderItemRepository;
import com.canteengo.repository.OrderRepository;
import com.canteengo.repository.QrTokenRepository;
import com.canteengo.repository.UserRepository;
import com.canteengo.security.dto.AuthenticatedUser;
import com.canteengo.service.QrService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
public class QrServiceImpl implements QrService {

    private final QrTokenRepository qrTokenRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;

    public QrServiceImpl(
            QrTokenRepository qrTokenRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            UserRepository userRepository) {
        this.qrTokenRepository = qrTokenRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public TokenResponse generate(GenerateRequest request) {
        Order order = orderRepository.findById(request.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        String token = order.getId() + "." + order.getShortId();

        QrToken qrToken = QrToken.builder()
                .order(order)
                .token(token)
                .isUsed(false)
                .expiresAt(LocalDateTime.now().plusDays(30))
                .build();
        qrTokenRepository.save(qrToken);

        return new TokenResponse(
                qrToken.getId(),
                order.getId(),
                token,
                qrToken.getIsUsed(),
                qrToken.getExpiresAt()
        );
    }

    @Override
    public Optional<TokenResponse> validate(ValidateRequest request) {
        return qrTokenRepository.findValidToken(request.token(), LocalDateTime.now())
                .map(token -> new TokenResponse(
                        token.getId(),
                        token.getOrder().getId(),
                        token.getToken(),
                        token.getIsUsed(),
                        token.getExpiresAt()
                ));
    }

    @Override
    public Optional<TokenResponse> getByOrderId(UUID orderId) {
        return qrTokenRepository.findByOrderId(orderId)
                .map(token -> new TokenResponse(
                        token.getId(),
                        token.getOrder().getId(),
                        token.getToken(),
                        token.getIsUsed(),
                        token.getExpiresAt()
                ));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void generateQrToken(Order order) {
        if (qrTokenRepository.existsByOrderIdAndIsUsedFalse(order.getId())) {
            log.warn("QR token already exists for order: {}", order.getId());
            return;
        }
        String token = order.getId() + "." + order.getShortId();

        QrToken qrToken = QrToken.builder()
                .order(order)
                .token(token)
                .isUsed(false)
                .expiresAt(LocalDateTime.now().plusDays(30))
                .build();
        qrTokenRepository.save(qrToken);
        log.info("QR token generated for order: {}", order.getId());
    }

    @Override
    @Transactional
    public OrderVerificationResponse verifyAndConsumeQrToken(String token, AuthenticatedUser currentUser) {
        if (currentUser.role() != UserRole.FOODCOURT_ADMIN && currentUser.role() != UserRole.CANTEEN_ADMIN) {
            throw new BusinessRuleException("Only foodcourt or canteen admin can verify QR codes");
        }

        String[] parts = token.split("\\.");
        if (parts.length != 2) {
            throw new ResourceNotFoundException("QR code is invalid, already used, or expired");
        }

        String orderIdStr = parts[0];
        String shortId = parts[1];

        UUID orderUUID;
        try {
            orderUUID = UUID.fromString(orderIdStr);
        } catch (IllegalArgumentException e) {
            throw new ResourceNotFoundException("QR code is invalid, already used, or expired");
        }

        Order order = orderRepository.findByIdAndFoodcourtId(orderUUID, currentUser.foodcourtId())
                .orElseThrow(() -> new ResourceNotFoundException("QR code is invalid, already used, or expired"));

        if (!order.getShortId().equals(shortId)) {
            throw new ResourceNotFoundException("QR code is invalid, already used, or expired");
        }

        QrToken validToken = qrTokenRepository.findValidToken(token, LocalDateTime.now())
                .orElseThrow(() -> new ResourceNotFoundException("QR code is invalid, already used, or expired"));

        if (order.getOrderStatus() == OrderStatus.PICKED_UP) {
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

        int updated = qrTokenRepository.markTokenAsUsedAtomic(
                validToken.getId(),
                LocalDateTime.now(),
                currentUser.userId()
        );
        if (updated == 0) {
            throw new BusinessRuleException("QR code was already used or expired");
        }

        order.setOrderStatus(OrderStatus.PICKED_UP);
        order.setCompletedByUserId(currentUser.userId());
        order.setCompletedAt(LocalDateTime.now());
        orderRepository.save(order);

        List<OrderVerificationResponse.OrderItemResponse> items = orderItemRepository.findAllByOrderId(order.getId())
                .stream()
                .map(item -> OrderVerificationResponse.OrderItemResponse.builder()
                        .foodName(item.getFood().getName())
                        .quantity(item.getQuantity())
                        .subtotal(item.getSubtotal())
                        .build())
                .collect(Collectors.toList());

        log.info("Order {} verified and picked up by admin: {}", order.getId(), currentUser.userId());

        return OrderVerificationResponse.builder()
                .alreadyDelivered(false)
                .message("Order verified. Food served.")
                .orderId(order.getId())
                .shortId(order.getShortId())
                .orderStatus(order.getOrderStatus().name())
                .canteenId(order.getCanteen().getId())
                .foodcourtId(order.getFoodcourt().getId())
                .totalAmount(order.getTotalAmount())
                .items(items)
                .createdAt(order.getCreatedAt())
                .build();
    }

    @Override
    public TokenResponse getQrTokenForOrder(UUID orderId, AuthenticatedUser currentUser) {
        if (currentUser.role() != UserRole.CUSTOMER) {
            throw new BusinessRuleException("Only customers can request QR tokens");
        }

        Order order = orderRepository.findByIdAndUserId(orderId, currentUser.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        QrToken token = qrTokenRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("QR token not found for this order"));

        return new TokenResponse(
                token.getId(),
                order.getId(),
                token.getToken(),
                token.getIsUsed(),
                token.getExpiresAt()
        );
    }
}
