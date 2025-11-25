package com.kfokam48.signUpManager.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
public class AntivirusScanLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private Long inscriptionId;
    private Long documentId;
    private String userId;
    private String filename;
    
    @Column(nullable = false)
    private LocalDateTime scanTimestamp;
    
    @Column(nullable = false)
    private Boolean clean;
    
    private String status; // CLEAN, INFECTED, SCAN_FAILED, DISABLED
    private String virusSignature;
    private String antivirusVersion;
    
    @Column(columnDefinition = "TEXT")
    private String scanDetails;
}
