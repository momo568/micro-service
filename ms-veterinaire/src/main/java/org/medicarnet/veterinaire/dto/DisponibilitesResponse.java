package org.medicarnet.veterinaire.dto;

import lombok.*;

import java.time.LocalDate;
import java.util.List;

/** Une liste vide signifie qu'aucun creneau n'est disponible ce jour-la. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class DisponibilitesResponse {

    private Long veterinaireId;
    private LocalDate date;
    private int dureeCreneauMinutes;
    private List<Creneau> creneaux;
    private String message;
}
