package com.example.notification_service.repository;

import com.example.notification_service.entity.Notification;
import com.example.notification_service.entity.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findAllByOrderByCreatedAtDesc();

    List<Notification> findByTypeIgnoreCaseOrderByCreatedAtDesc(String type);

    List<Notification> findByStatusOrderByCreatedAtDesc(NotificationStatus status);

    List<Notification> findByProductIdOrderByCreatedAtDesc(Long productId);
}
