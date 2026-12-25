package org.medicarnet.veterinaire;  // le dossier où se trouve cette classe

import org.springframework.boot.SpringApplication;  // démarre Spring Boot
import org.springframework.boot.autoconfigure.SpringBootApplication;  // annotation d'une application Spring Boot

// ------------------------------------------------------------
// RÔLE  : démarrer ms-veterinaire (port 8084).
// IMAGE : le bouton ON.
// ------------------------------------------------------------
@SpringBootApplication  // c'est une application Spring Boot
public class MsVeterinaireApplication {  // le bouton ON de ms-veterinaire
    public static void main(String[] args) {  // point de départ de tout programme Java
        SpringApplication.run(MsVeterinaireApplication.class, args);  // démarre tout
    }
}
