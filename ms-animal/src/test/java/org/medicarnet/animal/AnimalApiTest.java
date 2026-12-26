package org.medicarnet.animal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.medicarnet.animal.events.VaccinEffectue;
import org.medicarnet.animal.events.VaccinEventPublisher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tests de l'API avec H2, sans Kafka, Eureka ni Config Server. */
@SpringBootTest(properties = "spring.cloud.config.enabled=false")
@ActiveProfiles("local")
@RecordApplicationEvents
class AnimalApiTest {

    @Autowired
    private WebApplicationContext contexte;

    @Autowired
    private ApplicationEvents evenements;

    /** Remplace pour ne rien envoyer a un vrai Kafka pendant les tests. */
    @MockitoBean
    private VaccinEventPublisher publisher;

    private MockMvc mvc;

    @BeforeEach
    void preparer() {
        mvc = MockMvcBuilders.webAppContextSetup(contexte).build();
    }

    private MockHttpServletRequestBuilder en(MockHttpServletRequestBuilder req, String role, long id) {
        return req.header("X-User-Role", role).header("X-User-Id", id);
    }

    /** Un docteur connecte : son compte et le numero de sa fiche dans ms-veterinaire. */
    private MockHttpServletRequestBuilder enDocteur(MockHttpServletRequestBuilder req, long numeroFiche) {
        return en(req, "VETERINAIRE", 9).header("X-Veterinaire-Id", numeroFiche);
    }

    private long creerChien(long proprietaireId) throws Exception {
        String json = mvc.perform(en(post("/api/animaux"), "PROPRIETAIRE", proprietaireId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Rex\",\"espece\":\"CHIEN\",\"sexe\":\"M\",\"poids\":32.5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.proprietaireId").value(proprietaireId))
                .andExpect(jsonPath("$.statut").value("ACTIF"))
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(json.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    @Test
    void vaccinEnregistreEtEvenementPublie() throws Exception {
        long id = creerChien(3);
        mvc.perform(enDocteur(post("/api/animaux/" + id + "/vaccinations"), 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vaccin\":\"rage\",\"date\":\"2026-01-10\",\"lot\":\"L-1\",\"veterinaireId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vaccin").value("RAGE"))
                .andExpect(jsonPath("$.prochaineEcheance").value("2027-01-10"));

        List<VaccinEffectue> publies = evenements.stream(VaccinEffectue.class).toList();
        assertEquals(1, publies.size());
        VaccinEffectue evt = publies.getFirst();
        assertNotNull(evt.getIdEvenement());
        assertEquals(id, evt.getAnimalId());
        assertEquals(3L, evt.getProprietaireId());
        assertEquals(LocalDate.of(2027, 1, 10), evt.getProchaineEcheance());
    }

    @Test
    void historiqueAccessibleSelonLeRole() throws Exception {
        long id = creerChien(3);
        String url = "/api/animaux/" + id + "/historique";
        mvc.perform(en(get(url), "PROPRIETAIRE", 3)).andExpect(status().isOk());
        mvc.perform(en(get(url), "VETERINAIRE", 9)).andExpect(status().isOk());
        mvc.perform(get(url)).andExpect(status().isOk()) // appel interne Feign
                .andExpect(jsonPath("$.animal.id").value(id))
                .andExpect(jsonPath("$.vaccinations").isArray())
                .andExpect(jsonPath("$.consultations").isArray())
                .andExpect(jsonPath("$.allergies").isArray());
        mvc.perform(en(get(url), "PROPRIETAIRE", 4)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mvc.perform(en(get(url), "SECRETAIRE", 5)).andExpect(status().isForbidden());
    }

    @Test
    void erreursAuFormatCommun() throws Exception {
        mvc.perform(get("/api/animaux/9999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Animal 9999 introuvable"));
        mvc.perform(post("/api/animaux").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void carnetArchiveResteLisibleMaisFerme() throws Exception {
        long id = creerChien(3);
        mvc.perform(en(put("/api/animaux/" + id + "/archivage"), "SECRETAIRE", 5)).andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ARCHIVE"));
        mvc.perform(enDocteur(post("/api/animaux/" + id + "/vaccinations"), 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vaccin\":\"RAGE\",\"date\":\"2026-01-10\",\"veterinaireId\":1}"))
                .andExpect(status().isConflict());
        assertEquals(0, evenements.stream(VaccinEffectue.class).count());
        mvc.perform(get("/api/animaux/" + id + "/historique")).andExpect(status().isOk());
    }

    @Test
    void unDocteurSigneToujoursAvecSonNumero() throws Exception {
        long id = creerChien(3);
        String url = "/api/animaux/" + id + "/vaccinations";
        String sansNumero = "{\"vaccin\":\"RAGE\",\"date\":\"2026-01-10\"}";
        String numeroAmira = "{\"vaccin\":\"RAGE\",\"date\":\"2026-01-10\",\"veterinaireId\":1}";

        // Karim (fiche 2) n'ecrit pas de numero : on prend celui de son badge
        mvc.perform(enDocteur(post(url), 2).contentType(MediaType.APPLICATION_JSON).content(sansNumero))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.veterinaireId").value(2));
        // Karim ecrit le numero d'Amira : refuse
        mvc.perform(enDocteur(post(url), 2).contentType(MediaType.APPLICATION_JSON).content(numeroAmira))
                .andExpect(status().isForbidden());
        // Compte veterinaire sans fiche : refuse
        mvc.perform(en(post(url), "VETERINAIRE", 9).contentType(MediaType.APPLICATION_JSON).content(numeroAmira))
                .andExpect(status().isForbidden());
        // Un seul vaccin accepte, donc un seul evenement
        assertEquals(1, evenements.stream(VaccinEffectue.class).count());
    }

    @Test
    void uneConsultationAussiEstSigneeParLeBonDocteur() throws Exception {
        long id = creerChien(3);
        String url = "/api/animaux/" + id + "/consultations";
        mvc.perform(enDocteur(post(url), 2).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\":\"2026-01-10\",\"motif\":\"Boiterie\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.veterinaireId").value(2));
        mvc.perform(enDocteur(post(url), 2).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\":\"2026-01-10\",\"motif\":\"Boiterie\",\"veterinaireId\":1}"))
                .andExpect(status().isForbidden());
    }
}
