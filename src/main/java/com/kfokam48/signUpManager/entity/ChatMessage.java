package com.kfokam48.signUpManager.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
public class ChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String senderId;
    private String senderName;
    private String receiverId; // null pour messages publics
    private String content;
    
    @Enumerated(EnumType.STRING)
    private MessageType type = MessageType.CHAT;
    
    private LocalDateTime timestamp = LocalDateTime.now();
    private Boolean deleted = false;
    private String deletedBy; // Admin qui a supprimé
    
    public enum MessageType {
        CHAT, JOIN, LEAVE, SYSTEM
    }
}