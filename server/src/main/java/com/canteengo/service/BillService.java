package com.canteengo.service;

import com.canteengo.security.dto.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.UUID;

public interface BillService {

    record BillData(String customerName, String orderNumber, java.math.BigDecimal subtotal, java.math.BigDecimal tax, java.math.BigDecimal total, java.util.List<ItemDetail> items) {
        public record ItemDetail(String name, Integer quantity, java.math.BigDecimal price, java.math.BigDecimal subtotal) {}
    }

    record CreateBillRequest(UUID orderId, BillData billData) {}

    record BillResponse(UUID id, UUID orderId, String billNumber, String billType, BillData billData, String onlineChannel, String onlineDeliveryStatus, LocalDateTime onlineSentAt, Integer posPrintCount, java.time.LocalDateTime createdAt) {}

    record SendOnlineRequest(UUID orderId, String channel) {}

    BillResponse generateBill(CreateBillRequest request, AuthenticatedUser currentUser);

    BillResponse getByOrderId(UUID orderId, AuthenticatedUser currentUser);

    BillResponse getByBillNumber(String billNumber);

    Page<BillResponse> listByCanteen(UUID canteenId, Pageable pageable);

    BillResponse sendOnline(UUID orderId, SendOnlineRequest request, AuthenticatedUser currentUser);
}
