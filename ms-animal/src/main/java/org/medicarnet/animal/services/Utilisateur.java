package org.medicarnet.animal.services;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.medicarnet.animal.entities.Animal;
import org.medicarnet.animal.exceptions.AccesRefuseException;
import org.medicarnet.animal.exceptions.DonneesInvalidesException;

import java.util.Set;

/**
 * Utilisateur transmis par la Gateway (X-User-Id, X-User-Role, X-Veterinaire-Id), qui a deja verifie le JWT.
 * Sans role : appel interne d'un autre microservice (Feign), autorise.
 */
@Getter
@AllArgsConstructor
public class Utilisateur {

    /** Numero du compte (ms-proprietaire) */
    private Long id;
    private String role;
    /** Numero de la fiche du docteur (ms-veterinaire), vide si ce n'est pas un docteur */
    private Long veterinaireId;

    public boolean estInterne() {
        return role == null || role.isBlank();
    }

    public boolean estProprietaire() {
        return "PROPRIETAIRE".equals(role);
    }

    public void exigerRole(String... roles) {
        if (!estInterne() && !Set.of(roles).contains(role)) {
            throw new AccesRefuseException("Votre role ne permet pas cette action");
        }
    }

    /** Un proprietaire n'accede qu'a ses propres animaux. */
    public void exigerAccesA(Animal animal) {
        if (estProprietaire() && !animal.getProprietaireId().equals(id)) {
            throw new AccesRefuseException("Cet animal appartient a un autre proprietaire");
        }
    }

    // ------------------------------------------------------------
    // L'HISTOIRE : Karim (docteur 2) signe un vaccin.
    //   Cas 1 : il n'ecrit pas de numero       -> on prend celui de son badge : 2
    //   Cas 2 : il ecrit 2, son numero         -> 2
    //   Cas 3 : il ecrit 1, celui d'Amira      -> non, erreur 403
    //   Cas 4 : son compte n'a pas de fiche    -> non, erreur 403
    //   Cas 5 : appel interne (sans badge)     -> on prend le numero ecrit
    // ------------------------------------------------------------
    /** Renvoie le numero du docteur qui signe. Pour un docteur connecte, c'est toujours le sien. */
    public Long numeroVeterinaire(Long numeroEcrit) {
        if (estInterne()) {
            if (numeroEcrit == null) {
                throw new DonneesInvalidesException("veterinaireId est obligatoire");
            }
            return numeroEcrit;
        }
        if (veterinaireId == null) {
            throw new AccesRefuseException("Ce compte n'est relie a aucune fiche veterinaire");
        }
        if (numeroEcrit != null && !numeroEcrit.equals(veterinaireId)) {
            throw new AccesRefuseException("Vous ne pouvez pas signer avec le numero d'un autre veterinaire");
        }
        return veterinaireId;
    }
}
