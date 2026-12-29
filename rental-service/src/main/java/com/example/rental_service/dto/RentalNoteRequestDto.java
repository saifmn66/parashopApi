package com.example.rental_service.dto;

import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RentalNoteRequestDto {

    @Size(max = 1000, message = "Notes must not exceed 1000 characters")
    private String notes;
}
