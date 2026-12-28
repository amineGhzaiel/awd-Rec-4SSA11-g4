package tn.esprit.jobboard.annonces.dto;

import java.time.Instant;
import java.util.List;

public record ErreurResponse(int statut, String message, List<String> details, Instant horodatage) {

    public static ErreurResponse de(int statut, String message, List<String> details) {
        return new ErreurResponse(statut, message, details, Instant.now());
    }
}
