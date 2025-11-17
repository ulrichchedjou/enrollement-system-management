package com.kfokam48.signUpManager.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

@Service
@Slf4j
public class ChatModerationService {
    
    private final List<String> bannedWords = Arrays.asList(
        "spam", "scam", "hack", "insulte", "violence"
    );
    
    private final Pattern urlPattern = Pattern.compile(
        "https?://[\\w\\-]+(\\.[\\w\\-]+)+[/#?]?.*$"
    );
    
    public ModerationResult moderateMessage(String content, String senderId) {
        ModerationResult result = new ModerationResult();
        
        // 1. Détection de mots interdits
        String lowerContent = content.toLowerCase();
        for (String word : bannedWords) {
            if (lowerContent.contains(word)) {
                result.setBlocked(true);
                result.setReason("Contient un mot interdit: " + word);
                log.warn("Message bloqué de {}: mot interdit détecté", senderId);
                return result;
            }
        }
        
        // 2. Détection de spam (messages répétitifs)
        if (content.length() > 500) {
            result.setWarning(true);
            result.setReason("Message très long");
        }
        
        // 3. Détection de liens suspects
        if (urlPattern.matcher(content).find()) {
            result.setWarning(true);
            result.setReason("Contient un lien");
            log.info("Message avec lien de {}", senderId);
        }
        
        // 4. Détection de CAPS LOCK excessif
        long upperCount = content.chars().filter(Character::isUpperCase).count();
        if (content.length() > 10 && upperCount > content.length() * 0.7) {
            result.setWarning(true);
            result.setReason("Trop de majuscules");
        }
        
        return result;
    }
    
    public static class ModerationResult {
        private boolean blocked = false;
        private boolean warning = false;
        private String reason = "";
        
        public boolean isBlocked() { return blocked; }
        public void setBlocked(boolean blocked) { this.blocked = blocked; }
        
        public boolean isWarning() { return warning; }
        public void setWarning(boolean warning) { this.warning = warning; }
        
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}
