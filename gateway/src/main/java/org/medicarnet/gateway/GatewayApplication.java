package org.medicarnet.gateway;  // le dossier où se trouve cette classe

import org.springframework.boot.SpringApplication;  // démarre Spring Boot
import org.springframework.boot.autoconfigure.SpringBootApplication;  // annotation d'une application Spring Boot

// ------------------------------------------------------------
// RÔLE  : démarrer la Gateway (port 8080).
// IMAGE : la porte d'entrée de la clinique. Tout le monde passe par elle.
// HISTOIRE : Sami ne connaît qu'une adresse, localhost:8080.
//   Cas 1 : il demande les docteurs   -> la Gateway l'envoie chez Oumaima (8084)
//   Cas 2 : il demande sa fiche       -> la Gateway l'envoie chez Mahmoud (8081)
// ------------------------------------------------------------
@SpringBootApplication  // c'est une application Spring Boot
public class GatewayApplication {  // le bouton ON de la Gateway
    public static void main(String[] args) {  // point de départ de tout programme Java
        SpringApplication.run(GatewayApplication.class, args);  // démarre tout
    }
}
