package com.canteengo.dto.request;

import com.canteengo.model.enums.PrintMode;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PrintBillRequest {
    private PrintMode printMode;
}
