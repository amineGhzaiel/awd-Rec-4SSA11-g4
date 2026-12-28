package tn.esprit.jobboard.annonces.service;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface PublicationRepository extends JpaRepository<PublicationEnAttente, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PublicationEnAttente> findFirstByOrderByIdAsc();
}
