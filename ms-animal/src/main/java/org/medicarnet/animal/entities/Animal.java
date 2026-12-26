package org.medicarnet.animal.entities;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "animal")
public class Animal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Espece espece;

    private String race;

    @Enumerated(EnumType.STRING)
    @Column(length = 1)
    private Sexe sexe;

    private LocalDate dateNaissance;

    /** Numero de puce ou de tatouage, unique quand il est connu. */
    @Column(unique = true)
    private String identification;

    private Double poids;

    /** Simple identifiant : le proprietaire vit dans la base de ms-proprietaire. */
    @Column(nullable = false)
    private Long proprietaireId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutAnimal statut = StatutAnimal.ACTIF;

    protected Animal() {
    }

    public Animal(String nom, Espece espece, String race, Sexe sexe, LocalDate dateNaissance,
                  String identification, Double poids, Long proprietaireId) {
        this.nom = nom;
        this.espece = espece;
        this.race = race;
        this.sexe = sexe;
        this.dateNaissance = dateNaissance;
        this.identification = identification;
        this.poids = poids;
        this.proprietaireId = proprietaireId;
    }

    /** Un carnet n'est jamais supprime, seulement archive. */
    public void archiver() {
        this.statut = StatutAnimal.ARCHIVE;
    }

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public Espece getEspece() { return espece; }
    public String getRace() { return race; }
    public Sexe getSexe() { return sexe; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public String getIdentification() { return identification; }
    public Double getPoids() { return poids; }
    public Long getProprietaireId() { return proprietaireId; }
    public StatutAnimal getStatut() { return statut; }
}
