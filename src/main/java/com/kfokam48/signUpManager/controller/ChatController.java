package com.kfokam48.signUpManager.controller;

import com.kfokam48.signUpManager.entity.ChatMessage;
import com.kfokam48.signUpManager.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class ChatController {
    
    private final ChatService chatService;
    
    @MessageMapping("/chat.sendMessage")
    @SendTo("/topic/public")
    public ChatMessage sendMessage(@Payload Map<String, String> chatMessage) {
        return chatService.sendMessage(
            chatMessage.get("senderId"),
            chatMessage.get("receiverId"),
            chatMessage.get("content")
        );
    }
    
    @MessageMapping("/chat.addUser")
    @SendTo("/topic/public")
    public ChatMessage addUser(@Payload Map<String, String> chatMessage) {
        chatService.joinChat(
            chatMessage.get("senderId"),
            chatMessage.get("senderName"),
            com.kfokam48.signUpManager.entity.User.Role.valueOf(chatMessage.get("role"))
        );
        return new ChatMessage(); // Message de confirmation
    }
    
    @GetMapping("/api/chat/messages/public")
    public ResponseEntity<Object> getPublicMessages() {
        return ResponseEntity.ok(chatService.getPublicMessages());
    }
    
    @GetMapping("/api/chat/messages/private")
    public ResponseEntity<Object> getPrivateMessages(
            @RequestParam String user1, 
            @RequestParam String user2) {
        return ResponseEntity.ok(chatService.getPrivateMessages(user1, user2));
    }
    
    @GetMapping("/api/chat/users/online")
    public ResponseEntity<Object> getOnlineUsers() {
        return ResponseEntity.ok(chatService.getOnlineUsers());
    }
    
    // Fonctions Admin
    @PostMapping("/api/chat/admin/block/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> blockUser(@PathVariable String userId, @RequestParam String adminId) {
        chatService.blockUser(userId, adminId);
        return ResponseEntity.ok(Map.of("success", true, "message", "Utilisateur bloqué"));
    }
    
    @PostMapping("/api/chat/admin/unblock/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> unblockUser(@PathVariable String userId, @RequestParam String adminId) {
        chatService.unblockUser(userId, adminId);
        return ResponseEntity.ok(Map.of("success", true, "message", "Utilisateur débloqué"));
    }
    
    @DeleteMapping("/api/chat/admin/message/{messageId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> deleteMessage(@PathVariable Long messageId, @RequestParam String adminId) {
        chatService.deleteMessage(messageId, adminId);
        return ResponseEntity.ok(Map.of("success", true, "message", "Message supprimé"));
    }
}