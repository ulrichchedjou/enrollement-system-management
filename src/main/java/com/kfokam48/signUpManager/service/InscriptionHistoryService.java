package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.Inscription;
import com.kfokam48.signUpManager.entity.InscriptionHistory;
import com.kfokam48.signUpManager.repository.InscriptionHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class InscriptionHistoryService {
    
    private final InscriptionHistoryRepository historyRepository;
    
    public void trackChange(Inscription old, Inscription updated, String changedBy) {
        if (old == null) {
            // Création
            InscriptionHistory history = new InscriptionHistory();
            history.setInscriptionId(updated.getId());
            history.setFieldName("CREATE");
            history.setNewValue("Inscription créée");
            history.setChangedBy(changedBy);
            history.setChangeType(InscriptionHistory.ChangeType.CREATE);
            historyRepository.save(history);
            return;
        }
        
        // Comparer les champs
        trackFieldChange(old.getId(), "nom", old.getNom(), updated.getNom(), changedBy);
        trackFieldChange(old.getId(), "prenom", old.getPrenom(), updated.getPrenom(), changedBy);
        trackFieldChange(old.getId(), "email", old.getEmail(), updated.getEmail(), changedBy);
        trackFieldChange(old.getId(), "telephone", old.getTelephone(), updated.getTelephone(), changedBy);
        trackFieldChange(old.getId(), "adresse", old.getAdresse(), updated.getAdresse(), changedBy);
        trackFieldChange(old.getId(), "formationDemandee", old.getFormationDemandee(), updated.getFormationDemandee(), changedBy);
        
        if (old.getStatut() != updated.getStatut()) {
            InscriptionHistory history = new InscriptionHistory();
            history.setInscriptionId(old.getId());
            history.setFieldName("statut");
            history.setOldValue(old.getStatut().name());
            history.setNewValue(updated.getStatut().name());
            history.setChangedBy(changedBy);
            history.setChangeType(InscriptionHistory.ChangeType.STATUS_CHANGE);
            historyRepository.save(history);
        }
    }
    
    private void trackFieldChange(Long inscriptionId, String fieldName, String oldValue, String newValue, String changedBy) {
        if ((oldValue == null && newValue != null) || 
            (oldValue != null && !oldValue.equals(newValue))) {
            
            InscriptionHistory history = new InscriptionHistory();
            history.setInscriptionId(inscriptionId);
            history.setFieldName(fieldName);
            history.setOldValue(oldValue);
            history.setNewValue(newValue);
            history.setChangedBy(changedBy);
            history.setChangeType(InscriptionHistory.ChangeType.UPDATE);
            historyRepository.save(history);
        }
    }
    
    public List<InscriptionHistory> getHistory(Long inscriptionId) {
        return historyRepository.findByInscriptionIdOrderByChangedAtDesc(inscriptionId);
    }
}
