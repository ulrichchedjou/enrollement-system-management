package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.AgentFeedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface AgentFeedbackRepository extends JpaRepository<AgentFeedback, Long> {
    List<AgentFeedback> findByAgentId(Long agentId);
    List<AgentFeedback> findByInscriptionId(Long inscriptionId);
    
    @Query("SELECT AVG(f.rating) FROM AgentFeedback f WHERE f.agentId = :agentId")
    Double getAverageRating(Long agentId);
}
