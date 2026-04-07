package com.canteengo.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CanteenSettingsResponse {

    private UUID id;
    private UUID canteenId;
    private boolean sharedMenuMode;
    private String stockTrackingMode;
    private boolean multiFoodcourtOrdering;
    private int maxOrderItems;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime updatedAt;
}
