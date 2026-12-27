package org.medicarnet.veterinaire.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Conge ou absence d'un veterinaire (aucun creneau propose pendant cette periode). */
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Absence {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private LocalDateTime debut;
    private LocalDateTime fin;
    private String motif;
    @ManyToOne(optional = false)
    @JsonIgnore
    private Veterinaire veterinaire;
}
