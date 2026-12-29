
package com.example.customer_service.service;

import com.example.customer_service.dto.LoginRequestDto;
import com.example.customer_service.dto.LoginResponseDto;
import com.example.customer_service.dto.KeycloakTokenResponse;
import com.example.customer_service.dto.UserRequestDto;
import com.example.customer_service.dto.UserResponseDto;
import com.example.customer_service.entity.User;
import com.example.customer_service.entity.UserRole;
import java.util.Map;
import com.example.customer_service.exception.DuplicateResourceException;
import com.example.customer_service.exception.ResourceNotFoundException;
import com.example.customer_service.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RestClient keycloakRestClient;

    @Value("${app.keycloak.admin-client-id}")
    private String keycloakAdminClientId;

    @Value("${app.keycloak.admin-client-secret:}")
    private String keycloakAdminClientSecret;

    @Value("${app.keycloak.server-url}")
    private String keycloakServerUrl;

    @Value("${app.keycloak.realm}")
    private String keycloakRealm;

    @Value("${app.keycloak.token-uri}")
    private String keycloakTokenUri;

    @Value("${app.keycloak.client-id}")
    private String keycloakClientId;

    @Value("${app.keycloak.client-secret:}")
    private String keycloakClientSecret;

    // ==========================================
    // CREATE USER
    // ==========================================

    @Override
    public UserResponseDto createUser(UserRequestDto requestDto) {

        String username = requestDto.getUsername().trim();
        String email = requestDto.getEmail().trim().toLowerCase();

        // Check duplicate username
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException(
                    "Username already exists");
        }

        // Check duplicate email
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException(
                    "Email already exists");
        }

        // Get Keycloak admin token
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();

        form.add("client_id", keycloakAdminClientId);
        if (keycloakAdminClientSecret != null && !keycloakAdminClientSecret.isBlank()) {
            form.add("client_secret", keycloakAdminClientSecret);
        }
        form.add("grant_type", "client_credentials");

        try {
            KeycloakTokenResponse token = keycloakRestClient.post()
                    .uri(keycloakTokenUri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(KeycloakTokenResponse.class);

            if (token == null || token.accessToken() == null) {
                throw new IllegalStateException("Keycloak authentication failed");
            }

            // Create user in Keycloak
            Map<String, Object> credential = Map.of(
                    "type", "password",
                    "value", requestDto.getPassword(),
                    "temporary", false);

            String fullName = requestDto.getFullName() != null
                    ? requestDto.getFullName().trim()
                    : "";
            String firstName;
            String lastName;
            if (fullName.isEmpty()) {
                firstName = username;
                lastName = username;
            } else {
                String[] nameParts = fullName.split("\\s+", 2);
                firstName = nameParts[0];
                lastName = nameParts.length > 1 ? nameParts[1] : nameParts[0];
            }

            Map<String, Object> keycloakUser = Map.of(
                    "username", username,
                    "email", email,
                    "firstName", firstName,
                    "lastName", lastName,
                    "emailVerified", true,
                    "enabled", true,
                    "requiredActions", List.of(),
                    "credentials", List.of(credential));

            keycloakRestClient.post()
                    .uri(keycloakServerUrl + "/admin/realms/"
                            + keycloakRealm + "/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + token.accessToken())
                    .body(keycloakUser)
                    .retrieve()
                    .toBodilessEntity();

            // Save user in MySQL
            User user = new User();

            user.setUsername(username);
            user.setEmail(email);
            user.setPassword("KEYCLOAK_MANAGED");
            user.setFullName(requestDto.getFullName());
            user.setPhone(requestDto.getPhone());
            user.setAddress(requestDto.getAddress());
            user.setCity(requestDto.getCity());
            user.setPostalCode(requestDto.getPostalCode());
            user.setRole(UserRole.USER);
            user.setActive(true);

            return toResponseDto(userRepository.save(user));

        } catch (RestClientResponseException ex) {

            throw new IllegalArgumentException(
                    "Failed to create Keycloak user (" + ex.getStatusCode() + "): "
                            + ex.getResponseBodyAsString());
        }
    }
    // ==========================================
    // LOGIN WITH KEYCLOAK
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public LoginResponseDto login(LoginRequestDto requestDto) {

        String identifier = requestDto.getIdentifier().trim();

        // Find customer in MySQL using email or username.
        User user = userRepository.findByEmailIgnoreCase(identifier)
                .or(() -> userRepository.findByUsernameIgnoreCase(identifier))
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));

        // Check customer account status.
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalStateException(
                    "User account is disabled");
        }

        // Prepare Keycloak token request.
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();

        form.add("client_id", keycloakClientId);
        if (keycloakClientSecret != null && !keycloakClientSecret.isBlank()) {
            form.add("client_secret", keycloakClientSecret);
        }
        form.add("grant_type", "password");
        form.add("username", user.getUsername());
        form.add("password", requestDto.getPassword());

        try {

            // Authenticate against Keycloak.
            KeycloakTokenResponse token = keycloakRestClient.post()
                    .uri(keycloakTokenUri)
                    .contentType(
                            MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(KeycloakTokenResponse.class);

            if (token == null || token.accessToken() == null) {
                throw new IllegalStateException(
                        "Keycloak did not return an access token");
            }

            // Return tokens and customer information.
            return LoginResponseDto.builder()
                    .accessToken(token.accessToken())
                    .refreshToken(token.refreshToken())
                    .tokenType(token.tokenType())
                    .expiresIn(token.expiresIn())
                    .refreshExpiresIn(token.refreshExpiresIn())
                    .user(toResponseDto(user))
                    .build();

        } catch (RestClientResponseException ex) {

            throw new IllegalArgumentException(
                    "Keycloak authentication failed (" + ex.getStatusCode() + "): "
                            + ex.getResponseBodyAsString());
        }
    }

    // ==========================================
    // GET USER BY ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public UserResponseDto getUserById(Long id) {
        return toResponseDto(findUserOrThrow(id));
    }

    // ==========================================
    // GET USER BY EMAIL
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public UserResponseDto getUserByEmail(String email) {

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with email: " + email));

        return toResponseDto(user);
    }

    // ==========================================
    // GET USER BY USERNAME
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public UserResponseDto getUserByUsername(String username) {

        User user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with username: " + username));

        return toResponseDto(user);
    }

    // ==========================================
    // GET ALL USERS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDto> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(this::toResponseDto)
                .toList();
    }

    // ==========================================
    // GET USERS BY ROLE
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDto> getUsersByRole(UserRole role) {

        return userRepository.findByRole(role)
                .stream()
                .map(this::toResponseDto)
                .toList();
    }

    // ==========================================
    // GET USERS BY ACTIVE STATUS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDto> getUsersByActive(boolean active) {

        return (active
                ? userRepository.findByActiveTrue()
                : userRepository.findByActiveFalse())
                .stream()
                .map(this::toResponseDto)
                .toList();
    }

    // ==========================================
    // UPDATE USER
    // ==========================================

    @Override
    public UserResponseDto updateUser(
            Long id,
            UserRequestDto requestDto) {

        User existing = findUserOrThrow(id);

        String username = requestDto.getUsername().trim();
        String email = requestDto.getEmail().trim().toLowerCase();

        if (!existing.getUsername().equalsIgnoreCase(username)
                && userRepository.existsByUsernameIgnoreCase(username)) {

            throw new DuplicateResourceException(
                    "User already exists with username: " + username);
        }

        if (!existing.getEmail().equalsIgnoreCase(email)
                && userRepository.existsByEmailIgnoreCase(email)) {

            throw new DuplicateResourceException(
                    "User already exists with email: " + email);
        }

        existing.setUsername(username);
        existing.setEmail(email);

        // Password changes must be handled by Keycloak.
        // Do not update a local password here.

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

    // ==========================================
    // TOGGLE USER ACTIVE
    // ==========================================

    @Override
    public UserResponseDto toggleUserActive(Long id) {

        User existing = findUserOrThrow(id);

        existing.setActive(!Boolean.TRUE.equals(existing.getActive()));

        return toResponseDto(userRepository.save(existing));
    }

    // ==========================================
    // DELETE USER
    // ==========================================

    @Override
    public void deleteUser(Long id) {

        User existing = findUserOrThrow(id);

        userRepository.delete(existing);
    }

    // ==========================================
    // FIND USER
    // ==========================================

    private User findUserOrThrow(Long id) {

        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + id));
    }

    // ==========================================
    // ENTITY TO RESPONSE DTO
    // ==========================================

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
