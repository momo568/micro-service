package org.medicarnet.gateway.securite;

import org.springframework.http.HttpMethod;

import java.util.Set;

public class ReglesAcces {

    public static final String PROPRIETAIRE = "PROPRIETAIRE";
    public static final String VETERINAIRE = "VETERINAIRE";
    public static final String SECRETAIRE = "SECRETAIRE";
    public static final String ADMIN = "ADMIN";
    private static final Set<String> PERSONNEL = Set.of(VETERINAIRE, SECRETAIRE, ADMIN);

    public static boolean estPublique(HttpMethod methode, String chemin) {
        if (!HttpMethod.POST.equals(methode)) {
            return false;
        }
        return chemin.matches("/api/proprietaires/?") || chemin.matches("/api/auth/login/?");
    }

    public static Set<String> rolesExiges(HttpMethod methode, String chemin) {
        boolean lire = HttpMethod.GET.equals(methode);
        boolean creer = HttpMethod.POST.equals(methode);
        boolean modifier = HttpMethod.PUT.equals(methode);
        boolean supprimer = HttpMethod.DELETE.equals(methode);

        if (chemin.matches("/api/comptes(/.*)?")) {
            return Set.of(ADMIN);
        }
        if (creer && chemin.matches("/api/veterinaires/?")) {
            return Set.of(ADMIN);
        }
        if (modifier && chemin.matches("/api/veterinaires/[^/]+/(activation|desactivation)/?")) {
            return Set.of(ADMIN);
        }
        if (creer && chemin.matches("/api/veterinaires/[^/]+/(absences|horaires)/?")) {
            return PERSONNEL;
        }
        if ((modifier || supprimer) && chemin.matches("/api/veterinaires/[^/]+/(absences|horaires)/[^/]+/?")) {
            return PERSONNEL;
        }
        if (supprimer && chemin.matches("/api/proprietaires/[^/]+/?")) {
            return Set.of(PROPRIETAIRE, ADMIN);
        }
        if (lire && chemin.matches("/api/proprietaires/?")) {
            return PERSONNEL;
        }
        if (creer && chemin.matches("/api/animaux/[^/]+/(vaccinations|consultations)/?")) {
            return Set.of(VETERINAIRE);
        }
        return Set.of();  // ensemble vide = tous les roles, avec un JWT valide
    }
}
