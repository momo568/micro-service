package org.medicarnet.animal.services;

import org.medicarnet.animal.config.MedicarnetProperties;
import org.medicarnet.animal.entities.Espece;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class CalendrierVaccinal {

    private final MedicarnetProperties proprietes;

    public CalendrierVaccinal(MedicarnetProperties proprietes) {
        this.proprietes = proprietes;
    }

    /** Date + delai du calendrier (format VACCIN:jours,VACCIN:jours), ou null si le vaccin n'y figure pas. */
    public LocalDate prochaineEcheance(Espece espece, String vaccin, LocalDate date) {
        String calendrier = proprietes.getCalendrierVaccinal().getOrDefault(espece.name(), "");
        for (String entree : calendrier.split(",")) {
            String[] parties = entree.trim().split(":");
            if (parties.length == 2 && parties[0].trim().equalsIgnoreCase(vaccin)) {
                return date.plusDays(Long.parseLong(parties[1].trim()));
            }
        }
        return null;
    }
}
