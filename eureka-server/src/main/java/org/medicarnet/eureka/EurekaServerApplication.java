package org.medicarnet.eureka;  // le dossier où se trouve cette classe

import org.springframework.boot.SpringApplication;  // démarre Spring Boot
import org.springframework.boot.autoconfigure.SpringBootApplication;  // annotation d'une application Spring Boot
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;  // active le serveur Eureka

// ------------------------------------------------------------
// RÔLE  : démarrer Eureka (port 8761). Il connaît l'adresse de chaque service.
// IMAGE : l'annuaire téléphonique.
// ------------------------------------------------------------
@SpringBootApplication  // c'est une application Spring Boot
@EnableEurekaServer  // elle devient l'annuaire (serveur Eureka)
public class EurekaServerApplication {  // le bouton ON d'Eureka
    public static void main(String[] args) {  // point de départ de tout programme Java
        SpringApplication.run(EurekaServerApplication.class, args);  // démarre tout
    }
}
