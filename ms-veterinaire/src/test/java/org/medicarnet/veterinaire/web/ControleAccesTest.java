package org.medicarnet.veterinaire.web;

import org.junit.jupiter.api.Test;
import org.medicarnet.veterinaire.exceptions.AccesRefuseException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Un veterinaire gere seulement son propre planning. */
class ControleAccesTest {

    private final ControleAcces controle = new ControleAcces();

    @Test
    void leVeterinaireGereSonPlanning() {
        assertDoesNotThrow(() -> controle.verifierGestionPlanning("VETERINAIRE", "1", 1L));
    }

    @Test
    void maisPasCeluiDunCollegue() {
        assertThrows(AccesRefuseException.class, () -> controle.verifierGestionPlanning("VETERINAIRE", "2", 1L));
    }

    @Test
    void unCompteVeterinaireSansFicheEstRefuse() {
        assertThrows(AccesRefuseException.class, () -> controle.verifierGestionPlanning("VETERINAIRE", null, 1L));
    }

    @Test
    void secretaireEtAdminGerentTousLesPlannings() {
        assertDoesNotThrow(() -> controle.verifierGestionPlanning("SECRETAIRE", null, 1L));
        assertDoesNotThrow(() -> controle.verifierGestionPlanning("ADMIN", null, 1L));
    }

    @Test
    void leProprietaireEstRefuse() {
        assertThrows(AccesRefuseException.class, () -> controle.verifierGestionPlanning("PROPRIETAIRE", null, 1L));
    }
}
