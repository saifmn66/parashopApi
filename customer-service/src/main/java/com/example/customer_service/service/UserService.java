package com.example.customer_service.service;

import com.example.customer_service.dto.LoginResponseDto;
import com.example.customer_service.dto.LoginRequestDto;
import com.example.customer_service.dto.UserRequestDto;
import com.example.customer_service.dto.UserResponseDto;
import com.example.customer_service.entity.UserRole;

import java.util.List;

public interface UserService {

    UserResponseDto createUser(UserRequestDto requestDto);

    LoginResponseDto login(LoginRequestDto requestDto);

    UserResponseDto getUserById(Long id);

    UserResponseDto getUserByEmail(String email);

    UserResponseDto getUserByUsername(String username);

    List<UserResponseDto> getAllUsers();

    List<UserResponseDto> getUsersByRole(UserRole role);

    List<UserResponseDto> getUsersByActive(boolean active);

    UserResponseDto updateUser(Long id, UserRequestDto requestDto);

    UserResponseDto toggleUserActive(Long id);

    void deleteUser(Long id);
}
