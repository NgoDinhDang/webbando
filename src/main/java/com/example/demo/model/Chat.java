package com.example.demo.model;

import java.time.LocalDateTime;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "chats")
public class Chat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(columnDefinition = "LONGTEXT", nullable = false)
    private String message;

    @Column(name = "sender_type", nullable = false)
    private String senderType; // "USER" or "ADMIN"

    @Column(name = "is_read", nullable = false)
    private Boolean isRead = false;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // ==================== CONSTRUCTORS ====================
    public Chat() {
        this.createdAt = LocalDateTime.now();
        this.isRead = false;
    }

    public Chat(User user, String message, String senderType) {
        this.user = user;
        this.message = message;
        this.senderType = senderType;
        this.isRead = false;
        this.createdAt = LocalDateTime.now();
    }

    // ==================== GETTERS & SETTERS ====================
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSenderType() {
        return senderType;
    }

    public void setSenderType(String senderType) {
        this.senderType = senderType;
    }

    public Boolean getIsRead() {
        return isRead;
    }

    public void setIsRead(Boolean isRead) {
        this.isRead = isRead;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    // ==================== UTILITY METHODS ====================
    public boolean isFromAdmin() {
        return "ADMIN".equals(senderType);
    }

    public boolean isFromUser() {
        return "USER".equals(senderType);
    }

    @Override
    public String toString() {
        return "Chat{" +
                "id=" + id +
                ", user=" + (user != null ? user.getId() : null) +
                ", message='" + message + '\'' +
                ", senderType='" + senderType + '\'' +
                ", isRead=" + isRead +
                ", createdAt=" + createdAt +
                '}';
    }
}
