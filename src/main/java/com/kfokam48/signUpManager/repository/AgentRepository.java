package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.Agent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface AgentRepository extends JpaRepository<Agent, Long> {
    List<Agent> findByStatutOrderByChargeActuelleAsc(Agent.StatutAgent statut);
    
    @Query("SELECT a FROM Agent a WHERE a.statut = 'ACTIF' AND a.chargeActuelle < a.chargeMaximale ORDER BY a.chargeActuelle ASC")
    List<Agent> findAvailableAgents();
    
    Agent findByUsername(String username);
}