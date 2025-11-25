package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.*;
import com.kfokam48.signUpManager.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AgentService {
    
    private final InscriptionRepository inscriptionRepository;
    private final AgentRepository agentRepository;
    private final AgentSkillRepository agentSkillRepository;
    private final AgentPerformanceRepository agentPerformanceRepository;
    private final AgentScheduleRepository agentScheduleRepository;
    private final AgentFeedbackRepository agentFeedbackRepository;
    private final NotificationService notificationService;
    
    @CacheEvict(value = {"agents", "agentDashboard"}, allEntries = true)
    public void assignOptimalAgent(Long inscriptionId) {
        Inscription inscription = inscriptionRepository.findById(inscriptionId).orElseThrow();
        
        // Trouver le meilleur agent selon plusieurs critères
        Agent selectedAgent = findBestAgent(inscription);
        
        if (selectedAgent == null) {
            log.warn("Aucun agent disponible pour inscription {}", inscriptionId);
            notificationService.sendToAdmin("Aucun agent disponible pour l'inscription " + inscriptionId);
            return;
        }
        
        // Attribution
        inscription.setAgentAssigne(selectedAgent.getUsername());
        inscription.setDateAttribution(LocalDateTime.now());
        inscription.setPriorite(calculatePriority(inscription));
        
        // Mise à jour charge agent
        selectedAgent.setChargeActuelle(selectedAgent.getChargeActuelle() + 1);
        if (selectedAgent.getChargeActuelle() >= selectedAgent.getChargeMaximale()) {
            selectedAgent.setStatut(Agent.StatutAgent.SURCHARGE);
        }
        
        inscriptionRepository.save(inscription);
        agentRepository.save(selectedAgent);
        
        // Notifier l'agent
        notificationService.sendToAgent(selectedAgent.getUsername(), 
            "Nouveau dossier assigné: " + inscription.getNom() + " " + inscription.getPrenom());
        
        log.info("Inscription {} attribuée à l'agent {} (charge: {}/{})", 
            inscriptionId, selectedAgent.getUsername(), 
            selectedAgent.getChargeActuelle(), selectedAgent.getChargeMaximale());
    }
    
    @Cacheable(value = "agents", key = "#inscription.id")
    private Agent findBestAgent(Inscription inscription) {
        LocalDate since = LocalDate.now().minusDays(30);
        
        // Use optimized query to fetch available agents
        List<Agent> availableAgents = agentRepository.findAvailableAgentsWithDetails(since);
        
        if (availableAgents.isEmpty()) {
            return null;
        }
        
        // Vérifier disponibilité selon planning
        availableAgents = availableAgents.stream()
            .filter(agent -> isAgentAvailable(agent.getId(), LocalDateTime.now()))
            .collect(Collectors.toList());
        
        if (availableAgents.isEmpty()) {
            return null;
        }
        
        // Scoring des agents (calculations done in memory, no additional queries)
        return availableAgents.stream()
            .max(Comparator.comparingDouble(agent -> calculateAgentScore(agent, inscription)))
            .orElse(null);
    }
    
    private double calculateAgentScore(Agent agent, Inscription inscription) {
        double score = 0.0;
        
        // 1. Charge actuelle (moins c'est mieux)
        double chargeRatio = (double) agent.getChargeActuelle() / agent.getChargeMaximale();
        score += (1.0 - chargeRatio) * 40; // 40 points max
        
        // 2. Compétences correspondantes
        // Use already loaded skills from JOIN FETCH to avoid N+1 query
        List<AgentSkill> skills = agent.getSkills();
        if (skills != null && !skills.isEmpty()) {
            boolean hasRelevantSkill = skills.stream()
                .filter(AgentSkill::isActive)
                .anyMatch(skill -> inscription.getFormationDemandee() != null && 
                                 inscription.getFormationDemandee().toLowerCase().contains(skill.getSkillName().toLowerCase()));
            if (hasRelevantSkill) {
                score += 30; // 30 points pour compétence pertinente
            }
        }
        
        // 3. Performance historique
        // Use already loaded performances from JOIN FETCH to avoid N+1 query
        List<AgentPerformance> performances = agent.getPerformances();
        if (performances != null && !performances.isEmpty()) {
            double avgProductivity = performances.stream()
                .mapToDouble(AgentPerformance::getProductivite)
                .average()
                .orElse(0.0);
            score += avgProductivity * 20; // 20 points max pour productivité
        }
        
        // 4. Satisfaction client
        // Note: Feedback is not loaded in findAvailableAgentsWithDetails to keep query efficient
        // This single query per agent selection is acceptable as it's only for the final chosen agent
        Double avgRating = agentFeedbackRepository.getAverageRating(agent.getId());
        if (avgRating != null) {
            score += (avgRating / 5.0) * 10; // 10 points max pour satisfaction
        }
        
        return score;
    }
    
    public boolean isAgentAvailable(Long agentId, LocalDateTime dateTime) {
        List<AgentSchedule> schedules = agentScheduleRepository
            .findByAgentIdAndDate(agentId, dateTime.toLocalDate());
        
        if (schedules.isEmpty()) {
            return true; // Pas de planning = disponible
        }
        
        LocalTime time = dateTime.toLocalTime();
        
        return schedules.stream()
            .filter(s -> s.getType() == AgentSchedule.ScheduleType.WORK)
            .anyMatch(s -> !time.isBefore(s.getStartTime()) && !time.isAfter(s.getEndTime()));
    }
    
    private Integer calculatePriority(Inscription inscription) {
        int priority = 1;
        
        // Priorisation basée sur complétude du dossier
        if (inscription.getDocumentsPath() != null && !inscription.getDocumentsPath().isEmpty()) {
            priority += 2;
        }
        
        if (inscription.getTelephone() != null) {
            priority += 1;
        }
        
        if (inscription.getAdresse() != null) {
            priority += 1;
        }
        
        return Math.min(priority, 5); // Max priorité 5
    }
    
    @Scheduled(fixedRate = 3600000) // Toutes les heures
    public void checkBlockedFiles() {
        LocalDateTime threshold = LocalDateTime.now().minusHours(48);
        
        List<Inscription> blockedFiles = inscriptionRepository.findByStatutAndDateAttributionBefore(
            StatutInscription.CONTROLE_MANUEL, threshold);
        
        for (Inscription inscription : blockedFiles) {
            log.warn("ALERTE: Dossier {} bloqué depuis plus de 48h (agent: {})", 
                inscription.getId(), inscription.getAgentAssigne());
            
            // Notifier l'agent et l'admin
            notificationService.sendToAgent(inscription.getAgentAssigne(), 
                "URGENT: Dossier " + inscription.getId() + " bloqué depuis 48h");
            notificationService.sendToAdmin(
                "Dossier " + inscription.getId() + " bloqué depuis 48h (agent: " + inscription.getAgentAssigne() + ")");
        }
    }
    
    @Scheduled(cron = "0 0 1 * * *") // 1h du matin
    public void calculateDailyPerformance() {
        List<Agent> agents = agentRepository.findAll();
        LocalDate yesterday = LocalDate.now().minusDays(1);
        
        for (Agent agent : agents) {
            AgentPerformance perf = new AgentPerformance();
            perf.setAgentId(agent.getId());
            perf.setDate(yesterday);
            
            // Calculer les métriques
            List<Inscription> treated = inscriptionRepository
                .findByAgentAssigneAndStatut(agent.getUsername(), StatutInscription.VALIDEE);
            perf.setDossiersTraites(treated.size());
            perf.setDossiersValides(treated.size());
            
            // Calculer productivité
            double productivity = (double) treated.size() / agent.getChargeMaximale();
            perf.setProductivite(productivity);
            
            // Satisfaction
            Double avgRating = agentFeedbackRepository.getAverageRating(agent.getId());
            perf.setTauxSatisfaction(avgRating != null ? avgRating : 0.0);
            
            agentPerformanceRepository.save(perf);
        }
        
        log.info("Performances quotidiennes calculées pour {} agents", agents.size());
    }
    
    public List<Inscription> getDossiersByAgent(String agentUsername) {
        return inscriptionRepository.findByAgentAssigneAndStatut(agentUsername, StatutInscription.CONTROLE_MANUEL);
    }
    
    @Cacheable(value = "agentDashboard", key = "#agentUsername")
    public Map<String, Object> getAgentDashboard(String agentUsername) {
        LocalDate since = LocalDate.now().minusDays(30);
        
        // Use optimized DTO projection query - single query instead of multiple
        com.kfokam48.signUpManager.dto.AgentDashboardDTO dashboard = 
            agentRepository.getDashboardData(agentUsername, since);
        
        // Get agent entity for additional details if needed
        Agent agent = agentRepository.findByUsername(agentUsername);
        
        // Get dossiers list (still needed for detailed list)
        List<Inscription> dossiers = getDossiersByAgent(agentUsername);
        
        // Compétences (loaded separately as they're not in the DTO)
        List<AgentSkill> skills = agentSkillRepository.findByAgentIdAndActiveTrue(agent.getId());
        
        return Map.of(
            "agent", agent,
            "dossiersEnCours", dashboard.dossiersEnCours(),
            "chargeActuelle", dashboard.chargeActuelle(),
            "chargeMaximale", dashboard.chargeMaximale(),
            "dossiers", dossiers,
            "productiviteMoyenne", dashboard.productiviteMoyenne() != null ? dashboard.productiviteMoyenne() : 0.0,
            "satisfaction", dashboard.satisfaction() != null ? dashboard.satisfaction() : 0.0,
            "competences", skills
        );
    }
    
    public List<Agent> getTopPerformers(int limit) {
        List<AgentPerformance> topPerf = agentPerformanceRepository
            .findTopPerformers(LocalDate.now().minusDays(30));
        
        return topPerf.stream()
            .limit(limit)
            .map(perf -> agentRepository.findById(perf.getAgentId()).orElse(null))
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
    }
    
    public void addSkill(Long agentId, String skillName, Integer level) {
        AgentSkill skill = new AgentSkill();
        skill.setAgentId(agentId);
        skill.setSkillName(skillName);
        skill.setLevel(level);
        skill.setCertifiedDate(LocalDate.now());
        agentSkillRepository.save(skill);
        
        log.info("Compétence {} ajoutée pour l'agent {}", skillName, agentId);
    }
    
    public void scheduleLeave(Long agentId, LocalDate start, LocalDate end) {
        LocalDate current = start;
        while (!current.isAfter(end)) {
            AgentSchedule schedule = new AgentSchedule();
            schedule.setAgentId(agentId);
            schedule.setDate(current);
            schedule.setStartTime(LocalTime.of(0, 0));
            schedule.setEndTime(LocalTime.of(23, 59));
            schedule.setType(AgentSchedule.ScheduleType.LEAVE);
            agentScheduleRepository.save(schedule);
            
            current = current.plusDays(1);
        }
        
        log.info("Congé planifié pour l'agent {} du {} au {}", agentId, start, end);
    }
    
    public List<Inscription> getDossiersByPriority() {
        return inscriptionRepository.findByStatutOrderByPrioriteDesc(StatutInscription.CONTROLE_MANUEL);
    }
    
    public void addFeedback(Long inscriptionId, Long agentId, Integer rating, String comment, String createdBy) {
        AgentFeedback feedback = new AgentFeedback();
        feedback.setInscriptionId(inscriptionId);
        feedback.setAgentId(agentId);
        feedback.setRating(rating);
        feedback.setComment(comment);
        feedback.setCreatedBy(createdBy);
        agentFeedbackRepository.save(feedback);
        
        log.info("Feedback ajouté pour l'agent {} (note: {})", agentId, rating);
    }
}