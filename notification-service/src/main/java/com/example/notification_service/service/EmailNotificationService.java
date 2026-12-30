package com.example.notification_service.service;

import com.example.notification_service.dto.OrderEvent;
import com.example.notification_service.dto.OrderItemEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Sends order confirmation and status update emails to customers.
 * Uses {@link JavaMailSender} when {@code app.mail.enabled=true} and SMTP is configured;
 * otherwise logs the rendered email so local environments work without an SMTP server.
 */
@Service
@Slf4j
public class EmailNotificationService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${app.mail.from:no-reply@parashop.local}")
    private String fromAddress;

    public EmailNotificationService(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSenderProvider = mailSenderProvider;
    }

    public boolean sendOrderConfirmationEmail(OrderEvent event) {
        String recipient = event.getCustomerEmail();
        if (recipient == null || recipient.isBlank()) {
            log.warn("Cannot send order confirmation email for order {}: customerEmail is missing", event.getOrderNumber());
            return false;
        }
        String subject = "ParaShop - Order Confirmation #" + event.getOrderNumber();
        String body = buildOrderConfirmationBody(event);
        return sendEmail(recipient, subject, body);
    }

    public boolean sendOrderStatusEmail(OrderEvent event) {
        String recipient = event.getCustomerEmail();
        if (recipient == null || recipient.isBlank()) {
            log.warn("Cannot send order status email for order {}: customerEmail is missing", event.getOrderNumber());
            return false;
        }
        String subject = "ParaShop - Order #" + event.getOrderNumber() + " Status: " + event.getStatus();
        String body = buildOrderStatusBody(event);
        return sendEmail(recipient, subject, body);
    }

    public boolean sendEmail(String to, String subject, String body) {
        if (!mailEnabled) {
            log.info("[MAIL-SIMULATED] To: {} | Subject: {}\n{}", to, subject, body);
            return true;
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.warn("app.mail.enabled=true but no JavaMailSender bean is available; logging email instead. To={}, Subject={}", to, subject);
            return false;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Email sent successfully to {} (subject='{}')", to, subject);
            return true;
        } catch (Exception ex) {
            log.error("Failed to send email to {} (subject='{}'): {}", to, subject, ex.getMessage());
            throw ex;
        }
    }

    public String buildOrderConfirmationBody(OrderEvent event) {
        StringBuilder sb = new StringBuilder();
        sb.append("Hello ").append(event.getUsername() != null ? event.getUsername() : "Customer").append(",\n\n");
        sb.append("Thank you for your order at ParaShop!\n\n");
        sb.append("Order ID: ").append(event.getOrderId()).append("\n");
        sb.append("Order Number: ").append(event.getOrderNumber()).append("\n");
        sb.append("Status: ").append(event.getStatus()).append("\n\n");
        sb.append("Products:\n");
        if (event.getItems() != null && !event.getItems().isEmpty()) {
            for (OrderItemEvent item : event.getItems()) {
                sb.append(" - ")
                        .append(item.getProductName())
                        .append(" x").append(item.getQuantity())
                        .append(" (Unit: ").append(item.getUnitPrice()).append(" DT")
                        .append(", Subtotal: ").append(item.getSubtotal()).append(" DT)\n");
            }
        }
        sb.append("\nTotal Price: ").append(event.getTotalAmount()).append(" DT\n");
        if (event.getShippingAddress() != null && !event.getShippingAddress().isBlank()) {
            sb.append("Shipping Address: ").append(event.getShippingAddress());
            if (event.getShippingCity() != null && !event.getShippingCity().isBlank()) {
                sb.append(", ").append(event.getShippingCity());
            }
            sb.append("\n");
        }
        sb.append("\nWe will notify you as your order status changes.\n— ParaShop Team");
        return sb.toString();
    }

    public String buildOrderStatusBody(OrderEvent event) {
        StringBuilder sb = new StringBuilder();
        sb.append("Hello ").append(event.getUsername() != null ? event.getUsername() : "Customer").append(",\n\n");
        sb.append("Your ParaShop order status has been updated.\n\n");
        sb.append("Order ID: ").append(event.getOrderId()).append("\n");
        sb.append("Order Number: ").append(event.getOrderNumber()).append("\n");
        if (event.getPreviousStatus() != null) {
            sb.append("Previous Status: ").append(event.getPreviousStatus()).append("\n");
        }
        sb.append("New Status: ").append(event.getStatus()).append("\n");
        sb.append("Total Price: ").append(event.getTotalAmount()).append(" DT\n");
        if (event.getReason() != null && !event.getReason().isBlank()) {
            sb.append("Note: ").append(event.getReason()).append("\n");
        }
        sb.append("\n— ParaShop Team");
        return sb.toString();
    }
}
