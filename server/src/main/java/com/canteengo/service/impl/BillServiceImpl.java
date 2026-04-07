package com.canteengo.service.impl;

import com.canteengo.exception.BusinessRuleException;
import com.canteengo.exception.ResourceNotFoundException;
import com.canteengo.model.entity.Bill;
import com.canteengo.model.entity.Canteen;
import com.canteengo.model.entity.Food;
import com.canteengo.model.entity.Foodcourt;
import com.canteengo.model.entity.Order;
import com.canteengo.model.entity.OrderItem;
import com.canteengo.model.entity.User;
import com.canteengo.model.enums.BillType;
import com.canteengo.model.enums.OnlineChannel;
import com.canteengo.model.enums.OrderSource;
import com.canteengo.repository.BillRepository;
import com.canteengo.repository.CanteenRepository;
import com.canteengo.repository.FoodcourtRepository;
import com.canteengo.repository.FoodRepository;
import com.canteengo.repository.OrderRepository;
import com.canteengo.repository.UserRepository;
import com.canteengo.security.dto.AuthenticatedUser;
import com.canteengo.service.BillService;
import com.canteengo.service.BillService.BillData.ItemDetail;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BillServiceImpl implements BillService {

    private final BillRepository billRepository;
    private final OrderRepository orderRepository;
    private final FoodRepository foodRepository;
    private final UserRepository userRepository;
    private final FoodcourtRepository foodcourtRepository;
    private final CanteenRepository canteenRepository;
    private final ObjectMapper objectMapper;

    private static final DateTimeFormatter BILL_DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm");

    @Override
    @Transactional
    public BillResponse generateBill(CreateBillRequest request, AuthenticatedUser currentUser) {
        Order order = orderRepository.findById(request.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (billRepository.findByOrderId(order.getId()).isPresent()) {
            throw new BusinessRuleException("Bill already exists for this order");
        }

        String billNumber = generateBillNumber();
        BillType billType = order.getOrderSource() == OrderSource.POS ? BillType.POS : BillType.ONLINE;

        Map<String, Object> billData = buildBillDataSnapshot(order, billType, billNumber);

        String billDataJson;
        try {
            billDataJson = objectMapper.writeValueAsString(billData);
        } catch (Exception e) {
            throw new BusinessRuleException("Failed to serialize bill data");
        }

        Bill bill = Bill.builder()
                .order(order)
                .billNumber(billNumber)
                .billType(billType)
                .billData(billDataJson)
                .posPrintCount(0)
                .build();
        billRepository.save(bill);

        return toBillResponse(bill, billData);
    }

    @Override
    public BillResponse getByOrderId(UUID orderId, AuthenticatedUser currentUser) {
        Bill bill = billRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found"));

        Order order = bill.getOrder();
        if (currentUser.role().name().equals("CUSTOMER")) {
            if (order.getUser() == null || !order.getUser().getId().equals(currentUser.userId())) {
                throw new com.canteengo.exception.AccessDeniedException("You do not have permission to view this bill");
            }
        } else if (currentUser.role().name().equals("CANTEEN_ADMIN")) {
            if (!order.getCanteen().getId().equals(currentUser.canteenId())) {
                throw new com.canteengo.exception.AccessDeniedException("You do not have permission to view this bill");
            }
        } else if (currentUser.role().name().equals("FOODCOURT_ADMIN")) {
            if (!order.getFoodcourt().getId().equals(currentUser.foodcourtId())) {
                throw new com.canteengo.exception.AccessDeniedException("You do not have permission to view this bill");
            }
        }

        Map<String, Object> billData = parseBillData(bill);
        return toBillResponse(bill, billData);
    }

    @Override
    public BillResponse getByBillNumber(String billNumber) {
        Bill bill = billRepository.findByBillNumber(billNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found"));
        Map<String, Object> billData = parseBillData(bill);
        return toBillResponse(bill, billData);
    }

    @Override
    public Page<BillResponse> listByCanteen(UUID canteenId, Pageable pageable) {
        Page<UUID> idPage = billRepository.findIdsByBillTypeAndOrderCanteenId(BillType.POS, canteenId, pageable);
        if (idPage.isEmpty()) {
            return Page.empty(pageable);
        }
        List<Bill> bills = billRepository.findAllWithDetailsByIds(idPage.getContent());
        return new PageImpl<>(
                bills.stream()
                        .map(bill -> {
                            Map<String, Object> billData = parseBillData(bill);
                            return toBillResponse(bill, billData);
                        })
                        .toList(),
                pageable,
                idPage.getTotalElements()
        );
    }

    @Override
    @Transactional
    public BillResponse sendOnline(UUID orderId, SendOnlineRequest request, AuthenticatedUser currentUser) {
        Bill bill = billRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found"));
        bill.setOnlineChannel(OnlineChannel.valueOf(request.channel()));
        bill.setOnlineSentAt(LocalDateTime.now());
        billRepository.save(bill);
        Map<String, Object> billData = parseBillData(bill);
        return toBillResponse(bill, billData);
    }

    private Map<String, Object> buildBillDataSnapshot(Order order, BillType billType, String billNumber) {
        Map<String, Object> billData = new LinkedHashMap<>();

        String canteenName = order.getCanteen().getName();
        String foodcourtName = order.getFoodcourt().getName();

        List<Map<String, Object>> items = new ArrayList<>();
        for (OrderItem item : order.getItems()) {
            String foodName = item.getFood().getName();

            Map<String, Object> itemMap = new LinkedHashMap<>();
            itemMap.put("foodName", foodName);
            itemMap.put("quantity", item.getQuantity());
            itemMap.put("unitPrice", item.getUnitPrice());
            itemMap.put("subtotal", item.getSubtotal());
            items.add(itemMap);
        }

        billData.put("billNumber", billNumber);
        billData.put("billType", billType.name());
        billData.put("orderId", order.getId().toString());
        billData.put("shortId", order.getShortId() != null ? order.getShortId() : "");
        billData.put("canteen", canteenName);
        billData.put("foodcourt", foodcourtName);
        billData.put("orderedAt", order.getCreatedAt().format(BILL_DATE_FORMAT));
        billData.put("paymentMethod", order.getPaymentMethod().name());
        billData.put("items", items);
        billData.put("totalAmount", order.getTotalAmount().toString());
        billData.put("generatedAt", LocalDateTime.now().format(BILL_DATE_FORMAT));

        if (billType == BillType.POS && order.getCreatedBy() != null) {
            String createdByName = order.getCreatedBy().getName() != null
                    ? order.getCreatedBy().getName() : "Staff";
            billData.put("createdByName", createdByName);
        }

        return billData;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseBillData(Bill bill) {
        try {
            return objectMapper.readValue(bill.getBillData(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.error("Failed to parse bill data for bill {}", bill.getId(), e);
            return new LinkedHashMap<>();
        }
    }

    private String generateBillNumber() {
        String prefix = "BG";
        String timestamp = String.valueOf(System.currentTimeMillis());
        String suffix = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return prefix + timestamp + suffix;
    }

    @SuppressWarnings("unchecked")
    private BillResponse toBillResponse(Bill bill, Map<String, Object> billData) {
        List<ItemDetail> items = new ArrayList<>();
        if (billData.containsKey("items")) {
            List<Map<String, Object>> itemList = (List<Map<String, Object>>) billData.get("items");
            for (Map<String, Object> item : itemList) {
                items.add(new ItemDetail(
                        item.get("foodName").toString(),
                        ((Number) item.get("quantity")).intValue(),
                        new BigDecimal(item.get("unitPrice").toString()),
                        new BigDecimal(item.get("subtotal").toString())
                ));
            }
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal total = bill.getOrder().getTotalAmount();

        String customerName = billData.containsKey("createdByName")
                ? billData.get("createdByName").toString()
                : (billData.containsKey("customerName") ? billData.get("customerName").toString() : "");

        String orderNumber = billData.containsKey("billNumber")
                ? billData.get("billNumber").toString()
                : bill.getBillNumber();

        BillData data = new BillData(customerName, orderNumber, subtotal, tax, total, items);

        return new BillResponse(
                bill.getId(),
                bill.getOrder().getId(),
                bill.getBillNumber(),
                bill.getBillType().name(),
                data,
                bill.getOnlineChannel() != null ? bill.getOnlineChannel().name() : null,
                bill.getOnlineDeliveryStatus() != null ? bill.getOnlineDeliveryStatus().name() : null,
                bill.getOnlineSentAt(),
                bill.getPosPrintCount(),
                bill.getCreatedAt()
        );
    }
}
