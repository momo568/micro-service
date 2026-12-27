package org.medicarnet.veterinaire.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.DayOfWeek;
import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class HoraireRequest {

    @NotNull
    private DayOfWeek jour;

    @NotNull
    private LocalTime debut;

    @NotNull
    private LocalTime fin;
}
