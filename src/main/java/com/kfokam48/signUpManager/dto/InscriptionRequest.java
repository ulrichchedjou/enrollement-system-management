package com.kfokam48.signUpManager.dto;

import lombok.Data;

@Data
public class InscriptionRequest {
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private String dateNaissance;
    private String adresse;
    private String etablissementOrigine;
    private String formationDemandee;
    private String motDePasse;
}