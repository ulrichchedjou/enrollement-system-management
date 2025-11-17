package com.kfokam48.signUpManager.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
public class UserSession {
    @Id
    private String sessionId;
    
    @Column(nullable = false)
    private Long userId;
    
    private String ipAddress;
    private String userAgent;
    private String deviceInfo;
    
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
    
    private LocalDateTime lastActivity = LocalDateTime.now();
    
    private boolean active = true;
}
