package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.dto.InscriptionRequest;
import com.kfokam48.signUpManager.entity.Inscription;
import com.kfokam48.signUpManager.entity.StatutInscription;
import com.kfokam48.signUpManager.entity.User;
import com.kfokam48.signUpManager.repository.InscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class InscriptionService {
    
    private final InscriptionRepository inscriptionRepository;
    private final WorkflowService workflowService;
    private final IntegrationService integrationService;
    private final AuditService auditService;
    private final PreValidationService preValidationService;
    private final AgentService agentService;
    private final JwtService jwtService;
    private final EmailService emailService;
    
    public Inscription creerInscriptionManuelle(InscriptionRequest request) {
        if (inscriptionRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email déjà utilisé");
        }
        
        Inscription inscription = new Inscription();
        inscription.setEmail(request.getEmail());
        inscription.setNom(request.getNom());
        inscription.setPrenom(request.getPrenom());
        inscription.setTelephone(request.getTelephone());
        inscription.setDateNaissance(request.getDateNaissance());
        inscription.setAdresse(request.getAdresse());
        inscription.setEtablissementOrigine(request.getEtablissementOrigine());
        inscription.setFormationDemandee(request.getFormationDemandee());
        
        // Créer compte utilisateur
        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(request.getMotDePasse()); // À encoder avec BCrypt
        
        inscription = processInscription(inscription);
        user.setInscription(inscription);
        
        // Générer token JWT
        String token = jwtService.generateToken(inscription.getEmail(), inscription.getId());
        log.info("Token généré pour inscription {}: {}", inscription.getId(), token.substring(0, 20) + "...");
        
        return inscription;
    }
    
    public Inscription creerDepuisOAuth2(OAuth2User oauth2User) {
        String email = oauth2User.getAttribute("email");
        
        if (inscriptionRepository.existsByEmail(email)) {
            return inscriptionRepository.findByEmail(email);
        }
        
        Inscription inscription = new Inscription();
        inscription.setEmail(email);
        inscription.setNom(oauth2User.getAttribute("family_name"));
        inscription.setPrenom(oauth2User.getAttribute("given_name"));
        
        return processInscription(inscription);
    }
    
    private Inscription processInscription(Inscription inscription) {
        inscription = inscriptionRepository.save(inscription);
        
        // Générer token JWT pour OAuth2
        String token = jwtService.generateToken(inscription.getEmail(), inscription.getId());
        log.info("Token OAuth2 généré pour inscription {}", inscription.getId());
        
        // Envoyer email avec token
        emailService.sendEmail(inscription.getEmail(), "welcome", Map.of(
            "nom", inscription.getNom(),
            "prenom", inscription.getPrenom(),
            "inscriptionId", inscription.getId().toString(),
            "portalUrl", "https://portal.example.com/dossier?token=" + token
        ));
        
        // Démarrer le workflow
        workflowService.processWorkflow(inscription.getId(), StatutInscription.SOUMISE);
        
        // Pré-validation automatique (2 minutes)
        var validationResult = preValidationService.validateInscription(inscription);
        if (validationResult.valid()) {
            workflowService.processWorkflow(inscription.getId(), StatutInscription.PRE_VALIDATION);
            agentService.assignOptimalAgent(inscription.getId());
            workflowService.processWorkflow(inscription.getId(), StatutInscription.CONTROLE_MANUEL);
        } else {
            workflowService.processWorkflow(inscription.getId(), StatutInscription.REJETEE);
        }
        
        return inscription;
    }
}