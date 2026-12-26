package org.medicarnet.animal.entities;

import jakarta.persistence.*;

@Entity
@Table(name = "allergie")
public class Allergie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "animal_id")
    private Animal animal;

    @Column(nullable = false)
    private String libelle;

    protected Allergie() {
    }

    public Allergie(Animal animal, String libelle) {
        this.animal = animal;
        this.libelle = libelle;
    }

    public Long getId() { return id; }
    public Animal getAnimal() { return animal; }
    public String getLibelle() { return libelle; }
}
