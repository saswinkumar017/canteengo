package com.canteengo.controller;

import com.canteengo.dto.request.PrintBillRequest;
import com.canteengo.dto.request.RegisterPrinterRequest;
import com.canteengo.dto.response.ApiResponse;
import com.canteengo.dto.response.PrinterDto;
import com.canteengo.exception.ValidationException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.canteengo.security.dto.AuthenticatedUser;
import com.canteengo.service.PrintService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/printers")
@RequiredArgsConstructor
@Tag(name = "Print Management", description = "ESC/POS thermal printer management for bill printing")
public class PrintController {

    private final PrintService printService;
    private final ObjectMapper objectMapper;

    @PostMapping
    @PreAuthorize("hasRole('CANTEEN_ADMIN')")
    @Operation(summary = "Register a new printer for a foodcourt")
    public ResponseEntity<ApiResponse<PrinterDto>> registerPrinter(
            @Valid @RequestBody RegisterPrinterRequest request,
            @RequestParam UUID foodcourtId,
            AuthenticatedUser currentUser) {

        validateConnectionConfig(request);

        String configJson;
        try {
            configJson = objectMapper.writeValueAsString(request.getConnectionConfig());
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new ValidationException("Invalid connection config format");
        }

        PrintService.PrinterRequest serviceRequest = new PrintService.PrinterRequest(
                request.getName(),
                request.getModel(),
                request.getConnectionType().name(),
                configJson
        );

        PrinterDto printer = printService.createPrinter(foodcourtId, serviceRequest, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(printer, "Printer registered successfully"));
    }

    @GetMapping("/foodcourt")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Get all active printers for the foodcourt")
    public ResponseEntity<ApiResponse<List<PrinterDto>>> getPrinters(AuthenticatedUser currentUser) {
        List<PrinterDto> printers = printService.getPrintersForFoodcourt(currentUser);
        return ResponseEntity.ok(ApiResponse.success(printers));
    }

    @PostMapping("/bills/{billId}/print")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Print a bill to the active printer")
    public ResponseEntity<ApiResponse<PrintService.PrintJobResponse>> printBill(
            @PathVariable UUID billId,
            @RequestBody(required = false) PrintBillRequest request,
            AuthenticatedUser currentUser) {
        var printers = printService.getPrintersForFoodcourt(currentUser);
        if (printers.isEmpty()) {
            throw new com.canteengo.exception.BusinessRuleException(
                    "No active printer found for this foodcourt. Please register and activate a printer.");
        }
        com.canteengo.model.enums.PrintMode printMode = (request != null && request.getPrintMode() != null)
                ? request.getPrintMode()
                : com.canteengo.model.enums.PrintMode.TEXT_QR;
        PrintService.PrintJobResponse job = printService.printBill(billId, printMode, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(job, "Print job created"));
    }

    @GetMapping("/jobs/bill/{billId}")
    @PreAuthorize("hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Get print jobs for a bill")
    public ResponseEntity<ApiResponse<List<PrintService.PrintJobResponse>>> getPrintJobs(
            @PathVariable UUID billId,
            AuthenticatedUser currentUser) {
        List<PrintService.PrintJobResponse> jobs = printService.getPrintJobsForBill(billId, currentUser);
        return ResponseEntity.ok(ApiResponse.success(jobs));
    }

    @PostMapping("/ping/{printerId}")
    @PreAuthorize("hasRole('CANTEEN_ADMIN') or hasRole('FOODCOURT_ADMIN')")
    @Operation(summary = "Ping printer to update health status")
    public ResponseEntity<ApiResponse<Void>> pingPrinter(
            @PathVariable UUID printerId,
            AuthenticatedUser currentUser) {
        printService.pingPrinter(printerId);
        return ResponseEntity.ok(ApiResponse.success(null, "Printer pinged"));
    }

    @DeleteMapping("/{printerId}")
    @PreAuthorize("hasRole('CANTEEN_ADMIN')")
    @Operation(summary = "Delete/deactivate a printer")
    public ResponseEntity<ApiResponse<Void>> deletePrinter(
            @PathVariable UUID printerId,
            AuthenticatedUser currentUser) {
        printService.deletePrinter(printerId);
        return ResponseEntity.ok(ApiResponse.success(null, "Printer deleted"));
    }

    private void validateConnectionConfig(RegisterPrinterRequest request) {
        var config = request.getConnectionConfig();
        switch (request.getConnectionType()) {
            case NETWORK -> {
                if (!config.containsKey("host") || config.get("host") == null || config.get("host").isBlank()) {
                    throw new ValidationException("host is required for NETWORK connection");
                }
                if (!config.containsKey("port") || config.get("port") == null || config.get("port").isBlank()) {
                    throw new ValidationException("port is required for NETWORK connection");
                }
                try {
                    Integer.parseInt(config.get("port"));
                } catch (NumberFormatException e) {
                    throw new ValidationException("port must be a valid number");
                }
            }
            case USB -> {
                if (!config.containsKey("devicePath") || config.get("devicePath") == null || config.get("devicePath").isBlank()) {
                    throw new ValidationException("devicePath is required for USB connection");
                }
            }
            case BLUETOOTH -> {
                if (!config.containsKey("macAddress") || config.get("macAddress") == null || config.get("macAddress").isBlank()) {
                    throw new ValidationException("macAddress is required for BLUETOOTH connection");
                }
            }
        }
    }
}
