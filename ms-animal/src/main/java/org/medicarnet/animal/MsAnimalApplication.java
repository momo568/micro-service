package org.medicarnet.animal;

import org.medicarnet.animal.config.MedicarnetProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(MedicarnetProperties.class)
public class MsAnimalApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsAnimalApplication.class, args);
    }
}
