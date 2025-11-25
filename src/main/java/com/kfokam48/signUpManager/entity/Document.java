package com.kfokam48.signUpManager.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
@Table(indexes = {
    @Index(name = "idx_document_inscription_status", columnList = "inscriptionId, status"),
    @Index(name = "idx_document_inscription", columnList = "inscriptionId")
})
public class Document {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private Long inscriptionId;
    
    @Column(nullable = false)
    private String filename;
    
    @Column(nullable = false)
    private String originalFilename;
    
    @Column(nullable = false)
    private String contentType;
    
    @Column(nullable = false)
    private Long fileSize;
    
    @Column(nullable = false)
    private String documentType; // CNI, DIPLOME, PHOTO, ACTE_NAISSANCE
    
    private String storageUrl;
    private String localPath;
    private String hash;
    
    @Enumerated(EnumType.STRING)
    private DocumentStatus status = DocumentStatus.PENDING;
    
    private Boolean validated = false;
    private String validationMessage;
    
    @Column(columnDefinition = "TEXT")
    private String ocrText;
    
    private Boolean fraudDetected = false;
    private String fraudReason;
    
    @Column(nullable = false)
    private LocalDateTime uploadedAt = LocalDateTime.now();
    
    private LocalDateTime validatedAt;
    private String validatedBy;
    
    public enum DocumentStatus {
        PENDING, VALIDATING, VALIDATED, REJECTED, FRAUD_DETECTED
    }
}
