package org.medicarnet.config;  // le dossier où se trouve cette classe

import org.springframework.boot.SpringApplication;  // démarre Spring Boot
import org.springframework.boot.autoconfigure.SpringBootApplication;  // annotation d'une application Spring Boot
import org.springframework.cloud.config.server.EnableConfigServer;  // active le Config Server

// ------------------------------------------------------------
// RÔLE  : démarrer le Config Server (port 8888). Il donne les réglages aux services.
// IMAGE : un classeur unique avec toutes les règles.
// ------------------------------------------------------------
@SpringBootApplication  // c'est une application Spring Boot
@EnableConfigServer  // elle devient le distributeur de réglages (Config Server)
public class ConfigServerApplication {  // le bouton ON du Config Server
    public static void main(String[] args) {  // point de départ de tout programme Java
        SpringApplication.run(ConfigServerApplication.class, args);  // démarre tout
    }
}
