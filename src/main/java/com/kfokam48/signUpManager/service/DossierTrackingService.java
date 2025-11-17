package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.Inscription;
import com.kfokam48.signUpManager.entity.StatutInscription;
import com.kfokam48.signUpManager.repository.InscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DossierTrackingService {
    
    private final InscriptionRepository inscriptionRepository;
    private final JwtService jwtService;
    
    public Map<String, Object> getTrackingInfo(String token) {
        if (!jwtService.validateToken(token)) {
            throw new RuntimeException("Token invalide");
        }
        
        String email = jwtService.extractEmail(token);
        Inscription inscription = inscriptionRepository.findByEmail(email);
        
        return Map.of(
            "inscriptionId", inscription.getId(),
            "statut", inscription.getStatut(),
            "progression", calculateProgression(inscription.getStatut()),
            "etapeActuelle", getEtapeDescription(inscription.getStatut()),
            "tempsEcoule", getTempsEcoule(inscription),
            "prochainEtape", getProchainEtape(inscription.getStatut()),
            "agentAssigne", inscription.getAgentAssigne() != null ? inscription.getAgentAssigne() : "Non assigné",
            "documentsRequis", getDocumentsRequis(inscription.getStatut())
        );
    }
    
    private int calculateProgression(StatutInscription statut) {
        return switch (statut) {
            case SOUMISE -> 20;
            case PRE_VALIDATION -> 40;
            case CONTROLE_MANUEL -> 60;
            case VALIDEE -> 100;
            case REJETEE -> 0;
        };
    }
    
    private String getEtapeDescription(StatutInscription statut) {
        return switch (statut) {
            case SOUMISE -> "Dossier soumis - En attente de pré-validation";
            case PRE_VALIDATION -> "Pré-validation automatique en cours (≈2 minutes)";
            case CONTROLE_MANUEL -> "Contrôle manuel par un agent";
            case VALIDEE -> "Dossier validé - Inscription confirmée";
            case REJETEE -> "Dossier rejeté - Voir motifs";
        };
    }
    
    private String getTempsEcoule(Inscription inscription) {
        long minutes = ChronoUnit.MINUTES.between(inscription.getDateInscription(), LocalDateTime.now());
        if (minutes < 60) return minutes + " minutes";
        long hours = minutes / 60;
        if (hours < 24) return hours + " heures";
        return (hours / 24) + " jours";
    }
    
    private String getProchainEtape(StatutInscription statut) {
        return switch (statut) {
            case SOUMISE -> "Pré-validation automatique";
            case PRE_VALIDATION -> "Attribution à un agent";
            case CONTROLE_MANUEL -> "Décision finale";
            case VALIDEE, REJETEE -> "Processus terminé";
        };
    }
    
    private String[] getDocumentsRequis(StatutInscription statut) {
        if (statut == StatutInscription.CONTROLE_MANUEL) {
            return new String[]{"CNI recto/verso", "Relevé de notes", "Photo d'identité", "Acte de naissance"};
        }
        return new String[]{};
    }
}