package com.kfokam48.signUpManager.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
public class ChatAttachment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private Long messageId;
    
    @Column(nullable = false)
    private String filename;
    
    @Column(nullable = false)
    private String contentType;
    
    private Long fileSize;
    
    @Column(nullable = false)
    private String storageUrl;
    
    @Column(nullable = false)
    private LocalDateTime uploadedAt = LocalDateTime.now();
}
