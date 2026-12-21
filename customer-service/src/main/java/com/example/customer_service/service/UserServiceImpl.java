package com.example.customer_service.service;

import com.example.customer_service.dto.LoginRequestDto;
import com.example.customer_service.dto.UserRequestDto;
import com.example.customer_service.dto.UserResponseDto;
import com.example.customer_service.entity.User;
import com.example.customer_service.entity.UserRole;
import com.example.customer_service.exception.DuplicateResourceException;
import com.example.customer_service.exception.ResourceNotFoundException;
import com.example.customer_service.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserResponseDto createUser(UserRequestDto requestDto) {
        if (requestDto.getPassword() == null || requestDto.getPassword().isBlank()) {
            throw new IllegalArgumentException("Password is required when creating a user");
        }
        if (userRepository.existsByUsernameIgnoreCase(requestDto.getUsername())) {
            throw new DuplicateResourceException("User already exists with username: " + requestDto.getUsername());
        }
        if (userRepository.existsByEmailIgnoreCase(requestDto.getEmail())) {
            throw new DuplicateResourceException("User already exists with email: " + requestDto.getEmail());
        }

        User user = User.builder()
                .username(requestDto.getUsername().trim())
                .email(requestDto.getEmail().trim().toLowerCase())
                .password(passwordEncoder.encode(requestDto.getPassword()))
                .fullName(requestDto.getFullName())
                .phone(requestDto.getPhone())
                .address(requestDto.getAddress())
                .city(requestDto.getCity())
                .postalCode(requestDto.getPostalCode())
                .role(requestDto.getRole() != null ? requestDto.getRole() : UserRole.USER)
                .active(requestDto.getActive() != null ? requestDto.getActive() : true)
                .build();

        return toResponseDto(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponseDto login(LoginRequestDto requestDto) {
        String identifier = requestDto.getIdentifier().trim();
        User user = userRepository.findByEmailIgnoreCase(identifier)
                .or(() -> userRepository.findByUsernameIgnoreCase(identifier))
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalStateException("User account is disabled");
        }
        if (!passwordEncoder.matches(requestDto.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Invalid credentials");
        }
        return toResponseDto(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponseDto getUserById(Long id) {
        return toResponseDto(findUserOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponseDto getUserByEmail(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
        return toResponseDto(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponseDto getUserByUsername(String username) {
        User user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with username: " + username));
        return toResponseDto(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDto> getUsersByRole(UserRole role) {
        return userRepository.findByRole(role).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDto> getUsersByActive(boolean active) {
        return (active ? userRepository.findByActiveTrue() : userRepository.findByActiveFalse()).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    public UserResponseDto updateUser(Long id, UserRequestDto requestDto) {
        User existing = findUserOrThrow(id);
        String username = requestDto.getUsername().trim();
        String email = requestDto.getEmail().trim().toLowerCase();

        if (!existing.getUsername().equalsIgnoreCase(username)
                && userRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("User already exists with username: " + username);
        }
        if (!existing.getEmail().equalsIgnoreCase(email)
                && userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("User already exists with email: " + email);
        }

        existing.setUsername(username);
        existing.setEmail(email);
        if (requestDto.getPassword() != null && !requestDto.getPassword().isBlank()) {
            existing.setPassword(passwordEncoder.encode(requestDto.getPassword()));
        }
        existing.setFullName(requestDto.getFullName());
        existing.setPhone(requestDto.getPhone());
        existing.setAddress(requestDto.getAddress());
        existing.setCity(requestDto.getCity());
        existing.setPostalCode(requestDto.getPostalCode());
        if (requestDto.getRole() != null) {
            existing.setRole(requestDto.getRole());
        }
        if (requestDto.getActive() != null) {
            existing.setActive(requestDto.getActive());
        }
        return toResponseDto(userRepository.save(existing));
    }

    @Override
    public UserResponseDto toggleUserActive(Long id) {
        User existing = findUserOrThrow(id);
        existing.setActive(!Boolean.TRUE.equals(existing.getActive()));
        return toResponseDto(userRepository.save(existing));
    }

    @Override
    public void deleteUser(Long id) {
        User existing = findUserOrThrow(id);
        userRepository.delete(existing);
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private UserResponseDto toResponseDto(User user) {
        return UserResponseDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .address(user.getAddress())
                .city(user.getCity())
                .postalCode(user.getPostalCode())
                .role(user.getRole())
                .active(user.getActive())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
