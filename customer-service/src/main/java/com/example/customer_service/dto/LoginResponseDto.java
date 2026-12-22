package com.example.customer_service.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder

public class LoginResponseDto {
    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private Long expiresIn;
    private Long refreshExpiresIn;
    private UserResponseDto user;
}
