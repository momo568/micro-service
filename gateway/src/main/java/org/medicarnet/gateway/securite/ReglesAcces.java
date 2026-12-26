package org.medicarnet.gateway.securite;  // le dossier où se trouve cette classe

import org.springframework.http.HttpMethod;  // GET, POST, PUT, DELETE

import java.util.Set;  // un ensemble de valeurs sans doublon

// ------------------------------------------------------------
// RÔLE  : la liste des règles : qui a le droit de faire quoi ?
// IMAGE : l'affiche du vigile, collée sur la porte.
// HISTOIRE : le vigile regarde l'affiche avant de laisser passer.
//   Cas 1 : route publique (inscription, connexion) -> pas besoin de badge
//   Cas 2 : route réservée (ex : créer un docteur)   -> il faut le bon rôle
//   Cas 3 : les autres routes                        -> un badge valide suffit
// LIEN  : utilisée par JwtAuthentificationFilter.
// ------------------------------------------------------------
public class ReglesAcces {  // l'affiche avec toutes les règles

    public static final String PROPRIETAIRE = "PROPRIETAIRE";  // le client, ex : Sami
    public static final String VETERINAIRE = "VETERINAIRE";  // le docteur, ex : Amira
    public static final String SECRETAIRE = "SECRETAIRE";  // la secrétaire, ex : Ines
    public static final String ADMIN = "ADMIN";  // l'administrateur
    // les 3 rôles qui travaillent à la clinique
    private static final Set<String> PERSONNEL = Set.of(VETERINAIRE, SECRETAIRE, ADMIN);

    // ------------------------------------------------------------
    // L'HISTOIRE : quelqu'un arrive SANS badge. Peut-il entrer ?
    //   Cas 1 : POST /api/proprietaires  -> oui, il crée son compte
    //   Cas 2 : POST /api/auth/login     -> oui, il se connecte pour avoir un badge
    //   Cas 3 : tout le reste            -> non, il faut un badge
    // ASTUCE : /? à la fin = le dernier "/" est facultatif.
    // ------------------------------------------------------------
    // cette route est-elle ouverte à tous ?
    public static boolean estPublique(HttpMethod methode, String chemin) {
        if (!HttpMethod.POST.equals(methode)) {  // SI ce n'est pas un POST...
            return false;  // ...ALORS non, elle n'est pas publique
        }
        // oui seulement pour l'inscription OU la connexion (|| = OU)
        return chemin.matches("/api/proprietaires/?") || chemin.matches("/api/auth/login/?");
    }

    // ------------------------------------------------------------
    // L'HISTOIRE : la personne a un badge. Quels rôles peuvent passer ?
    //   Cas 1 : créer un docteur        -> ADMIN seulement
    //   Cas 2 : changer un planning     -> le personnel (docteur, secrétaire, admin)
    //   Cas 3 : écrire une vaccination  -> VETERINAIRE seulement
    //   Cas 4 : chercher un docteur     -> tout le monde avec un badge
    // ASTUCE : [^/]+ = "n'importe quel mot sans /", ex : le numéro 1.
    //          (a|b) = a OU b.
    // ------------------------------------------------------------
    // renvoie les rôles autorisés
    public static Set<String> rolesExiges(HttpMethod methode, String chemin) {
        boolean lire = HttpMethod.GET.equals(methode);  // GET = lire
        boolean creer = HttpMethod.POST.equals(methode);  // POST = créer
        boolean modifier = HttpMethod.PUT.equals(methode);  // PUT = modifier
        boolean supprimer = HttpMethod.DELETE.equals(methode);  // DELETE = supprimer

        if (chemin.matches("/api/comptes(/.*)?")) {  // SI on touche aux comptes du personnel...
            return Set.of(ADMIN);  // ...ALORS admin seulement
        }
        if (creer && chemin.matches("/api/veterinaires/?")) {  // SI on crée un docteur...
            return Set.of(ADMIN);  // ...ALORS admin seulement
        }
        // SI on active ou désactive un docteur...
        if (modifier && chemin.matches("/api/veterinaires/[^/]+/(activation|desactivation)/?")) {
            return Set.of(ADMIN);  // ...ALORS admin seulement
        }
        // SI on ajoute une absence ou un horaire...
        if (creer && chemin.matches("/api/veterinaires/[^/]+/(absences|horaires)/?")) {
            return PERSONNEL;  // ...ALORS le personnel seulement
        }
        // SI on modifie ou supprime une absence ou un horaire...
        if ((modifier || supprimer) && chemin.matches("/api/veterinaires/[^/]+/(absences|horaires)/[^/]+/?")) {
            return PERSONNEL;  // ...ALORS le personnel seulement
        }
        if (supprimer && chemin.matches("/api/proprietaires/[^/]+/?")) {  // SI on désactive un propriétaire...
            return Set.of(PROPRIETAIRE, ADMIN);  // ...ALORS lui-même ou l'admin
        }
        if (lire && chemin.matches("/api/proprietaires/?")) {  // SI on lit la liste de TOUS les propriétaires...
            return PERSONNEL;  // ...ALORS le personnel seulement
        }
        // SI on écrit un vaccin ou une consultation...
        if (creer && chemin.matches("/api/animaux/[^/]+/(vaccinations|consultations)/?")) {
            return Set.of(VETERINAIRE);  // ...ALORS le docteur seulement
        }
        return Set.of();  // SINON : ensemble vide = tous les rôles, avec un badge valide
    }
}
