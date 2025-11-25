package com.kfokam48.signUpManager.dto;

/**
 * DTO for optimized agent dashboard queries.
 * Uses projection to load only required fields in a single query.
 */
public record AgentDashboardDTO(
    Long agentId,
    String username,
    String nom,
    String prenom,
    Integer chargeActuelle,
    Integer chargeMaximale,
    Long dossiersEnCours,
    Double productiviteMoyenne,
    Double satisfaction
) {}
