package com.canteengo.controller;

import com.canteengo.dto.request.CreateCollegeRequest;
import com.canteengo.dto.request.CreateStaffRequest;
import com.canteengo.dto.response.ApiResponse;
import com.canteengo.dto.response.CollegeResponse;
import com.canteengo.repository.UserRepository;
import com.canteengo.service.CollegeService;
import com.canteengo.service.AuthService;
import com.canteengo.security.dto.TokenPair;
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
@RequestMapping("/api/v1/colleges")
@RequiredArgsConstructor
@Tag(name = "Colleges", description = "College management")
public class CollegeController {

    private final CollegeService collegeService;
    private final AuthService authService;
    private final UserRepository userRepository;

    @GetMapping
    @Operation(summary = "List all active colleges")
    public ResponseEntity<ApiResponse<List<CollegeResponse>>> listActive() {
        List<CollegeResponse> colleges = collegeService.listActive().stream()
                .map(this::toCollegeResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(colleges, "Colleges retrieved successfully"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get college by ID")
    public ResponseEntity<ApiResponse<CollegeResponse>> getById(@PathVariable UUID id) {
        return collegeService.getById(id)
                .map(c -> ResponseEntity.ok(ApiResponse.success(toCollegeResponse(c), "College retrieved successfully")))
                .orElse(ResponseEntity.ok(ApiResponse.error("College not found")));
    }

    @GetMapping("/code/{code}")
    @Operation(summary = "Get college by code")
    public ResponseEntity<ApiResponse<CollegeResponse>> getByCode(@PathVariable String code) {
        return collegeService.getByCode(code)
                .map(c -> ResponseEntity.ok(ApiResponse.success(toCollegeResponse(c), "College retrieved successfully")))
                .orElse(ResponseEntity.ok(ApiResponse.error("College not found")));
    }

    @PostMapping
    @PreAuthorize("hasRole('DEVELOPER')")
    @Operation(summary = "Create a new college (Developer only)")
    public ResponseEntity<ApiResponse<CollegeResponse>> create(
            @Valid @RequestBody CreateCollegeRequest request) {
        var svcRequest = new CollegeService.CreateRequest(
                request.getName(), request.getLocation(), request.getCode());
        var college = collegeService.create(svcRequest);
        return ResponseEntity.ok(ApiResponse.success(toCollegeResponse(college), "College created successfully"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('DEVELOPER')")
    @Operation(summary = "Update college (Developer only)")
    public ResponseEntity<ApiResponse<CollegeResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody CreateCollegeRequest request) {
        var svcRequest = new CollegeService.UpdateRequest(
                request.getName(), request.getLocation());
        var college = collegeService.update(id, svcRequest);
        return ResponseEntity.ok(ApiResponse.success(toCollegeResponse(college), "College updated successfully"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('DEVELOPER')")
    @Operation(summary = "Deactivate college (Developer only)")
    public ResponseEntity<ApiResponse<Void>> deactivate(@PathVariable UUID id) {
        collegeService.deactivate(id);
        return ResponseEntity.ok(ApiResponse.success(null, "College deactivated successfully"));
    }

    @DeleteMapping("/{id}/hard")
    @PreAuthorize("hasRole('DEVELOPER')")
    @Operation(summary = "Permanently delete a college (Developer only)")
    public ResponseEntity<Void> hardDeleteCollege(@PathVariable UUID id) {
        collegeService.hardDeleteCollege(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reactivate")
    @PreAuthorize("hasRole('DEVELOPER')")
    @Operation(summary = "Reactivate a deactivated college (Developer only)")
    public ResponseEntity<ApiResponse<CollegeResponse>> reactivateCollege(@PathVariable UUID id) {
        var college = collegeService.reactivateCollege(id);
        return ResponseEntity.ok(ApiResponse.success(toCollegeResponse(college), "College reactivated successfully"));
    }

    @PostMapping("/{collegeId}/staff")
    @PreAuthorize("hasRole('DEVELOPER')")
    @Operation(summary = "Create staff for a college (Developer only)")
    public ResponseEntity<TokenPair> createStaff(
            @PathVariable UUID collegeId,
            @Valid @RequestBody CreateStaffRequest request) {
        var svcRequest = new AuthService.StaffRegisterRequest(
                request.getName(),
                request.getEmail(),
                request.getPhone(),
                request.getPassword(),
                collegeId,
                request.getCanteenId(),
                request.getFoodcourtId(),
                request.getRole() != null ? request.getRole().name() : null
        );
        return ResponseEntity.ok(authService.registerStaff(svcRequest));
    }

    private CollegeResponse toCollegeResponse(CollegeService.CollegeResponse r) {
        return CollegeResponse.builder()
                .id(r.id())
                .name(r.name())
                .location(r.location())
                .code(r.code())
                .isActive(r.isActive() != null && r.isActive())
                .build();
    }
}
