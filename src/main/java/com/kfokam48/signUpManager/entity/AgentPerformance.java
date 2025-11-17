package com.kfokam48.signUpManager.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Entity
@Data
public class AgentPerformance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private Long agentId;
    
    @Column(nullable = false)
    private LocalDate date;
    
    private Integer dossiersTraites = 0;
    private Integer dossiersValides = 0;
    private Integer dossiersRejetes = 0;
    
    private Long tempsTraitementMoyenMinutes = 0L;
    
    private Double tauxSatisfaction = 0.0;
    private Integer reclamations = 0;
    
    private Double productivite = 0.0;
}
