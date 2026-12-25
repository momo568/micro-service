package org.medicarnet.veterinaire.web;  // le dossier où se trouve cette classe

import org.junit.jupiter.api.Test;  // indique une méthode de test
import org.medicarnet.veterinaire.exceptions.AccesRefuseException;  // erreur 403

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;  // vérifie qu'il n'y a pas d'erreur
import static org.junit.jupiter.api.Assertions.assertThrows;  // vérifie qu'il y a bien une erreur

// ------------------------------------------------------------
// RÔLE  : vérifier automatiquement que les règles marchent.
// IMAGE : un professeur qui corrige un exercice : résultat attendu = résultat obtenu ?
// ------------------------------------------------------------
/** Un veterinaire gere seulement son propre planning. */
class ControleAccesTest {  // teste le vigile

    private final ControleAcces controle = new ControleAcces();  // l'objet à tester

    // TEST : Amira change SON planning -> oui
    @Test  // c'est un test
    void leVeterinaireGereSonPlanning() {  // le docteur 1 touche au planning 1
        assertDoesNotThrow(() -> controle.verifierGestionPlanning("VETERINAIRE", "1", 1L));  // accepté : aucune erreur
    }

    // TEST : Karim change le planning d'Amira -> non
    @Test  // c'est un test
    void maisPasCeluiDunCollegue() {  // le docteur 2 touche au planning 1
        // refusé : erreur attendue
        assertThrows(AccesRefuseException.class, () -> controle.verifierGestionPlanning("VETERINAIRE", "2", 1L));
    }

    // TEST : un compte docteur sans numéro de fiche -> non
    @Test  // c'est un test
    void unCompteVeterinaireSansFicheEstRefuse() {  // un docteur sans numéro de fiche
        assertThrows(AccesRefuseException.class, () -> controle.verifierGestionPlanning("VETERINAIRE", null, 1L));  // refusé
    }

    // TEST : Ines ou l'admin -> oui, pour tous les docteurs
    @Test  // c'est un test
    void secretaireEtAdminGerentTousLesPlannings() {  // secrétaire et admin
        assertDoesNotThrow(() -> controle.verifierGestionPlanning("SECRETAIRE", null, 1L));  // accepté
        assertDoesNotThrow(() -> controle.verifierGestionPlanning("ADMIN", null, 1L));  // accepté
    }

    // TEST : Sami, le propriétaire -> non
    @Test  // c'est un test
    void leProprietaireEstRefuse() {  // un propriétaire d'animal
        assertThrows(AccesRefuseException.class, () -> controle.verifierGestionPlanning("PROPRIETAIRE", null, 1L));  // refusé
    }
}
