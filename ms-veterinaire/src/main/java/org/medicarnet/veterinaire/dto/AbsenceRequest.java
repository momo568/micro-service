package org.medicarnet.veterinaire.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class AbsenceRequest {

    @NotNull
    private LocalDateTime debut;

    @NotNull
    private LocalDateTime fin;

    private String motif;
}
