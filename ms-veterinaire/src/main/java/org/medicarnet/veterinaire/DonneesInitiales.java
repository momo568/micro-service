package org.medicarnet.veterinaire;

import org.medicarnet.veterinaire.dto.AbsenceRequest;
import org.medicarnet.veterinaire.dto.HoraireRequest;
import org.medicarnet.veterinaire.dto.VeterinaireRequest;
import org.medicarnet.veterinaire.entities.Absence;
import org.medicarnet.veterinaire.entities.Veterinaire;
import org.medicarnet.veterinaire.repositories.VeterinaireRepository;
import org.medicarnet.veterinaire.services.VeterinaireService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Donnees de demonstration, ajoutees au demarrage. */
@Configuration
public class DonneesInitiales {

    @Bean
    ApplicationRunner start(VeterinaireRepository repo, VeterinaireService service) {
        return args -> {
            // Base vide : on cree 3 veterinaires
            if (repo.count() == 0) {
                List<HoraireRequest> horairesAmira = new ArrayList<>();
                ajouterSemaine(horairesAmira, LocalTime.of(9, 0), LocalTime.of(12, 0));
                ajouterSemaine(horairesAmira, LocalTime.of(14, 0), LocalTime.of(18, 0));
                service.creer(new VeterinaireRequest("Ben Salah", "Amira", "CANINE", "ORD-1001",
                        "amira.bensalah@medicarnet.tn", horairesAmira));

                List<HoraireRequest> horairesKarim = new ArrayList<>();
                ajouterSemaine(horairesKarim, LocalTime.of(8, 30), LocalTime.of(12, 30));
                service.creer(new VeterinaireRequest("Trabelsi", "Karim", "FELINE", "ORD-1002",
                        "karim.trabelsi@medicarnet.tn", horairesKarim));

                List<HoraireRequest> horairesSana = new ArrayList<>();
                ajouterSemaine(horairesSana, LocalTime.of(13, 0), LocalTime.of(17, 0));
                service.creer(new VeterinaireRequest("Gharbi", "Sana", "NAC", "ORD-1003",
                        "sana.gharbi@medicarnet.tn", horairesSana));
            }

            // Dr Amira est absente les 4 prochains mercredis
            Optional<Veterinaire> amira = repo.findByNumeroOrdre("ORD-1001");
            if (amira.isPresent()) {
                ajouterAbsences(service, amira.get().getId());
            }

            repo.findAll().forEach(System.out::println);
        };
    }

    /** Ajoute le meme horaire du lundi au vendredi. */
    private void ajouterSemaine(List<HoraireRequest> horaires, LocalTime debut, LocalTime fin) {
        for (DayOfWeek jour : DayOfWeek.values()) {
            if (jour != DayOfWeek.SATURDAY && jour != DayOfWeek.SUNDAY) {
                horaires.add(new HoraireRequest(jour, debut, fin));
            }
        }
    }

    private void ajouterAbsences(VeterinaireService service, Long veterinaireId) {
        // Les absences deja en base (utile avec MySQL, qui garde les donnees)
        List<LocalDateTime> dejaEnBase = new ArrayList<>();
        for (Absence a : service.absences(veterinaireId)) {
            dejaEnBase.add(a.getDebut());
        }

        LocalDate mercredi = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.WEDNESDAY));
        for (int i = 0; i < 4; i++) {
            LocalDateTime debut = mercredi.plusWeeks(i).atStartOfDay();
            if (!dejaEnBase.contains(debut)) {
                service.ajouterAbsence(veterinaireId, new AbsenceRequest(debut, debut.plusDays(1), "Formation"));
            }
        }
    }
}
