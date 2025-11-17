package com.kfokam48.signUpManager.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@Slf4j
public class NotificationService {
    
    private final Map<String, CopyOnWriteArrayList<Notification>> userNotifications = new ConcurrentHashMap<>();
    
    public void sendToUser(String userId, String message, NotificationType type) {
        Notification notification = new Notification(message, type, LocalDateTime.now());
        userNotifications.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>()).add(notification);
        log.info("Notification {} envoyée à l'utilisateur {}: {}", type, userId, message);
    }
    
    public void sendToAgent(String agentId, String message) {
        sendToUser(agentId, message, NotificationType.AGENT_TASK);
    }
    
    public void sendToAdmin(String message) {
        sendToUser("ADMIN", message, NotificationType.SYSTEM_ALERT);
    }
    
    public void broadcastToAllAgents(String message) {
        // Simulation broadcast - remplacer par WebSocket
        log.info("Broadcast à tous les agents: {}", message);
    }
    
    public void notifyWorkflowChange(Long inscriptionId, String oldStatus, String newStatus, String userType) {
        String message = switch (userType) {
            case "USER" -> String.format("Votre dossier #%d est passé de %s à %s", inscriptionId, oldStatus, newStatus);
            case "AGENT" -> String.format("Dossier #%d assigné - Statut: %s", inscriptionId, newStatus);
            case "ADMIN" -> String.format("Workflow: Dossier #%d %s → %s", inscriptionId, oldStatus, newStatus);
            default -> "";
        };
        
        NotificationType type = switch (userType) {
            case "USER" -> NotificationType.STATUS_UPDATE;
            case "AGENT" -> NotificationType.AGENT_TASK;
            case "ADMIN" -> NotificationType.SYSTEM_INFO;
            default -> NotificationType.GENERAL;
        };
        
        sendToUser(userType + "_" + inscriptionId, message, type);
    }
    
    public CopyOnWriteArrayList<Notification> getUserNotifications(String userId) {
        return userNotifications.getOrDefault(userId, new CopyOnWriteArrayList<>());
    }
    
    public record Notification(String message, NotificationType type, LocalDateTime timestamp) {}
    
    public enum NotificationType {
        STATUS_UPDATE, AGENT_TASK, SYSTEM_ALERT, SYSTEM_INFO, DOCUMENT_REQUIRED, GENERAL
    }
}