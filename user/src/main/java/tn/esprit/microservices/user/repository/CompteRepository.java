package tn.esprit.microservices.user.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.microservices.user.domain.Compte;

import java.util.Optional;

@Repository
public interface CompteRepository extends MongoRepository<Compte, String> {

    Optional<Compte> findByEmail(String email);
}
