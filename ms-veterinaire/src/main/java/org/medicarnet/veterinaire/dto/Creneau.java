package org.medicarnet.veterinaire.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Creneau {

    private LocalDateTime debut;
    private LocalDateTime fin;
}
