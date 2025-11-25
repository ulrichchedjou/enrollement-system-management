package com.kfokam48.signUpManager.service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.springframework.stereotype.Service;

import com.kfokam48.signUpManager.entity.Document;
import com.kfokam48.signUpManager.entity.Inscription;
import com.kfokam48.signUpManager.entity.StatutInscription;
import com.kfokam48.signUpManager.repository.InscriptionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkflowService {
    
    private final InscriptionRepository inscriptionRepository;
    private final EmailService emailService;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final RuleEngineService ruleEngineService;
    private final DocumentService documentService;
    
    public void processWorkflow(Long inscriptionId, StatutInscription newStatus) {
        Inscription inscription = inscriptionRepository.findById(inscriptionId).orElseThrow();
        StatutInscription oldStatus = inscription.getStatut();
        
        inscription.setStatut(newStatus);
        inscriptionRepository.save(inscription);
        
        // Étapes du workflow 5 étapes
        switch (newStatus) {
            case SOUMISE -> handleSoumise(inscription);
            case PRE_VALIDATION -> handlePreValidation(inscription);
            case CONTROLE_MANUEL -> handleControleManuel(inscription);
            case VALIDEE -> handleValidee(inscription);
            case REJETEE -> handleRejetee(inscription);
        }
        
        auditService.logStatusChange(inscriptionId, oldStatus, newStatus);
        
        // Notifications temps réel
        notificationService.notifyWorkflowChange(inscriptionId, 
            oldStatus != null ? oldStatus.name() : "NOUVEAU", 
            newStatus.name(), "USER");
        notificationService.notifyWorkflowChange(inscriptionId, 
            oldStatus != null ? oldStatus.name() : "NOUVEAU", 
            newStatus.name(), "ADMIN");
        
        log.info("Workflow traité: {} -> {} pour inscription {}", oldStatus, newStatus, inscriptionId);
    }
    
    private void handleSoumise(Inscription inscription) {
        emailService.sendEmail(inscription.getEmail(), "welcome", 
            Map.of("nom", inscription.getNom(), "prenom", inscription.getPrenom()));
    }
    
    private void handlePreValidation(Inscription inscription) {
        log.info("Inscription {} en pré-validation automatique", inscription.getId());
        
        // Appliquer les règles métier
        ruleEngineService.applyRules(inscription);
        inscriptionRepository.save(inscription);
    }
    
    private void handleControleManuel(Inscription inscription) {
        log.info("Inscription {} en contrôle manuel", inscription.getId());
    }
    
    private void handleValidee(Inscription inscription) {
        emailService.sendEmail(inscription.getEmail(), "validation",
            Map.of("nom", inscription.getNom(), "prenom", inscription.getPrenom()));
    }
    
    private void handleRejetee(Inscription inscription) {
        log.info("Inscription {} rejetée", inscription.getId());
        emailService.sendEmail(inscription.getEmail(), "rejection",
            Map.of("nom", inscription.getNom(), "prenom", inscription.getPrenom()));
    }
    
    public CompletableFuture<Void> processWorkflowParallel(Long inscriptionId) {
        return CompletableFuture.runAsync(() -> {
            Inscription inscription = inscriptionRepository.findById(inscriptionId).orElseThrow();
            
            // Validation parallèle des documents
            List<Document> documents = documentService.getDocumentsByInscription(inscriptionId);
            
            List<CompletableFuture<Void>> validations = documents.stream()
                .map(doc -> CompletableFuture.runAsync(() -> {
                    log.info("Validation parallèle du document {}", doc.getId());
                    // Logique de validation
                }))
                .toList();
            
            CompletableFuture.allOf(validations.toArray(new CompletableFuture[0])).join();
            
            log.info("Validation parallèle terminée pour inscription {}", inscriptionId);
        });
    }
}