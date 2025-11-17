package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.AgentSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDate;
import java.util.List;

public interface AgentScheduleRepository extends JpaRepository<AgentSchedule, Long> {
    List<AgentSchedule> findByAgentIdAndDate(Long agentId, LocalDate date);
    List<AgentSchedule> findByAgentIdAndDateBetween(Long agentId, LocalDate start, LocalDate end);
    
    @Query("SELECT s FROM AgentSchedule s WHERE s.date = :date AND s.type = 'WORK'")
    List<AgentSchedule> findWorkingAgents(LocalDate date);
}
