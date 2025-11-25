package com.kfokam48.signUpManager.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@Table(indexes = {
    @Index(name = "idx_agent_statut_charge", columnList = "statut, chargeActuelle"),
    @Index(name = "idx_agent_username", columnList = "username")
})
public class Agent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String username;
    
    private String nom;
    private String prenom;
    private String email;
    
    @Enumerated(EnumType.STRING)
    private StatutAgent statut = StatutAgent.ACTIF;
    
    private Integer chargeActuelle = 0; // Nombre de dossiers assignés
    private Integer chargeMaximale = 10; // Limite de dossiers
    
    private LocalDateTime derniereConnexion;
    private String specialite; // Ex: "documents_medicaux", "formations_techniques"
    
    @OneToMany
    @JoinColumn(name = "agentId", referencedColumnName = "id")
    private List<AgentSkill> skills = new ArrayList<>();
    
    @OneToMany
    @JoinColumn(name = "agentId", referencedColumnName = "id")
    private List<AgentPerformance> performances = new ArrayList<>();
    
    public enum StatutAgent {
        ACTIF, INACTIF, CONGE, SURCHARGE
    }
}