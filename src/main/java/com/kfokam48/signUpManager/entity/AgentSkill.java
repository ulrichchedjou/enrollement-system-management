package com.kfokam48.signUpManager.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Entity
@Data
public class AgentSkill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private Long agentId;
    
    @Column(nullable = false)
    private String skillName;
    
    private Integer level = 1; // 1-5
    
    private LocalDate certifiedDate;
    
    private String certificationAuthority;
    
    private boolean active = true;
}
