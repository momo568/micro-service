package org.medicarnet.veterinaire.web;  // le dossier où se trouve cette classe

import org.medicarnet.veterinaire.exceptions.AccesRefuseException;  // erreur 403
import org.springframework.stereotype.Component;  // classe créée par Spring

// ------------------------------------------------------------
// RÔLE  : vérifier qui a le droit de changer un planning.
// IMAGE : le vigile à l'entrée.
// EXEMPLE: Amira change son planning -> oui. Le planning de Karim -> non (403).
// ------------------------------------------------------------
/**
 * Regle metier : un veterinaire gere seulement SES horaires et SES absences.
 * La secretaire et l'administrateur peuvent gerer ceux de tous les veterinaires.
 * Les en-tetes sont ajoutes par la Gateway, a partir du JWT verifie.
 */
@Component  // Spring crée cet objet et le garde prêt
public class ControleAcces {  // le vigile du planning

    public static final String EN_TETE_ROLE = "X-User-Role";  // nom de l'en-tête qui contient le rôle
    /** Identifiant de la fiche dans ms-veterinaire (different de X-User-Id, qui est l'identifiant du compte) */
    public static final String EN_TETE_VETERINAIRE = "X-Veterinaire-Id";  // nom de l'en-tête avec le numéro de fiche

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : quelqu'un veut changer le planning d'Amira (docteur 1).
    //   Cas 1 : l'admin ou Ines la secrétaire  -> oui
    //   Cas 2 : Sami, le propriétaire          -> non, erreur 403
    //   Cas 3 : Karim (docteur 2)              -> non, erreur 403
    //   Cas 4 : Amira (docteur 1)              -> oui, c'est SON planning
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // a-t-il le droit de changer CE planning ?
    public void verifierGestionPlanning(String role, String idVeterinaireConnecte, Long idVeterinaireCible) {
        // Pas de role : appel interne entre services, qui ne passe pas par la Gateway
        // SI admin ou secrétaire : c'est bon, on s'arrête ici
        if (role == null || role.equals("ADMIN") || role.equals("SECRETAIRE")) return;

        if (!role.equals("VETERINAIRE")) {  // SI ce n'est pas un docteur (ex : Sami)...
            throw new AccesRefuseException("Acces refuse : planning reserve au personnel de la clinique");  // ...ALORS erreur 403
        }
        if (idVeterinaireConnecte == null || idVeterinaireConnecte.isBlank()) {  // SI ce compte n'a pas de fiche de docteur...
            throw new AccesRefuseException("Acces refuse : ce compte n'est relie a aucune fiche veterinaire");  // ...ALORS erreur 403
        }
        if (!idVeterinaireConnecte.equals(String.valueOf(idVeterinaireCible))) {  // SI c'est le planning d'un AUTRE docteur...
            throw new AccesRefuseException("Acces refuse : vous ne pouvez gerer que votre propre planning");  // ...ALORS erreur 403
        }
    }
}
