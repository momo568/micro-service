package org.medicarnet.gateway.securite;  // le dossier où se trouve cette classe

import org.junit.jupiter.api.Test;  // indique une méthode de test
import org.springframework.http.HttpMethod;  // GET, POST, PUT, DELETE

import java.util.Set;  // un ensemble de valeurs

import static org.junit.jupiter.api.Assertions.*;  // assertTrue, assertEquals... : vérifient un résultat

// ------------------------------------------------------------
// RÔLE  : l'examen de ReglesAcces (6 tests).
// ASTUCE : assertTrue = "je veux oui". assertFalse = "je veux non". assertEquals = "je veux la même chose".
// ------------------------------------------------------------
/** Roles exiges par la Gateway pour chaque route. */
class ReglesAccesTest {  // la classe de test

    // les 3 rôles du personnel
    private static final Set<String> PERSONNEL = Set.of("VETERINAIRE", "SECRETAIRE", "ADMIN");

    @Test  // c'est un test
    void seulesInscriptionEtConnexionSontPubliques() {  // les 2 seules routes sans badge
        // s'inscrire : oui
        assertTrue(ReglesAcces.estPublique(HttpMethod.POST, "/api/proprietaires"));
        // se connecter : oui
        assertTrue(ReglesAcces.estPublique(HttpMethod.POST, "/api/auth/login"));
        // lire tous les propriétaires : non
        assertFalse(ReglesAcces.estPublique(HttpMethod.GET, "/api/proprietaires"));
        // lire les docteurs : non, il faut un badge
        assertFalse(ReglesAcces.estPublique(HttpMethod.GET, "/api/veterinaires"));
    }

    @Test  // c'est un test
    void routesReserveesALAdmin() {  // ce que seul l'admin peut faire
        // créer un compte du personnel
        assertEquals(Set.of("ADMIN"), ReglesAcces.rolesExiges(HttpMethod.POST, "/api/comptes"));
        // créer un docteur
        assertEquals(Set.of("ADMIN"), ReglesAcces.rolesExiges(HttpMethod.POST, "/api/veterinaires"));
        // désactiver un docteur
        assertEquals(Set.of("ADMIN"), ReglesAcces.rolesExiges(HttpMethod.PUT, "/api/veterinaires/1/desactivation"));
        // réactiver un docteur
        assertEquals(Set.of("ADMIN"), ReglesAcces.rolesExiges(HttpMethod.PUT, "/api/veterinaires/1/activation"));
    }

    @Test  // c'est un test
    void lePlanningEstReserveAuPersonnel() {  // le planning : docteur, secrétaire, admin
        // ajouter une absence
        assertEquals(PERSONNEL, ReglesAcces.rolesExiges(HttpMethod.POST, "/api/veterinaires/1/absences"));
        // modifier un horaire
        assertEquals(PERSONNEL, ReglesAcces.rolesExiges(HttpMethod.PUT, "/api/veterinaires/1/horaires/4"));
        // supprimer une absence
        assertEquals(PERSONNEL, ReglesAcces.rolesExiges(HttpMethod.DELETE, "/api/veterinaires/1/absences/4"));
    }

    @Test  // c'est un test
    void unIdentifiantEcritAutrementNeContournePasLaRegle() {  // un numéro bizarre ne permet pas de tricher
        // "0x1" au lieu de "1" : la règle marche encore
        assertEquals(PERSONNEL, ReglesAcces.rolesExiges(HttpMethod.POST, "/api/veterinaires/0x1/absences"));
        // "+1" au lieu de "1" : la règle marche encore
        assertEquals(Set.of("VETERINAIRE"), ReglesAcces.rolesExiges(HttpMethod.POST, "/api/animaux/+1/vaccinations"));
    }

    @Test  // c'est un test
    void unVeterinaireNePeutPasDesactiverUnProprietaire() {  // un docteur ne peut pas fermer le compte de Sami
        assertEquals(Set.of("PROPRIETAIRE", "ADMIN"),  // seulement Sami ou l'admin
                // la route testée
                ReglesAcces.rolesExiges(HttpMethod.DELETE, "/api/proprietaires/3"));
    }

    @Test  // c'est un test
    void laRechercheEstOuverteATousLesConnectes() {  // chercher un docteur : tous ceux qui ont un badge
        // vide = pas de rôle spécial demandé
        assertTrue(ReglesAcces.rolesExiges(HttpMethod.GET, "/api/veterinaires").isEmpty());
        // voir les créneaux : pareil
        assertTrue(ReglesAcces.rolesExiges(HttpMethod.GET, "/api/veterinaires/1/disponibilites").isEmpty());
    }
}
