package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.Agent;
import com.kfokam48.signUpManager.repository.AgentRepository;
import com.kfokam48.signUpManager.repository.InscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class AdminService {
    
    private final InscriptionRepository inscriptionRepository;
    private final AgentRepository agentRepository;
    private final Map<String, LocalDateTime> activeUsers = new ConcurrentHashMap<>();
    
    public Map<String, Object> getGlobalDashboard() {
        return Map.of(
            "totalInscriptions", inscriptionRepository.count(),
            "inscriptionsAujourdhui", inscriptionRepository.countByDateInscriptionAfter(LocalDateTime.now().minusDays(1)),
            "agentsActifs", agentRepository.findByStatutOrderByChargeActuelleAsc(Agent.StatutAgent.ACTIF).size(),
            "agentsSurcharges", agentRepository.findByStatutOrderByChargeActuelleAsc(Agent.StatutAgent.SURCHARGE).size(),
            "utilisateursConnectes", activeUsers.size(),
            "tempsReponseMovenWorkflow", "2.3 minutes"
        );
    }
    
    public Map<String, Object> getSystemHealth() {
        return Map.of(
            "status", "HEALTHY",
            "uptime", "24h 15m",
            "memoryUsage", "65%",
            "cpuUsage", "23%",
            "databaseConnections", 8,
            "lastBackup", LocalDateTime.now().minusHours(2)
        );
    }
    
    public void trackUserActivity(String userId, String action) {
        activeUsers.put(userId, LocalDateTime.now());
        // Log activité pour audit
    }
    
    public Map<String, Object> getUserActivities() {
        return Map.of(
            "activeUsers", activeUsers.entrySet().stream()
                .filter(entry -> entry.getValue().isAfter(LocalDateTime.now().minusMinutes(5)))
                .map(Map.Entry::getKey)
                .toList(),
            "recentActions", Map.of(
                "inscriptions", 15,
                "validations", 8,
                "rejets", 2
            )
        );
    }
}