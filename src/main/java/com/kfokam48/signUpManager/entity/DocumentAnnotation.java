package com.kfokam48.signUpManager.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
public class DocumentAnnotation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private Long documentId;
    
    @Column(nullable = false)
    private String agentId;
    
    @Column(nullable = false, columnDefinition = "TEXT")
    private String comment;
    
    private Integer positionX;
    private Integer positionY;
    private Integer width;
    private Integer height;
    
    @Enumerated(EnumType.STRING)
    private AnnotationType type = AnnotationType.COMMENT;
    
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
    
    public enum AnnotationType {
        COMMENT, HIGHLIGHT, QUESTION, ISSUE
    }
}
