package com.kfokam48.signUpManager.controller;

import com.kfokam48.signUpManager.dto.CreateAgentRequest;
import com.kfokam48.signUpManager.entity.User;
import com.kfokam48.signUpManager.repository.ChatMessageRepository;
import com.kfokam48.signUpManager.repository.ChatUserRepository;
import com.kfokam48.signUpManager.service.AdminService;
import com.kfokam48.signUpManager.service.ChatService;
import com.kfokam48.signUpManager.service.NotificationService;
import com.kfokam48.signUpManager.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    
    private final AdminService adminService;
    private final NotificationService notificationService;
    private final ChatService chatService;
    private final ChatUserRepository chatUserRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final UserService userService;
    
    @GetMapping("/dashboard")
    public ResponseEntity<Object> getGlobalDashboard() {
        return ResponseEntity.ok(adminService.getGlobalDashboard());
    }
    
    @GetMapping("/system/health")
    public ResponseEntity<Object> getSystemHealth() {
        return ResponseEntity.ok(adminService.getSystemHealth());
    }
    
    @GetMapping("/users/activities")
    public ResponseEntity<Object> getUserActivities() {
        return ResponseEntity.ok(adminService.getUserActivities());
    }
    
    @PostMapping("/notifications/broadcast")
    public ResponseEntity<Object> broadcastNotification(@RequestBody Map<String, String> request) {
        String message = request.get("message");
        String target = request.get("target"); // "agents", "users", "all"
        
        switch (target) {
            case "agents" -> notificationService.broadcastToAllAgents(message);
            case "admin" -> notificationService.sendToAdmin(message);
            default -> notificationService.sendToAdmin("Broadcast: " + message);
        }
        
        return ResponseEntity.ok(Map.of("success", true, "message", "Notification diffusée"));
    }
    
    @GetMapping("/notifications")
    public ResponseEntity<Object> getAdminNotifications() {
        return ResponseEntity.ok(notificationService.getUserNotifications("ADMIN"));
    }
    
    @GetMapping("/chat/users")
    public ResponseEntity<Object> getChatUsers() {
        return ResponseEntity.ok(Map.of(
            "online", chatService.getOnlineUsers(),
            "blocked", chatUserRepository.findByBlockedTrue()
        ));
    }
    
    @GetMapping("/chat/messages/recent")
    public ResponseEntity<Object> getRecentChatMessages() {
        return ResponseEntity.ok(chatMessageRepository.findByTimestampAfter(
            LocalDateTime.now().minusHours(24)));
    }
    
    @PostMapping("/agents")
    public ResponseEntity<Object> createAgent(@Valid @RequestBody CreateAgentRequest request) {
        try {
            User agent = userService.createAgent(request.getEmail(), request.getPassword(), 
                                               request.getNom(), request.getPrenom());
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Agent créé avec succès",
                "agent", Map.of(
                    "id", agent.getId(),
                    "email", agent.getEmail(),
                    "role", agent.getRole()
                )
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
    
    @GetMapping("/agents")
    public ResponseEntity<Object> getAllAgents() {
        return ResponseEntity.ok(userService.getAllAgents());
    }
}