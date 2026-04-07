package com.canteengo.controller;

import com.canteengo.dto.request.CreateFoodcourtRequest;
import com.canteengo.dto.response.ApiResponse;
import com.canteengo.dto.response.FoodcourtResponse;
import com.canteengo.security.annotation.RequireCanteenScope;
import com.canteengo.service.FoodcourtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/foodcourts")
@RequiredArgsConstructor
@Tag(name = "Foodcourts", description = "Foodcourt management")
public class FoodcourtController {

    private final FoodcourtService foodcourtService;

    @GetMapping("/canteen/{canteenId}")
    @Operation(summary = "List foodcourts by canteen")
    public ResponseEntity<ApiResponse<List<FoodcourtResponse>>> listByCanteen(@PathVariable UUID canteenId) {
        List<FoodcourtResponse> foodcourts = foodcourtService.listByCanteen(canteenId).stream()
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(foodcourts, "Foodcourts retrieved successfully"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get foodcourt by ID")
    public ResponseEntity<ApiResponse<FoodcourtResponse>> getById(@PathVariable UUID id) {
        return foodcourtService.getById(id)
                .map(f -> ResponseEntity.ok(ApiResponse.success(toResponse(f), "Foodcourt retrieved successfully")))
                .orElse(ResponseEntity.ok(ApiResponse.error("Foodcourt not found")));
    }

    @PostMapping
    @PreAuthorize("hasRole('CANTEEN_ADMIN')")
    @Operation(summary = "Create a new foodcourt (Canteen Admin only)")
    public ResponseEntity<ApiResponse<FoodcourtResponse>> create(
            @Valid @RequestBody CreateFoodcourtRequest request) {
        var svcRequest = new FoodcourtService.CreateRequest(
                request.getName(), request.getDescription(), null);
        var foodcourt = foodcourtService.create(svcRequest);
        return ResponseEntity.ok(ApiResponse.success(toResponse(foodcourt), "Foodcourt created successfully"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Update foodcourt (Foodcourt Admin only)")
    public ResponseEntity<ApiResponse<FoodcourtResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody CreateFoodcourtRequest request) {
        var svcRequest = new FoodcourtService.UpdateRequest(
                request.getName(), request.getDescription());
        var foodcourt = foodcourtService.update(id, svcRequest);
        return ResponseEntity.ok(ApiResponse.success(toResponse(foodcourt), "Foodcourt updated successfully"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Deactivate foodcourt (Foodcourt Admin only)")
    public ResponseEntity<ApiResponse<Void>> deactivate(@PathVariable UUID id) {
        foodcourtService.deactivate(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Foodcourt deactivated successfully"));
    }

    @DeleteMapping("/{id}/hard")
    @RequireCanteenScope
    @Operation(summary = "Permanently delete a foodcourt")
    public ResponseEntity<Void> hardDeleteFoodcourt(@PathVariable UUID id) {
        foodcourtService.hardDeleteFoodcourt(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reactivate")
    @RequireCanteenScope
    @Operation(summary = "Reactivate a deactivated foodcourt")
    public ResponseEntity<ApiResponse<FoodcourtResponse>> reactivateFoodcourt(@PathVariable UUID id) {
        var foodcourt = foodcourtService.reactivateFoodcourt(id);
        return ResponseEntity.ok(ApiResponse.success(toResponse(foodcourt), "Foodcourt reactivated successfully"));
    }

    private FoodcourtResponse toResponse(FoodcourtService.FoodcourtResponse r) {
        return FoodcourtResponse.builder()
                .id(r.id())
                .canteenId(r.canteenId())
                .canteenName(r.canteenName())
                .name(r.name())
                .description(r.description())
                .isActive(r.isActive() != null && r.isActive())
                .build();
    }
}
