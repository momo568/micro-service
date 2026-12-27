package org.medicarnet.veterinaire.web;

import org.medicarnet.veterinaire.exceptions.AccesRefuseException;
import org.springframework.stereotype.Component;

/**
 * Regle metier : un veterinaire gere seulement SES horaires et SES absences.
 * La secretaire et l'administrateur peuvent gerer ceux de tous les veterinaires.
 * Les en-tetes sont ajoutes par la Gateway, a partir du JWT verifie.
 */
@Component
public class ControleAcces {

    public static final String EN_TETE_ROLE = "X-User-Role";
    /** Identifiant de la fiche dans ms-veterinaire (different de X-User-Id, qui est l'identifiant du compte) */
    public static final String EN_TETE_VETERINAIRE = "X-Veterinaire-Id";

    public void verifierGestionPlanning(String role, String idVeterinaireConnecte, Long idVeterinaireCible) {
        // Pas de role : appel interne entre services, qui ne passe pas par la Gateway
        if (role == null || role.equals("ADMIN") || role.equals("SECRETAIRE")) return;

        if (!role.equals("VETERINAIRE")) {
            throw new AccesRefuseException("Acces refuse : planning reserve au personnel de la clinique");
        }
        if (idVeterinaireConnecte == null || idVeterinaireConnecte.isBlank()) {
            throw new AccesRefuseException("Acces refuse : ce compte n'est relie a aucune fiche veterinaire");
        }
        if (!idVeterinaireConnecte.equals(String.valueOf(idVeterinaireCible))) {
            throw new AccesRefuseException("Acces refuse : vous ne pouvez gerer que votre propre planning");
        }
    }
}
