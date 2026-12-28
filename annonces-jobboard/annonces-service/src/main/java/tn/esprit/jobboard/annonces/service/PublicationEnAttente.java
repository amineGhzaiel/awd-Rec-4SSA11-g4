package tn.esprit.jobboard.annonces.service;

import jakarta.persistence.*;

@Entity
public class PublicationEnAttente {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 4000)
    private String corps;

    protected PublicationEnAttente() {}

    PublicationEnAttente(String corps) {
        this.corps = corps;
    }

    String corps() {
        return corps;
    }
}
