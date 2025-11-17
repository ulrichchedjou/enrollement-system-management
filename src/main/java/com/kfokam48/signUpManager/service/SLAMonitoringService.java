package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.Inscription;
import com.kfokam48.signUpManager.entity.StatutInscription;
import com.kfokam48.signUpManager.entity.WorkflowSLA;
import com.kfokam48.signUpManager.repository.InscriptionRepository;
import com.kfokam48.signUpManager.repository.WorkflowSLARepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SLAMonitoringService {
    
    private final InscriptionRepository inscriptionRepository;
    private final WorkflowSLARepository slaRepository;
    private final NotificationService notificationService;
    
    @Scheduled(fixedRate = 300000) // Toutes les 5 minutes
    public void checkSLAViolations() {
        List<Inscription> activeInscriptions = inscriptionRepository.findAll().stream()
            .filter(i -> i.getStatut() != StatutInscription.VALIDEE && 
                        i.getStatut() != StatutInscription.REJETEE)
            .toList();
        
        for (Inscription inscription : activeInscriptions) {
            checkInscriptionSLA(inscription);
        }
    }
    
    private void checkInscriptionSLA(Inscription inscription) {
        WorkflowSLA sla = slaRepository.findByEtapeAndActiveTrue(inscription.getStatut())
            .orElse(null);
        
        if (sla == null) {
            return;
        }
        
        LocalDateTime referenceDate = inscription.getDateAttribution() != null 
            ? inscription.getDateAttribution() 
            : inscription.getDateInscription();
        
        long minutesElapsed = Duration.between(referenceDate, LocalDateTime.now()).toMinutes();
        
        // Vérifier alerte
        if (sla.getDelaiAlerteMinutes() != null && minutesElapsed >= sla.getDelaiAlerteMinutes()) {
            sendSLAAlert(inscription, sla, minutesElapsed);
        }
        
        // Vérifier dépassement
        if (minutesElapsed >= sla.getDelaiMaximalMinutes()) {
            handleSLAViolation(inscription, sla, minutesElapsed);
        }
    }
    
    private void sendSLAAlert(Inscription inscription, WorkflowSLA sla, long minutesElapsed) {
        String message = String.format(
            "ALERTE SLA: Dossier %d en %s depuis %d minutes (seuil: %d minutes)",
            inscription.getId(), inscription.getStatut(), minutesElapsed, sla.getDelaiAlerteMinutes()
        );
        
        notificationService.sendToAdmin(message);
        
        if (inscription.getAgentAssigne() != null) {
            notificationService.sendToAgent(inscription.getAgentAssigne(), message);
        }
        
        log.warn(message);
    }
    
    private void handleSLAViolation(Inscription inscription, WorkflowSLA sla, long minutesElapsed) {
        String message = String.format(
            "VIOLATION SLA: Dossier %d en %s depuis %d minutes (max: %d minutes)",
            inscription.getId(), inscription.getStatut(), minutesElapsed, sla.getDelaiMaximalMinutes()
        );
        
        notificationService.sendToAdmin(message);
        
        // Escalade
        if (sla.getEscalationAction() != null) {
            executeEscalation(inscription, sla.getEscalationAction());
        }
        
        log.error(message);
    }
    
    private void executeEscalation(Inscription inscription, String action) {
        switch (action) {
            case "REASSIGN" -> {
                log.info("Réattribution automatique du dossier {}", inscription.getId());
                // Logique de réattribution
            }
            case "PRIORITY_BOOST" -> {
                inscription.setPriorite(Math.min(inscription.getPriorite() + 2, 5));
                inscriptionRepository.save(inscription);
                log.info("Priorité augmentée pour le dossier {}", inscription.getId());
            }
            case "NOTIFY_SUPERVISOR" -> {
                notificationService.sendToAdmin("URGENT: Dossier " + inscription.getId() + " nécessite intervention");
            }
            default -> log.warn("Action d'escalade inconnue: {}", action);
        }
    }
}
