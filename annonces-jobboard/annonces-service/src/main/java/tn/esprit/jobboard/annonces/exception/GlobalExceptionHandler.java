package tn.esprit.jobboard.annonces.exception;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tn.esprit.jobboard.annonces.dto.ErreurResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErreurResponse> donneesInvalides(MethodArgumentNotValidException e) {
        List<String> details = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " : " + f.getDefaultMessage())
                .toList();
        return reponse(HttpStatus.BAD_REQUEST, "Donnees invalides", details);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErreurResponse> requeteIllisible(Exception e) {
        return reponse(HttpStatus.BAD_REQUEST, "Requete invalide (JSON ou parametre mal forme, valeur d'enum inconnue)", List.of());
    }

    @ExceptionHandler(AnnonceIntrouvableException.class)
    public ResponseEntity<ErreurResponse> introuvable(AnnonceIntrouvableException e) {
        return reponse(HttpStatus.NOT_FOUND, e.getMessage(), List.of());
    }

    @ExceptionHandler(AccesInterditException.class)
    public ResponseEntity<ErreurResponse> interdit(AccesInterditException e) {
        return reponse(HttpStatus.FORBIDDEN, e.getMessage(), List.of());
    }

    @ExceptionHandler(TransitionInterditeException.class)
    public ResponseEntity<ErreurResponse> transition(TransitionInterditeException e) {
        return reponse(HttpStatus.CONFLICT, e.getMessage(), List.of());
    }
    @ExceptionHandler(AnnonceNonModifiableException.class)
    public ResponseEntity<ErreurResponse> nonModifiable(AnnonceNonModifiableException e) {
        return reponse(HttpStatus.CONFLICT, e.getMessage(), List.of());
    }
    private ResponseEntity<ErreurResponse> reponse(HttpStatus statut, String message, List<String> details) {
        return ResponseEntity.status(statut).body(ErreurResponse.de(statut.value(), message, details));
    }
}
