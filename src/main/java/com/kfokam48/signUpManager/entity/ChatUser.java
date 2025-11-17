package com.kfokam48.signUpManager.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
public class ChatUser {
    @Id
    private String userId;
    
    private String username;
    
    @Enumerated(EnumType.STRING)
    private User.Role role;
    
    private Boolean online = false;
    private Boolean blocked = false;
    private String blockedBy; // Admin qui a bloqué
    private LocalDateTime lastSeen;
}