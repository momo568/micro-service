package org.medicarnet.veterinaire.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.DayOfWeek;
import java.time.LocalTime;

/** Plage de travail d'un veterinaire pour un jour de la semaine (ex : lundi 09:00-12:00). */
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Horaire {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    private DayOfWeek jour;
    private LocalTime debut;
    private LocalTime fin;
    @ManyToOne(optional = false)
    @JsonIgnore
    private Veterinaire veterinaire;
}
