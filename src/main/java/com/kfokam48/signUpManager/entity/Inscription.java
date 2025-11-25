package com.kfokam48.signUpManager.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
@Table(indexes = {
    @Index(name = "idx_inscription_statut_date", columnList = "statut, dateAttribution"),
    @Index(name = "idx_inscription_agent", columnList = "agentAssigne")
})
public class Inscription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String nom;
    
    @Column(nullable = false)
    private String prenom;
    
    @Column(nullable = false, unique = true)
    private String email;
    
    private String telephone;
    
    @Column(columnDefinition = "TEXT")
    private String documentsPath;
    
    @Column(nullable = false)
    private LocalDateTime dateInscription = LocalDateTime.now();
    
    @Enumerated(EnumType.STRING)
    private StatutInscription statut = StatutInscription.SOUMISE;
    
    private String dateNaissance;
    private String adresse;
    private String etablissementOrigine;
    private String formationDemandee;
    private LocalDateTime dateAttribution;
    private String agentAssigne;
    private Integer priorite = 1;
    private Boolean fraudeDetectee = false;
}