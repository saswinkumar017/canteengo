package com.canteengo.dto.request;

import com.canteengo.model.enums.ConnectionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegisterPrinterRequest {

    @NotBlank(message = "Printer name is required")
    @Size(max = 100, message = "Name too long")
    private String name;

    @NotBlank(message = "Printer model is required")
    private String model;

    @NotNull(message = "Connection type is required")
    private ConnectionType connectionType;

    @NotNull(message = "Connection config is required")
    private Map<String, String> connectionConfig;
}
