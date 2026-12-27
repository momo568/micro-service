package org.medicarnet.veterinaire.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class VeterinaireRequest {

    @NotBlank
    private String nom;

    @NotBlank
    private String prenom;

    @NotBlank
    private String specialite;

    @NotBlank
    private String numeroOrdre;

    @NotBlank
    @Email
    private String email;

    private List<@Valid HoraireRequest> horaires;
}
