package com.kfokam48.signUpManager.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class WorkflowRule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String name;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @Column(nullable = false, columnDefinition = "TEXT")
    private String condition; // Expression SpEL
    
    @Column(nullable = false)
    private String action;
    
    private Integer priority = 0;
    
    private boolean active = true;
    
    @Enumerated(EnumType.STRING)
    private RuleType type = RuleType.VALIDATION;
    
    public enum RuleType {
        VALIDATION, ROUTING, NOTIFICATION, ESCALATION
    }
}
