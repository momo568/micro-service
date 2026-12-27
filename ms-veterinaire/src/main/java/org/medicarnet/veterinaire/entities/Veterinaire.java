package org.medicarnet.veterinaire.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Veterinaire {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nom;
    private String prenom;
    /** Ex : CANINE, FELINE, NAC */
    private String specialite;
    /** Numero d'inscription a l'Ordre des veterinaires (unique) */
    @Column(unique = true)
    private String numeroOrdre;
    private String email;
    private boolean actif;
}
