package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.Inscription;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.Period;
import java.util.regex.Pattern;

@Service
@Slf4j
public class PreValidationService {
    
    private final Pattern namePattern = Pattern.compile("^[a-zA-ZÀ-ÿ\\s-']+$");
    private final Pattern emailPattern = Pattern.compile("^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}$");
    private final Pattern phonePattern = Pattern.compile("^\\+?[1-9]\\d{1,14}$");
    
    public ValidationResult validateInscription(Inscription inscription) {
        log.info("Début pré-validation pour inscription {}", inscription.getId());
        
        // Validation nom (alphabet uniquement)
        if (!namePattern.matcher(inscription.getNom()).matches()) {
            return new ValidationResult(false, "Nom invalide - alphabet uniquement");
        }
        
        if (!namePattern.matcher(inscription.getPrenom()).matches()) {
            return new ValidationResult(false, "Prénom invalide - alphabet uniquement");
        }
        
        // Validation âge ≥16 ans
        if (!isValidAge(inscription.getDateNaissance())) {
            return new ValidationResult(false, "Âge minimum 16 ans requis");
        }
        
        // Double vérification email
        if (!emailPattern.matcher(inscription.getEmail()).matches()) {
            return new ValidationResult(false, "Format email invalide");
        }
        
        // Validation téléphone international
        if (inscription.getTelephone() != null && !phonePattern.matcher(inscription.getTelephone()).matches()) {
            return new ValidationResult(false, "Format téléphone invalide");
        }
        
        // Validation non-chevauchement périodes formation
        if (!validateFormationPeriods(inscription.getFormationDemandee())) {
            return new ValidationResult(false, "Chevauchement de périodes de formation détecté");
        }
        
        // Détection fraude élémentaire
        if (inscription.getFraudeDetectee()) {
            return new ValidationResult(false, "Fraude détectée");
        }
        
        log.info("Pré-validation réussie pour inscription {}", inscription.getId());
        return new ValidationResult(true, "Pré-validation réussie");
    }
    
    private boolean isValidAge(String dateNaissance) {
        if (dateNaissance == null) return false;
        try {
            LocalDate birthDate = LocalDate.parse(dateNaissance);
            return Period.between(birthDate, LocalDate.now()).getYears() >= 16;
        } catch (Exception e) {
            return false;
        }
    }
    
    private boolean validateFormationPeriods(String formationDemandee) {
        // Simulation validation non-chevauchement
        return formationDemandee != null && !formationDemandee.contains("CONFLIT");
    }
    
    public record ValidationResult(boolean valid, String message) {}
}