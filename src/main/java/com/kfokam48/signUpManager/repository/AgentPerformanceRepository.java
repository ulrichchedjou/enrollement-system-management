package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.AgentPerformance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDate;
import java.util.List;

public interface AgentPerformanceRepository extends JpaRepository<AgentPerformance, Long> {
    List<AgentPerformance> findByAgentId(Long agentId);
    List<AgentPerformance> findByAgentIdAndDateBetween(Long agentId, LocalDate start, LocalDate end);
    
    @Query("SELECT ap FROM AgentPerformance ap WHERE ap.date >= :startDate ORDER BY ap.productivite DESC")
    List<AgentPerformance> findTopPerformers(LocalDate startDate);
}
