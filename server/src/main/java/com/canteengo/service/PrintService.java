package com.canteengo.service;

import com.canteengo.dto.response.PrinterDto;
import com.canteengo.model.enums.PrintMode;
import com.canteengo.security.dto.AuthenticatedUser;

import java.util.List;
import java.util.UUID;

public interface PrintService {

    record PrinterRequest(String name, String model, String connectionType, String connectionConfig) {}

    record PrintJobResponse(UUID id, UUID billId, UUID printerId, String printerName, String status, String failureReason, java.time.LocalDateTime attemptedAt, java.time.LocalDateTime completedAt) {}

    PrinterDto createPrinter(UUID foodcourtId, PrinterRequest request, AuthenticatedUser currentUser);

    PrinterDto updatePrinter(UUID printerId, PrinterRequest request, AuthenticatedUser currentUser);

    void deletePrinter(UUID printerId);

    PrintJobResponse sendToPrinter(UUID billId, UUID printerId, AuthenticatedUser currentUser);

    PrintJobResponse printBill(UUID billId, PrintMode printMode, AuthenticatedUser currentUser);

    void pingPrinter(UUID printerId);

    List<PrinterDto> getPrintersForFoodcourt(AuthenticatedUser currentUser);

    List<PrintJobResponse> getPrintJobsForBill(UUID billId, AuthenticatedUser currentUser);
}
