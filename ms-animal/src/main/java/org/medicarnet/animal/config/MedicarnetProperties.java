package org.medicarnet.animal.config;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

/** Calendrier vaccinal externalise, ex : medicarnet.calendrier-vaccinal.CHIEN=CHPPIL:365,RAGE:365 */
@Getter
@Setter
@NoArgsConstructor
@ConfigurationProperties(prefix = "medicarnet")
public class MedicarnetProperties {

    private Map<String, String> calendrierVaccinal = new HashMap<>();
}
