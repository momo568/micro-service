package org.medicarnet.veterinaire;  // le dossier où se trouve cette classe

import org.medicarnet.veterinaire.dto.AbsenceRequest;  // DTO : demande pour une absence
import org.medicarnet.veterinaire.dto.HoraireRequest;  // DTO : demande pour un horaire
import org.medicarnet.veterinaire.dto.VeterinaireRequest;  // DTO : demande pour créer un docteur
import org.medicarnet.veterinaire.entities.Absence;  // la table des absences
import org.medicarnet.veterinaire.entities.Veterinaire;  // la table des docteurs
import org.medicarnet.veterinaire.repositories.VeterinaireRepository;  // cherche dans la table des docteurs
import org.medicarnet.veterinaire.services.VeterinaireService;  // le service : les règles du métier
import org.springframework.boot.ApplicationRunner;  // code lancé au démarrage
import org.springframework.context.annotation.Bean;  // objet créé et gardé par Spring
import org.springframework.context.annotation.Configuration;  // classe de configuration

import java.time.DayOfWeek;  // un jour de la semaine : MONDAY, TUESDAY...
import java.time.LocalDate;  // une date : 28/12/2026
import java.time.LocalDateTime;  // une date + une heure
import java.time.LocalTime;  // une heure seule : 09:00
import java.time.temporal.TemporalAdjusters;  // aide à trouver "le prochain mercredi"
import java.util.ArrayList;  // une liste modifiable
import java.util.List;  // une liste
import java.util.Optional;  // une boîte : un résultat, ou rien

// ------------------------------------------------------------
// RÔLE  : créer 3 docteurs d'exemple au démarrage : Amira, Karim et Sana.
// IMAGE : remplir le frigo avant d'ouvrir le restaurant.
// LIEN  : comme la méthode start() du projet candidat.
// ------------------------------------------------------------
/** Donnees de demonstration, ajoutees au demarrage (comme "start" dans le projet candidat). */
@Configuration  // classe de configuration lue au démarrage
public class DonneesInitiales {  // crée des exemples au démarrage

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : l'application démarre.
    //   Cas 1 : la base est vide          -> on crée Amira, Karim et Sana
    //   Cas 2 : ils existent déjà (MySQL) -> on ne les crée pas deux fois
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    @Bean  // Spring garde le résultat de cette méthode
    ApplicationRunner start(VeterinaireRepository repo, VeterinaireService service) {  // lancée une fois au démarrage
        return args -> {  // le code à exécuter :
            // Base vide : on cree 3 veterinaires
            if (repo.count() == 0) {  // SI la base est vide (count = combien de docteurs)...
                List<HoraireRequest> horairesAmira = new ArrayList<>();  // liste vide pour les horaires d'Amira
                ajouterSemaine(horairesAmira, LocalTime.of(9, 0), LocalTime.of(12, 0));  // matin : 09:00-12:00, lundi à vendredi
                ajouterSemaine(horairesAmira, LocalTime.of(14, 0), LocalTime.of(18, 0));  // après-midi : 14:00-18:00
                service.creer(new VeterinaireRequest("Ben Salah", "Amira", "CANINE", "ORD-1001",  // crée Dr Amira
                        "amira.bensalah@medicarnet.tn", horairesAmira));  // son email et ses horaires

                List<HoraireRequest> horairesKarim = new ArrayList<>();  // liste vide pour Karim
                ajouterSemaine(horairesKarim, LocalTime.of(8, 30), LocalTime.of(12, 30));  // matin seulement : 08:30-12:30
                service.creer(new VeterinaireRequest("Trabelsi", "Karim", "FELINE", "ORD-1002",  // crée Dr Karim
                        "karim.trabelsi@medicarnet.tn", horairesKarim));  // son email et ses horaires

                List<HoraireRequest> horairesSana = new ArrayList<>();  // liste vide pour Sana
                ajouterSemaine(horairesSana, LocalTime.of(13, 0), LocalTime.of(17, 0));  // après-midi seulement : 13:00-17:00
                // crée Dr Sana (NAC = nouveaux animaux de compagnie)
                service.creer(new VeterinaireRequest("Gharbi", "Sana", "NAC", "ORD-1003",
                        "sana.gharbi@medicarnet.tn", horairesSana));  // son email et ses horaires
            }

            // Dr Amira est absente les 4 prochains mercredis
            Optional<Veterinaire> amira = repo.findByNumeroOrdre("ORD-1001");  // on cherche Amira
            if (amira.isPresent()) {  // SI on l'a trouvée...
                ajouterAbsences(service, amira.get().getId());  // on ajoute ses absences
            }

            repo.findAll().forEach(System.out::println);  // affiche tous les docteurs dans la console
        };
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Karim travaille de 08:30 à 12:30, du lundi au vendredi.
    //   On écrit une seule ligne, et cette méthode ajoute les 5 jours.
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    /** Ajoute le meme horaire du lundi au vendredi. */
    // petite aide pour ne pas répéter 5 fois
    private void ajouterSemaine(List<HoraireRequest> horaires, LocalTime debut, LocalTime fin) {
        for (DayOfWeek jour : DayOfWeek.values()) {  // POUR CHAQUE jour, de lundi à dimanche
            if (jour != DayOfWeek.SATURDAY && jour != DayOfWeek.SUNDAY) {  // SI ce n'est pas le week-end (!= = différent de)...
                horaires.add(new HoraireRequest(jour, debut, fin));  // ...ALORS ajoute l'horaire à la liste
            }
        }
    }

    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    // L'HISTOIRE : Amira est en formation les 4 prochains mercredis.
    //   Cas 1 : ce mercredi n'est pas encore noté -> on l'ajoute
    //   Cas 2 : il est déjà noté                  -> on ne fait rien
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
    private void ajouterAbsences(VeterinaireService service, Long veterinaireId) {  // les absences de démonstration
        // Les absences deja en base (utile avec MySQL, qui garde les donnees)
        List<LocalDateTime> dejaEnBase = new ArrayList<>();  // les dates déjà enregistrées
        for (Absence a : service.absences(veterinaireId)) {  // pour chaque absence existante
            dejaEnBase.add(a.getDebut());  // on note sa date de début
        }

        LocalDate mercredi = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.WEDNESDAY));  // aujourd'hui -> le prochain mercredi
        for (int i = 0; i < 4; i++) {  // RÉPÈTE 4 fois : i = 0, 1, 2, 3
            LocalDateTime debut = mercredi.plusWeeks(i).atStartOfDay();  // mercredi + i semaines, à 00:00
            if (!dejaEnBase.contains(debut)) {  // SI ce mercredi n'est pas encore noté...
                // ...ALORS ajoute une absence d'une journée
                service.ajouterAbsence(veterinaireId, new AbsenceRequest(debut, debut.plusDays(1), "Formation"));
            }
        }
    }
}
