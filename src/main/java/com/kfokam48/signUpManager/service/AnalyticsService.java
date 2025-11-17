package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.StatutInscription;
import com.kfokam48.signUpManager.repository.InscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalyticsService {
    
    private final InscriptionRepository inscriptionRepository;
    
    public Map<String, Object> getRealtimeStats() {
        long total = inscriptionRepository.count();
        long today = inscriptionRepository.countByDateInscriptionAfter(LocalDateTime.now().minusDays(1));
        
        Map<StatutInscription, Long> statusCounts = inscriptionRepository.findAll()
            .stream()
            .collect(Collectors.groupingBy(
                inscription -> inscription.getStatut(),
                Collectors.counting()
            ));
        
        return Map.of(
            "total", total,
            "today", today,
            "byStatus", statusCounts,
            "completionRate", calculateCompletionRate()
        );
    }
    
    public Map<String, Object> getHeatmapData() {
        // Simulation données carte thermique par région
        return Map.of(
            "inscriptions", Map.of(
                "IDF", 150,
                "PACA", 89,
                "ARA", 76,
                "HDF", 45
            ),
            "validations", Map.of(
                "IDF", 120,
                "PACA", 67,
                "ARA", 58,
                "HDF", 34
            )
        );
    }
    
    public Map<StatutInscription, Double> getCompletionRateByStep() {
        long total = inscriptionRepository.count();
        if (total == 0) return Map.of();
        
        return Map.of(
            StatutInscription.SOUMISE, 100.0,
            StatutInscription.PRE_VALIDATION, 
                (double) inscriptionRepository.countByStatut(StatutInscription.PRE_VALIDATION) / total * 100,
            StatutInscription.CONTROLE_MANUEL,
                (double) inscriptionRepository.countByStatut(StatutInscription.CONTROLE_MANUEL) / total * 100,
            StatutInscription.VALIDEE,
                (double) inscriptionRepository.countByStatut(StatutInscription.VALIDEE) / total * 100
        );
    }
    
    private double calculateCompletionRate() {
        long total = inscriptionRepository.count();
        long completed = inscriptionRepository.countByStatut(StatutInscription.VALIDEE);
        return total > 0 ? (double) completed / total * 100 : 0.0;
    }
}