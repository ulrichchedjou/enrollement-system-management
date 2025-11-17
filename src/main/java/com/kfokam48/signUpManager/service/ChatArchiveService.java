package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.ChatMessage;
import com.kfokam48.signUpManager.repository.ChatMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatArchiveService {
    
    private final ChatMessageRepository messageRepository;
    
    @Scheduled(cron = "0 0 2 * * *") // 2h du matin
    @Transactional
    public void archiveOldMessages() {
        LocalDateTime threshold = LocalDateTime.now().minusMonths(6);
        List<ChatMessage> oldMessages = messageRepository.findByTimestampBefore(threshold);
        
        if (!oldMessages.isEmpty()) {
            // Dans une vraie implémentation, déplacer vers stockage froid (S3 Glacier)
            log.info("Archivage de {} messages de plus de 6 mois", oldMessages.size());
            
            // Pour l'instant, on les marque comme supprimés
            oldMessages.forEach(msg -> msg.setDeleted(true));
            messageRepository.saveAll(oldMessages);
        }
    }
    
    public List<ChatMessage> searchArchive(String query, LocalDateTime start, LocalDateTime end) {
        // Recherche dans les archives
        // Dans une vraie implémentation, rechercher dans S3
        return messageRepository.findByTimestampBetween(start, end);
    }
}
