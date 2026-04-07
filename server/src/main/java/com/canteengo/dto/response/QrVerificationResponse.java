package com.canteengo.dto.response;

import lombok.*;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QrVerificationResponse {

    private boolean verified;
    private String message;
    private OrderResponse order;
}
