package com.placement.portal.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// An in-app notification shown under the bell icon. recipientRole + recipientId point at a
// student, admin or recruiter (each role has its own table, so there is no foreign key).
@Entity
@Table(name = "notifications", indexes = @Index(name = "idx_notification_recipient",
        columnList = "recipient_role,recipient_id,created_at"))
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recipient_role", nullable = false, length = 20)
    private String recipientRole;

    @Column(name = "recipient_id", nullable = false)
    private Long recipientId;

    @Column(nullable = false, length = 500)
    private String message;

    // Where clicking the notification goes (always a path inside the portal)
    @Column(length = 300)
    private String link;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    public Notification() {
    }

    public Notification(String recipientRole, Long recipientId, String message, String link) {
        this.recipientRole = recipientRole;
        this.recipientId = recipientId;
        this.message = message.length() > 500 ? message.substring(0, 500) : message;
        this.link = link;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getRecipientRole() {
        return recipientRole;
    }

    public Long getRecipientId() {
        return recipientId;
    }

    public String getMessage() {
        return message;
    }

    public String getLink() {
        return link;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getReadAt() {
        return readAt;
    }

    public boolean isRead() {
        return readAt != null;
    }

    public void setReadAt(LocalDateTime readAt) {
        this.readAt = readAt;
    }
}
