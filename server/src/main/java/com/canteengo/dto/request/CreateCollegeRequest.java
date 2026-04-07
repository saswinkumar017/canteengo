package com.canteengo.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateCollegeRequest {

    @NotBlank(message = "College name is required")
    @Size(max = 200, message = "Name too long")
    private String name;

    @NotBlank(message = "Location is required")
    @Size(max = 300, message = "Location too long")
    private String location;

    @NotBlank(message = "College code is required")
    @Size(min = 2, max = 20, message = "Code must be between 2 and 20 characters")
    @Pattern(
            regexp = "^[A-Z0-9_-]+$",
            message = "Code must contain only uppercase letters, " +
                    "numbers, hyphens, and underscores"
    )
    private String code;
}
