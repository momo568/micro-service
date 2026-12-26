package org.medicarnet.animal.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.medicarnet.animal.entities.Consultation;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConsultationResponse {

    private Long id;
    private LocalDate date;
    private String motif;
    private String diagnostic;
    private String traitement;
    private Long veterinaireId;

    public static ConsultationResponse de(Consultation c) {
        return new ConsultationResponse(c.getId(), c.getDate(), c.getMotif(), c.getDiagnostic(),
                c.getTraitement(), c.getVeterinaireId());
    }
}
