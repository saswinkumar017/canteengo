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
public class BillResponse {

    private UUID id;
    private UUID orderId;
    private String billNumber;
    private String billType;
    private Object billData;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String onlineDeliveryStatus;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;
}
