package com.canteengo.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PrintJobResponse {

    private UUID id;
    private UUID billId;
    private UUID printerId;
    private String printerName;
    private String status;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String failureReason;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime attemptedAt;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private LocalDateTime completedAt;
}
