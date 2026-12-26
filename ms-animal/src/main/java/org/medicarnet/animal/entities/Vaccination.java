package org.medicarnet.animal.entities;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Une vaccination n'est jamais modifiee : pas de setter et colonnes medicales non modifiables.
 * Seul "evenementPublie", purement technique, change quand Kafka a accuse reception.
 */
@Entity
@Table(name = "vaccination")
public class Vaccination {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "animal_id", updatable = false)
    private Animal animal;

    @Column(nullable = false, updatable = false)
    private String vaccin;

    @Column(name = "date_vaccination", nullable = false, updatable = false)
    private LocalDate date;

    @Column(updatable = false)
    private String lot;

    @Column(updatable = false)
    private LocalDate prochaineEcheance;

    @Column(nullable = false, updatable = false)
    private Long veterinaireId;

    /** Genere une seule fois : permet a ms-rendezvous d'ignorer un evenement recu en double. */
    @Column(nullable = false, updatable = false, unique = true, length = 36)
    private String idEvenement;

    @Column(nullable = false)
    private boolean evenementPublie;

    protected Vaccination() {
    }

    public Vaccination(Animal animal, String vaccin, LocalDate date, String lot,
                       LocalDate prochaineEcheance, Long veterinaireId) {
        this.animal = animal;
        this.vaccin = vaccin;
        this.date = date;
        this.lot = lot;
        this.prochaineEcheance = prochaineEcheance;
        this.veterinaireId = veterinaireId;
        this.idEvenement = UUID.randomUUID().toString();
    }

    public Long getId() { return id; }
    public Animal getAnimal() { return animal; }
    public String getVaccin() { return vaccin; }
    public LocalDate getDate() { return date; }
    public String getLot() { return lot; }
    public LocalDate getProchaineEcheance() { return prochaineEcheance; }
    public Long getVeterinaireId() { return veterinaireId; }
    public String getIdEvenement() { return idEvenement; }
    public boolean isEvenementPublie() { return evenementPublie; }
}
