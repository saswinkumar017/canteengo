package com.canteengo.controller;

import com.canteengo.dto.response.ApiResponse;
import com.canteengo.dto.response.PageResponse;
import com.canteengo.security.annotation.CurrentUser;
import com.canteengo.security.dto.AuthenticatedUser;
import com.canteengo.service.BillService;
import com.canteengo.service.BillService.BillResponse;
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

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bills")
@RequiredArgsConstructor
@Tag(name = "Bills", description = "Bill generation and management")
public class BillController {

    private final BillService billService;

    @PostMapping
    @PreAuthorize("hasRole('CANTEEN_ADMIN') or hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Generate a bill for an order")
    public ResponseEntity<ApiResponse<BillResponse>> generateBill(
            @Valid @RequestBody BillService.CreateBillRequest request,
            @CurrentUser AuthenticatedUser currentUser) {
        BillResponse bill = billService.generateBill(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(bill, "Bill generated successfully"));
    }

    @GetMapping("/order/{orderId}")
    @PreAuthorize("hasRole('CANTEEN_ADMIN') or hasRole('FOODCOURT_ADMIN') or hasRole('CUSTOMER')")
    @Operation(summary = "Get bill by order ID")
    public ResponseEntity<ApiResponse<BillResponse>> getByOrderId(
            @PathVariable UUID orderId,
            @CurrentUser AuthenticatedUser currentUser) {
        BillResponse bill = billService.getByOrderId(orderId, currentUser);
        return ResponseEntity.ok(ApiResponse.success(bill, "Bill retrieved successfully"));
    }

    @GetMapping("/number/{billNumber}")
    @PreAuthorize("hasRole('CANTEEN_ADMIN') or hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Get bill by bill number")
    public ResponseEntity<ApiResponse<BillResponse>> getByBillNumber(@PathVariable String billNumber) {
        BillResponse bill = billService.getByBillNumber(billNumber);
        return ResponseEntity.ok(ApiResponse.success(bill, "Bill retrieved successfully"));
    }

    @GetMapping("/canteen")
    @PreAuthorize("hasRole('CANTEEN_ADMIN')")
    @Operation(summary = "List bills for a canteen (paginated)")
    public ResponseEntity<ApiResponse<PageResponse<BillResponse>>> listByCanteen(
            @RequestParam UUID canteenId,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<BillResponse> bills = billService.listByCanteen(canteenId, pageable);
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(bills)));
    }

    @PostMapping("/send-online")
    @PreAuthorize("hasRole('CANTEEN_ADMIN') or hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Send bill to online channel (email, WhatsApp, etc.)")
    public ResponseEntity<ApiResponse<BillResponse>> sendOnline(
            @Valid @RequestBody BillService.SendOnlineRequest request,
            @CurrentUser AuthenticatedUser currentUser) {
        BillResponse bill = billService.sendOnline(request.orderId(), request, currentUser);
        return ResponseEntity.ok(ApiResponse.success(bill, "Bill sent online successfully"));
    }
}
