package com.example.rental_service.dto;

import com.example.rental_service.entity.MaterialUnitStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MaterialUnitResponseDto {
    private Long id;
    private Long materialId;
    private String serialNumber;
    private String conditionNote;
    private MaterialUnitStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
