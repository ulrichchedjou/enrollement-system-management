package com.kfokam48.signUpManager.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChangePasswordRequest {
    @NotBlank(message = "L'ancien mot de passe est obligatoire")
    private String oldPassword;
    
    @NotBlank(message = "Le nouveau mot de passe est obligatoire")
    private String newPassword;
    
    @NotBlank(message = "La confirmation est obligatoire")
    private String confirmPassword;
}
