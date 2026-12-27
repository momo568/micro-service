package org.medicarnet.gateway.securite;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Roles exiges par la Gateway pour chaque route. */
class ReglesAccesTest {

    private static final Set<String> PERSONNEL = Set.of("VETERINAIRE", "SECRETAIRE", "ADMIN");

    @Test
    void seulesInscriptionEtConnexionSontPubliques() {
        assertTrue(ReglesAcces.estPublique(HttpMethod.POST, "/api/proprietaires"));
        assertTrue(ReglesAcces.estPublique(HttpMethod.POST, "/api/auth/login"));
        assertFalse(ReglesAcces.estPublique(HttpMethod.GET, "/api/proprietaires"));
        assertFalse(ReglesAcces.estPublique(HttpMethod.GET, "/api/veterinaires"));
    }

    @Test
    void routesReserveesALAdmin() {
        assertEquals(Set.of("ADMIN"), ReglesAcces.rolesExiges(HttpMethod.POST, "/api/comptes"));
        assertEquals(Set.of("ADMIN"), ReglesAcces.rolesExiges(HttpMethod.POST, "/api/veterinaires"));
        assertEquals(Set.of("ADMIN"), ReglesAcces.rolesExiges(HttpMethod.PUT, "/api/veterinaires/1/desactivation"));
        assertEquals(Set.of("ADMIN"), ReglesAcces.rolesExiges(HttpMethod.PUT, "/api/veterinaires/1/activation"));
    }

    @Test
    void lePlanningEstReserveAuPersonnel() {
        assertEquals(PERSONNEL, ReglesAcces.rolesExiges(HttpMethod.POST, "/api/veterinaires/1/absences"));
        assertEquals(PERSONNEL, ReglesAcces.rolesExiges(HttpMethod.PUT, "/api/veterinaires/1/horaires/4"));
        assertEquals(PERSONNEL, ReglesAcces.rolesExiges(HttpMethod.DELETE, "/api/veterinaires/1/absences/4"));
    }

    @Test
    void unIdentifiantEcritAutrementNeContournePasLaRegle() {
        assertEquals(PERSONNEL, ReglesAcces.rolesExiges(HttpMethod.POST, "/api/veterinaires/0x1/absences"));
        assertEquals(Set.of("VETERINAIRE"), ReglesAcces.rolesExiges(HttpMethod.POST, "/api/animaux/+1/vaccinations"));
    }

    @Test
    void unVeterinaireNePeutPasDesactiverUnProprietaire() {
        assertEquals(Set.of("PROPRIETAIRE", "ADMIN"),
                ReglesAcces.rolesExiges(HttpMethod.DELETE, "/api/proprietaires/3"));
    }

    @Test
    void laRechercheEstOuverteATousLesConnectes() {
        assertTrue(ReglesAcces.rolesExiges(HttpMethod.GET, "/api/veterinaires").isEmpty());
        assertTrue(ReglesAcces.rolesExiges(HttpMethod.GET, "/api/veterinaires/1/disponibilites").isEmpty());
    }
}
