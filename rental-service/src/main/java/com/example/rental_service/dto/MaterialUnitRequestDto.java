package com.example.rental_service.dto;

import com.example.rental_service.entity.MaterialUnitStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MaterialUnitRequestDto {

    @NotBlank(message = "Serial number is required")
    @Size(max = 100, message = "Serial number must not exceed 100 characters")
    private String serialNumber;

    @Size(max = 255, message = "Condition note must not exceed 255 characters")
    private String conditionNote;

    private MaterialUnitStatus status;
}
