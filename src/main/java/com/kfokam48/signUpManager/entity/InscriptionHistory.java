package com.kfokam48.signUpManager.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
public class InscriptionHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private Long inscriptionId;
    
    @Column(nullable = false)
    private String fieldName;
    
    @Column(columnDefinition = "TEXT")
    private String oldValue;
    
    @Column(columnDefinition = "TEXT")
    private String newValue;
    
    @Column(nullable = false)
    private LocalDateTime changedAt = LocalDateTime.now();
    
    private String changedBy;
    
    @Enumerated(EnumType.STRING)
    private ChangeType changeType = ChangeType.UPDATE;
    
    public enum ChangeType {
        CREATE, UPDATE, DELETE, STATUS_CHANGE
    }
}
