package com.kfokam48.signUpManager.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class WorkflowSLA {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutInscription etape;
    
    @Column(nullable = false)
    private Long delaiMaximalMinutes;
    
    private Long delaiAlerteMinutes;
    
    @Column(columnDefinition = "TEXT")
    private String escalationAction;
    
    private boolean active = true;
}
