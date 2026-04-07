package com.canteengo.controller;

import com.canteengo.dto.request.CreateCanteenRequest;
import com.canteengo.dto.request.UpdateCanteenSettingsRequest;
import com.canteengo.dto.response.ApiResponse;
import com.canteengo.dto.response.CanteenResponse;
import com.canteengo.dto.response.CanteenSettingsResponse;
import com.canteengo.model.enums.StockTrackingMode;
import com.canteengo.service.CanteenService;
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
@RequestMapping("/api/v1/canteens")
@RequiredArgsConstructor
@Tag(name = "Canteens", description = "Canteen management")
public class CanteenController {

    private final CanteenService canteenService;

    @GetMapping("/college/{collegeId}")
    @Operation(summary = "List canteens by college")
    public ResponseEntity<ApiResponse<List<CanteenResponse>>> listByCollege(@PathVariable UUID collegeId) {
        List<CanteenResponse> canteens = canteenService.listByCollege(collegeId).stream()
                .map(this::toCanteenResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(canteens, "Canteens retrieved successfully"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get canteen by ID")
    public ResponseEntity<ApiResponse<CanteenResponse>> getById(@PathVariable UUID id) {
        return canteenService.getById(id)
                .map(c -> ResponseEntity.ok(ApiResponse.success(toCanteenResponse(c), "Canteen retrieved successfully")))
                .orElse(ResponseEntity.ok(ApiResponse.error("Canteen not found")));
    }

    @PostMapping
    @PreAuthorize("hasRole('DEVELOPER')")
    @Operation(summary = "Create a new canteen (Developer only)")
    public ResponseEntity<ApiResponse<CanteenResponse>> create(
            @Valid @RequestBody CreateCanteenRequest request) {
        var svcRequest = new CanteenService.CreateRequest(
                request.getName(), request.getDescription(), request.getCollegeId());
        var canteen = canteenService.create(svcRequest);
        return ResponseEntity.ok(ApiResponse.success(toCanteenResponse(canteen), "Canteen created successfully"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('CANTEEN_ADMIN')")
    @Operation(summary = "Update canteen (Canteen Admin only)")
    public ResponseEntity<ApiResponse<CanteenResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody CreateCanteenRequest request) {
        var svcRequest = new CanteenService.UpdateRequest(
                request.getName(), request.getDescription());
        var canteen = canteenService.update(id, svcRequest);
        return ResponseEntity.ok(ApiResponse.success(toCanteenResponse(canteen), "Canteen updated successfully"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('DEVELOPER')")
    @Operation(summary = "Deactivate canteen (Developer only)")
    public ResponseEntity<ApiResponse<Void>> deactivate(@PathVariable UUID id) {
        canteenService.deactivate(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Canteen deactivated successfully"));
    }

    @DeleteMapping("/{id}/hard")
    @PreAuthorize("hasRole('DEVELOPER')")
    @Operation(summary = "Permanently delete a canteen (Developer only)")
    public ResponseEntity<Void> hardDeleteCanteen(@PathVariable UUID id) {
        canteenService.hardDeleteCanteen(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reactivate")
    @PreAuthorize("hasRole('DEVELOPER')")
    @Operation(summary = "Reactivate a deactivated canteen (Developer only)")
    public ResponseEntity<ApiResponse<CanteenResponse>> reactivateCanteen(@PathVariable UUID id) {
        var canteen = canteenService.reactivateCanteen(id);
        return ResponseEntity.ok(ApiResponse.success(toCanteenResponse(canteen), "Canteen reactivated successfully"));
    }

    @GetMapping("/{canteenId}/settings")
    @PreAuthorize("hasRole('CANTEEN_ADMIN')")
    @Operation(summary = "Get canteen settings")
    public ResponseEntity<ApiResponse<CanteenSettingsResponse>> getSettings(@PathVariable UUID canteenId) {
        var settings = canteenService.getSettings(canteenId);
        return ResponseEntity.ok(ApiResponse.success(toSettingsResponse(settings), "Settings retrieved successfully"));
    }

    @PutMapping("/{canteenId}/settings")
    @PreAuthorize("hasRole('CANTEEN_ADMIN')")
    @Operation(summary = "Update canteen settings")
    public ResponseEntity<ApiResponse<CanteenSettingsResponse>> updateSettings(
            @PathVariable UUID canteenId,
            @Valid @RequestBody UpdateCanteenSettingsRequest request) {
        var serviceRequest = new CanteenService.UpdateSettingsRequest(
                request.getStockTrackingMode() != null ? request.getStockTrackingMode().name() : null,
                request.getSharedMenuMode(),
                request.getMultiFoodcourtOrdering(),
                request.getMaxOrderItems()
        );
        var entity = canteenService.updateSettings(canteenId, serviceRequest);
        return ResponseEntity.ok(ApiResponse.success(toSettingsResponse(entity), "Settings updated successfully"));
    }

    private CanteenResponse toCanteenResponse(CanteenService.CanteenResponse r) {
        return CanteenResponse.builder()
                .id(r.id())
                .collegeId(r.collegeId())
                .collegeName(r.collegeName())
                .name(r.name())
                .description(r.description())
                .isActive(r.isActive() != null && r.isActive())
                .build();
    }

    private CanteenSettingsResponse toSettingsResponse(CanteenService.SettingsResponse s) {
        return CanteenSettingsResponse.builder()
                .id(s.id())
                .canteenId(s.canteenId())
                .stockTrackingMode(s.stockTrackingMode())
                .sharedMenuMode(s.sharedMenuMode() != null && s.sharedMenuMode())
                .multiFoodcourtOrdering(s.multiFoodcourtOrdering() != null && s.multiFoodcourtOrdering())
                .maxOrderItems(s.maxOrderItems() != null ? s.maxOrderItems() : 10)
                .build();
    }
}
