package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.ChatMessage;
import com.kfokam48.signUpManager.entity.ChatUser;
import com.kfokam48.signUpManager.entity.User;
import com.kfokam48.signUpManager.repository.ChatMessageRepository;
import com.kfokam48.signUpManager.repository.ChatUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {
    
    private final ChatMessageRepository messageRepository;
    private final ChatUserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ChatModerationService moderationService;
    
    public ChatMessage sendMessage(String senderId, String receiverId, String content) {
        ChatUser sender = userRepository.findById(senderId).orElseThrow();
        
        if (sender.getBlocked()) {
            throw new RuntimeException("Utilisateur bloqué");
        }
        
        // Modération automatique
        ChatModerationService.ModerationResult moderation = moderationService.moderateMessage(content, senderId);
        if (moderation.isBlocked()) {
            log.warn("Message bloqué de {}: {}", senderId, moderation.getReason());
            throw new RuntimeException("Message bloqué: " + moderation.getReason());
        }
        
        ChatMessage message = new ChatMessage();
        message.setSenderId(senderId);
        message.setSenderName(sender.getUsername());
        message.setReceiverId(receiverId);
        message.setContent(content);
        
        message = messageRepository.save(message);
        
        // Diffusion WebSocket
        if (receiverId == null) {
            messagingTemplate.convertAndSend("/topic/public", message);
        } else {
            messagingTemplate.convertAndSendToUser(receiverId, "/queue/private", message);
        }
        
        log.info("Message envoyé de {} vers {}", senderId, receiverId != null ? receiverId : "PUBLIC");
        return message;
    }
    
    public void joinChat(String userId, String username, User.Role role) {
        ChatUser user = userRepository.findById(userId).orElse(new ChatUser());
        user.setUserId(userId);
        user.setUsername(username);
        user.setRole(role);
        user.setOnline(true);
        user.setLastSeen(LocalDateTime.now());
        
        userRepository.save(user);
        
        // Notification de connexion
        ChatMessage joinMessage = new ChatMessage();
        joinMessage.setSenderId("SYSTEM");
        joinMessage.setSenderName("Système");
        joinMessage.setContent(username + " a rejoint le chat");
        joinMessage.setType(ChatMessage.MessageType.JOIN);
        
        messageRepository.save(joinMessage);
        messagingTemplate.convertAndSend("/topic/public", joinMessage);
    }
    
    public void leaveChat(String userId) {
        ChatUser user = userRepository.findById(userId).orElse(null);
        if (user != null) {
            user.setOnline(false);
            user.setLastSeen(LocalDateTime.now());
            userRepository.save(user);
            
            // Notification de déconnexion
            ChatMessage leaveMessage = new ChatMessage();
            leaveMessage.setSenderId("SYSTEM");
            leaveMessage.setSenderName("Système");
            leaveMessage.setContent(user.getUsername() + " a quitté le chat");
            leaveMessage.setType(ChatMessage.MessageType.LEAVE);
            
            messageRepository.save(leaveMessage);
            messagingTemplate.convertAndSend("/topic/public", leaveMessage);
        }
    }
    
    public List<ChatMessage> getPublicMessages() {
        return messageRepository.findPublicMessages();
    }
    
    public List<ChatMessage> getPrivateMessages(String user1, String user2) {
        return messageRepository.findPrivateMessages(user1, user2);
    }
    
    public List<ChatUser> getOnlineUsers() {
        return userRepository.findByOnlineTrue();
    }
    
    // Fonctions Admin
    public void blockUser(String userId, String adminId) {
        ChatUser user = userRepository.findById(userId).orElseThrow();
        user.setBlocked(true);
        user.setBlockedBy(adminId);
        userRepository.save(user);
        
        // Notification système
        messagingTemplate.convertAndSend("/topic/admin", 
            "Utilisateur " + user.getUsername() + " bloqué par admin");
        
        log.warn("Utilisateur {} bloqué par admin {}", userId, adminId);
    }
    
    public void unblockUser(String userId, String adminId) {
        ChatUser user = userRepository.findById(userId).orElseThrow();
        user.setBlocked(false);
        user.setBlockedBy(null);
        userRepository.save(user);
        
        log.info("Utilisateur {} débloqué par admin {}", userId, adminId);
    }
    
    public void deleteMessage(Long messageId, String adminId) {
        ChatMessage message = messageRepository.findById(messageId).orElseThrow();
        message.setDeleted(true);
        message.setDeletedBy(adminId);
        messageRepository.save(message);
        
        // Notification de suppression
        messagingTemplate.convertAndSend("/topic/public", 
            Map.of("type", "MESSAGE_DELETED", "messageId", messageId));
        
        log.warn("Message {} supprimé par admin {}", messageId, adminId);
    }
}