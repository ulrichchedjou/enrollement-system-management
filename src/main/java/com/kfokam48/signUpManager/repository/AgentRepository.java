package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.dto.AgentDashboardDTO;
import com.kfokam48.signUpManager.entity.Agent;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface AgentRepository extends JpaRepository<Agent, Long> {
    List<Agent> findByStatutOrderByChargeActuelleAsc(Agent.StatutAgent statut);
    
    @Query("SELECT a FROM Agent a WHERE a.statut = 'ACTIF' AND a.chargeActuelle < a.chargeMaximale ORDER BY a.chargeActuelle ASC")
    List<Agent> findAvailableAgents();
    
    /**
     * Optimized query to fetch available agents with their skills and performances.
     * Uses JOIN FETCH to eliminate N+1 query problem by loading associations in a single query.
     * Filters performances by date to load only recent data.
     * 
     * @param since Date threshold for performance data filtering
     * @return List of available agents with eagerly loaded skills and performances
     */
    @Query("""
        SELECT DISTINCT a FROM Agent a
        LEFT JOIN FETCH a.skills s
        LEFT JOIN FETCH a.performances p
        WHERE a.statut = 'ACTIF'
        AND a.chargeActuelle < a.chargeMaximale
        AND (p.date IS NULL OR p.date >= :since)
        ORDER BY a.chargeActuelle ASC
        """)
    List<Agent> findAvailableAgentsWithDetails(@Param("since") LocalDate since);
    
    /**
     * Find agent by username with eagerly loaded skills and performances.
     * Uses @EntityGraph to fetch associations in a single query, avoiding N+1 problem.
     * 
     * @param username Agent username
     * @return Agent entity with skills and performances loaded
     */
    @EntityGraph(attributePaths = {"skills", "performances"})
    Agent findByUsername(String username);
    
    /**
     * DTO projection query for agent dashboard.
     * Loads only required fields in a single optimized query.
     * Aggregates data from multiple tables without loading full entities.
     * 
     * @param username Agent username
     * @param since Date threshold for performance calculations
     * @return Dashboard data as DTO
     */
    @Query("""
        SELECT new com.kfokam48.signUpManager.dto.AgentDashboardDTO(
            a.id, a.username, a.nom, a.prenom,
            a.chargeActuelle, a.chargeMaximale,
            COUNT(DISTINCT i.id),
            AVG(p.productivite),
            AVG(f.rating)
        )
        FROM Agent a
        LEFT JOIN Inscription i ON i.agentAssigne = a.username AND i.statut = 'CONTROLE_MANUEL'
        LEFT JOIN AgentPerformance p ON p.agentId = a.id AND p.date >= :since
        LEFT JOIN AgentFeedback f ON f.agentId = a.id
        WHERE a.username = :username
        GROUP BY a.id, a.username, a.nom, a.prenom, a.chargeActuelle, a.chargeMaximale
        """)
    AgentDashboardDTO getDashboardData(
        @Param("username") String username,
        @Param("since") LocalDate since
    );
}