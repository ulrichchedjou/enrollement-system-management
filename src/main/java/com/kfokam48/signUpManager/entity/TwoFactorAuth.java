package com.kfokam48.signUpManager.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
public class TwoFactorAuth {
    @Id
    private Long userId;
    
    @Column(nullable = false)
    private String secret;
    
    private boolean enabled = false;
    
    @ElementCollection
    private List<String> backupCodes = new ArrayList<>();
    
    @ElementCollection
    private List<String> usedBackupCodes = new ArrayList<>();
}
