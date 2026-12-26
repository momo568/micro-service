package org.medicarnet.animal.entities;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "consultation")
public class Consultation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "animal_id")
    private Animal animal;

    @Column(name = "date_consultation", nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private String motif;

    @Column(length = 2000)
    private String diagnostic;

    @Column(length = 2000)
    private String traitement;

    @Column(nullable = false)
    private Long veterinaireId;

    protected Consultation() {
    }

    public Consultation(Animal animal, LocalDate date, String motif, String diagnostic,
                        String traitement, Long veterinaireId) {
        this.animal = animal;
        this.date = date;
        this.motif = motif;
        this.diagnostic = diagnostic;
        this.traitement = traitement;
        this.veterinaireId = veterinaireId;
    }

    public Long getId() { return id; }
    public Animal getAnimal() { return animal; }
    public LocalDate getDate() { return date; }
    public String getMotif() { return motif; }
    public String getDiagnostic() { return diagnostic; }
    public String getTraitement() { return traitement; }
    public Long getVeterinaireId() { return veterinaireId; }
}
