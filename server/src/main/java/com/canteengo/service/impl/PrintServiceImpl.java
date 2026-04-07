package com.canteengo.service.impl;

import com.canteengo.dto.response.PrinterDto;
import com.canteengo.exception.BusinessRuleException;
import com.canteengo.exception.ResourceNotFoundException;
import com.canteengo.model.entity.Bill;
import com.canteengo.model.entity.Foodcourt;
import com.canteengo.model.entity.Printer;
import com.canteengo.model.entity.PrintJob;
import com.canteengo.model.entity.User;
import com.canteengo.model.enums.PrintJobStatus;
import com.canteengo.model.enums.PrintMode;
import com.canteengo.print.EscPosBuilder;
import com.canteengo.print.NetworkPrinterConnection;
import com.canteengo.print.PrinterConnection;
import com.canteengo.print.PrinterConnectionException;
import com.canteengo.print.UsbPrinterConnection;
import com.canteengo.repository.BillRepository;
import com.canteengo.repository.FoodcourtRepository;
import com.canteengo.repository.PrintJobRepository;
import com.canteengo.repository.PrinterRepository;
import com.canteengo.repository.UserRepository;
import com.canteengo.security.dto.AuthenticatedUser;
import com.canteengo.service.PrintService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PrintServiceImpl implements PrintService {

    private final PrinterRepository printerRepository;
    private final PrintJobRepository printJobRepository;
    private final BillRepository billRepository;
    private final FoodcourtRepository foodcourtRepository;
    private final UserRepository userRepository;
    private final EscPosBuilder escPosBuilder;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public PrintJobResponse sendToPrinter(UUID billId, UUID printerId, AuthenticatedUser currentUser) {
        return printBill(billId, PrintMode.TEXT_QR, currentUser);
    }

    @Override
    @Transactional
    public PrintJobResponse printBill(UUID billId, PrintMode printMode, AuthenticatedUser currentUser) {
        Printer printer = printerRepository
                .findFirstByFoodcourtIdAndIsActiveTrueOrderByLastPingAtDesc(currentUser.foodcourtId())
                .orElseThrow(() -> new BusinessRuleException(
                        "No active printer found for this foodcourt. Please register and activate a printer."));

        return printBillInternal(billId, printer, printMode, currentUser);
    }

    private PrintJobResponse printBillInternal(UUID billId, Printer printer, PrintMode printMode, AuthenticatedUser currentUser) {
        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found: " + billId));

        String hexData = generateBillHex(bill, printer, printMode);

        User user = userRepository.findById(currentUser.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        PrintJob job = PrintJob.builder()
                .bill(bill)
                .printer(printer)
                .initiatedBy(user)
                .status(PrintJobStatus.QUEUED)
                .attemptedAt(LocalDateTime.now())
                .build();
        printJobRepository.save(job);

        sendHexToPrinter(hexData, printer, job);

        return toPrintJobResponse(job, printer.getName());
    }

    private String generateBillHex(Bill bill, Printer printer, PrintMode printMode) {
        Map<String, Object> billData;
        try {
            billData = objectMapper.readValue(
                    bill.getBillData(), new TypeReference<Map<String, Object>>() {});
        } catch (JsonProcessingException e) {
            throw new BusinessRuleException("Failed to parse bill data: " + e.getMessage());
        }

        String canteenName = billData.get("canteen").toString();
        String foodcourtName = billData.get("foodcourt").toString();
        String billNumber = billData.get("billNumber").toString();
        String orderId = billData.get("orderId").toString();
        String shortId = billData.containsKey("shortId") && !billData.get("shortId").toString().isEmpty()
                ? billData.get("shortId").toString() : null;
        String total = billData.get("totalAmount").toString();
        String paymentMethod = billData.get("paymentMethod").toString();
        String orderedAt = billData.get("orderedAt").toString();

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) billData.get("items");

        String qrContent = shortId != null ? shortId + "." + orderId : orderId;

        EscPosBuilder builder = new EscPosBuilder();
        builder.initialize()
                .alignCenter()
                .boldOn()
                .text(canteenName).newLine()
                .boldOff()
                .text(foodcourtName).newLine()
                .separator()
                .alignLeft()
                .text("Bill No : " + billNumber).newLine()
                .text("Date    : " + orderedAt).newLine()
                .text("Payment : " + paymentMethod).newLine()
                .separator()
                .boldOn()
                .text("Item                     Qty  Amount").newLine()
                .boldOff()
                .separator();

        for (Map<String, Object> item : items) {
            String name = item.get("foodName").toString();
            if (name.length() > 20) {
                name = name.substring(0, 20);
            }
            String qty = item.get("quantity").toString();
            String subtotal = "Rs." + item.get("subtotal").toString();
            String line = name + "  x" + qty;
            builder.leftRightText(line, subtotal, 32).newLine();
        }

        builder.separator()
                .boldOn()
                .leftRightText("TOTAL", "Rs." + total, 32)
                .boldOff()
                .separator();

        if (printMode == PrintMode.TEXT_QR) {
            builder.alignCenter()
                    .text("Scan QR to verify order").newLine()
                    .newLine()
                    .qrCode(qrContent)
                    .newLine()
                    .text("Order: " + (shortId != null ? shortId : orderId)).newLine()
                    .separator()
                    .text("Thank you for visiting!").newLine()
                    .text("CanteenGo").newLine()
                    .newLines(2)
                    .feedAndCut();
        } else if (printMode == PrintMode.TEXT_ONLY) {
            builder.alignCenter()
                    .text("Order: " + (shortId != null ? shortId : orderId)).newLine()
                    .separator()
                    .text("Thank you for visiting!").newLine()
                    .text("CanteenGo").newLine()
                    .newLines(2)
                    .feedAndCut();
        } else if (printMode == PrintMode.QR_ONLY) {
            builder.alignCenter()
                    .newLine()
                    .qrCode(qrContent)
                    .newLine()
                    .newLine()
                    .feedAndCut();
        }

        return builder.build();
    }

    private void sendHexToPrinter(String hexData, Printer printer, PrintJob job) {
        int len = hexData.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) Integer.parseInt(hexData.substring(i, i + 2), 16);
        }

        Map<String, String> config;
        try {
            config = objectMapper.readValue(
                    printer.getConnectionConfig(),
                    new TypeReference<Map<String, String>>() {});
        } catch (JsonProcessingException e) {
            throw new BusinessRuleException("Failed to parse printer config: " + e.getMessage());
        }

        PrinterConnection connection;
        try {
            if (printer.getConnectionType().name().equals("NETWORK")) {
                String host = config.get("host");
                int port = Integer.parseInt(config.get("port"));
                connection = new NetworkPrinterConnection(host, port);
            } else if (printer.getConnectionType().name().equals("USB")) {
                String devicePath = config.get("devicePath");
                connection = new UsbPrinterConnection(devicePath);
            } else {
                throw new BusinessRuleException(
                        "Unsupported connection type: " + printer.getConnectionType());
            }

            try {
                connection.send(data);
                job.setStatus(PrintJobStatus.SUCCESS);
                job.setCompletedAt(LocalDateTime.now());
                log.info("Print job {} completed successfully for printer: {}",
                        job.getId(), printer.getName());
            } catch (PrinterConnectionException e) {
                job.setStatus(PrintJobStatus.FAILED);
                job.setFailureReason(e.getMessage());
                log.error("Print job {} failed for printer {}: {}",
                        job.getId(), printer.getName(), e.getMessage());
                throw new BusinessRuleException("Printing failed: " + e.getMessage());
            } finally {
                connection.close();
                printJobRepository.save(job);
            }
        } catch (Exception e) {
            job.setStatus(PrintJobStatus.FAILED);
            job.setFailureReason(e.getMessage());
            printJobRepository.save(job);
            throw e;
        }
    }

    @Override
    @Transactional
    public PrinterDto createPrinter(UUID foodcourtId, PrinterRequest request, AuthenticatedUser currentUser) {
        Foodcourt foodcourt = foodcourtRepository.findById(foodcourtId)
                .orElseThrow(() -> new ResourceNotFoundException("Foodcourt not found"));

        String configJson;
        try {
            configJson = objectMapper.writeValueAsString(request.connectionConfig());
        } catch (Exception e) {
            throw new BusinessRuleException("Invalid connection config");
        }

        Printer printer = Printer.builder()
                .foodcourt(foodcourt)
                .name(request.name())
                .model(request.model())
                .connectionType(com.canteengo.model.enums.ConnectionType.valueOf(request.connectionType()))
                .connectionConfig(configJson)
                .isActive(true)
                .build();
        printerRepository.save(printer);

        return toPrinterDto(printer, foodcourt.getName());
    }

    @Override
    @Transactional
    public PrinterDto updatePrinter(UUID printerId, PrinterRequest request, AuthenticatedUser currentUser) {
        Printer printer = printerRepository.findById(printerId)
                .orElseThrow(() -> new ResourceNotFoundException("Printer not found"));

        String configJson;
        try {
            configJson = objectMapper.writeValueAsString(request.connectionConfig());
        } catch (Exception e) {
            throw new BusinessRuleException("Invalid connection config");
        }

        printer.setName(request.name());
        printer.setModel(request.model());
        printer.setConnectionType(com.canteengo.model.enums.ConnectionType.valueOf(request.connectionType()));
        printer.setConnectionConfig(configJson);
        printerRepository.save(printer);

        return toPrinterDto(printer, printer.getFoodcourt().getName());
    }

    @Override
    @Transactional
    public void deletePrinter(UUID printerId) {
        Printer printer = printerRepository.findById(printerId)
                .orElseThrow(() -> new ResourceNotFoundException("Printer not found"));
        printer.setIsActive(false);
        printerRepository.save(printer);
    }

    @Override
    @Transactional
    public void pingPrinter(UUID printerId) {
        Printer printer = printerRepository.findById(printerId)
                .orElseThrow(() -> new ResourceNotFoundException("Printer not found"));
        printer.setLastPingAt(LocalDateTime.now());
        printerRepository.save(printer);
    }

    public List<PrinterDto> getPrintersForFoodcourt(AuthenticatedUser currentUser) {
        UUID foodcourtId = currentUser.foodcourtId();
        List<Printer> printers = printerRepository.findAllByFoodcourtIdAndIsActiveTrue(foodcourtId);
        String foodcourtName = printers.isEmpty() ? null :
                printers.get(0).getFoodcourt().getName();
        return printers.stream()
                .map(p -> toPrinterDto(p, foodcourtName))
                .collect(Collectors.toList());
    }

    public List<PrintJobResponse> getPrintJobsForBill(UUID billId, AuthenticatedUser currentUser) {
        List<PrintJob> jobs = printJobRepository.findAllByBillIdOrderByAttemptedAtDesc(billId);
        return jobs.stream()
                .map(j -> toPrintJobResponse(j, j.getPrinter().getName()))
                .collect(Collectors.toList());
    }

    private PrinterDto toPrinterDto(Printer printer, String foodcourtName) {
        return PrinterDto.builder()
                .id(printer.getId())
                .foodcourtId(printer.getFoodcourt().getId())
                .foodcourtName(foodcourtName)
                .name(printer.getName())
                .model(printer.getModel())
                .connectionType(printer.getConnectionType().name())
                .isActive(printer.getIsActive())
                .lastPingAt(printer.getLastPingAt())
                .createdAt(printer.getCreatedAt())
                .build();
    }

    private PrintJobResponse toPrintJobResponse(PrintJob job, String printerName) {
        return new PrintJobResponse(
                job.getId(),
                job.getBill().getId(),
                job.getPrinter().getId(),
                printerName,
                job.getStatus().name(),
                job.getFailureReason(),
                job.getAttemptedAt(),
                job.getCompletedAt()
        );
    }
}
