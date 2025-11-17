package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDateTime;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    
    @Query("SELECT m FROM ChatMessage m WHERE m.deleted = false AND (m.receiverId IS NULL OR m.receiverId = ?1 OR m.senderId = ?1) ORDER BY m.timestamp DESC")
    List<ChatMessage> findRecentMessages(String userId);
    
    @Query("SELECT m FROM ChatMessage m WHERE m.deleted = false AND m.receiverId IS NULL ORDER BY m.timestamp DESC")
    List<ChatMessage> findPublicMessages();
    
    @Query("SELECT m FROM ChatMessage m WHERE m.deleted = false AND ((m.senderId = ?1 AND m.receiverId = ?2) OR (m.senderId = ?2 AND m.receiverId = ?1)) ORDER BY m.timestamp ASC")
    List<ChatMessage> findPrivateMessages(String user1, String user2);
    
    List<ChatMessage> findByTimestampAfter(LocalDateTime timestamp);
    List<ChatMessage> findByTimestampBefore(LocalDateTime timestamp);
    List<ChatMessage> findByTimestampBetween(LocalDateTime start, LocalDateTime end);
}