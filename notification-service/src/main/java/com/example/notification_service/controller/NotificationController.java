package com.example.notification_service.controller;

import com.example.notification_service.dto.NotificationRequestDto;
import com.example.notification_service.dto.NotificationResponseDto;
import com.example.notification_service.entity.NotificationStatus;
import com.example.notification_service.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller exposing endpoints to query, create, mark read, and delete notifications.
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping
    public ResponseEntity<NotificationResponseDto> createNotification(
            @Valid @RequestBody NotificationRequestDto requestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(notificationService.createNotification(requestDto));
    }

    @GetMapping
    public ResponseEntity<List<NotificationResponseDto>> getNotifications(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) NotificationStatus status,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String audience,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String recipient) {
        if (audience != null && !audience.isBlank()) {
            return ResponseEntity.ok(notificationService.getNotificationsByAudience(audience));
        }
        if (userId != null) {
            return ResponseEntity.ok(notificationService.getNotificationsByUserId(userId));
        }
        if (recipient != null && !recipient.isBlank()) {
            return ResponseEntity.ok(notificationService.getNotificationsByRecipient(recipient));
        }
        if (type != null && !type.isBlank()) {
            return ResponseEntity.ok(notificationService.getNotificationsByType(type));
        }
        if (status != null) {
            return ResponseEntity.ok(notificationService.getNotificationsByStatus(status));
        }
        if (productId != null) {
            return ResponseEntity.ok(notificationService.getNotificationsByProductId(productId));
        }
        return ResponseEntity.ok(notificationService.getAllNotifications());
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<NotificationResponseDto>> getAdminNotifications() {
        return ResponseEntity.ok(notificationService.getNotificationsByAudience("ADMIN"));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<NotificationResponseDto>> getUserNotifications(@PathVariable Long userId) {
        return ResponseEntity.ok(notificationService.getNotificationsByUserId(userId));
    }

    @GetMapping("/my")
    public ResponseEntity<List<NotificationResponseDto>> getMyNotifications(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            String email = jwt.getClaimAsString("email");
            if (email != null && !email.isBlank()) {
                return ResponseEntity.ok(notificationService.getNotificationsByRecipient(email));
            }
        }
        return ResponseEntity.ok(List.of());
    }

    @GetMapping("/{id}")
    public ResponseEntity<NotificationResponseDto> getNotificationById(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.getNotificationById(id));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<NotificationResponseDto> markAsRead(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.markAsRead(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteNotification(@PathVariable Long id) {
        notificationService.deleteNotification(id);
        return ResponseEntity.noContent().build();
    }
}
