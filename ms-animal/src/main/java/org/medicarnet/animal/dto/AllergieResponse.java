package org.medicarnet.animal.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.medicarnet.animal.entities.Allergie;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AllergieResponse {

    private Long id;
    private String libelle;

    public static AllergieResponse de(Allergie a) {
        return new AllergieResponse(a.getId(), a.getLibelle());
    }
}
