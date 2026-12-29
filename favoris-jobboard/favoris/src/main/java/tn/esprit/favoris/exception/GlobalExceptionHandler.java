package tn.esprit.favoris.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Toutes les erreurs sont renvoyées au format Problem Details (application/problem+json),
 * comme dans le backend du Workshop 1 : type, title, status, detail, instance.
 * Aucune trace Java ni message SQL n'est exposé au client.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String TYPE_BASE = "https://jobboard.tn/problemes/";

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ProblemDetail introuvable(RessourceIntrouvableException e) {
        return probleme(HttpStatus.NOT_FOUND, "Ressource introuvable", e.getMessage(), "introuvable");
    }

    @ExceptionHandler(AccesInterditException.class)
    public ProblemDetail interdit(AccesInterditException e) {
        return probleme(HttpStatus.FORBIDDEN, "Accès interdit", e.getMessage(), "acces-interdit");
    }

    @ExceptionHandler(ConflitException.class)
    public ProblemDetail conflit(ConflitException e) {
        return probleme(HttpStatus.CONFLICT, "Conflit avec l'état actuel", e.getMessage(), "conflit");
    }

    @ExceptionHandler(ServiceIndisponibleException.class)
    public ProblemDetail indisponible(ServiceIndisponibleException e) {
        return probleme(HttpStatus.SERVICE_UNAVAILABLE, "Service dépendant indisponible", e.getMessage(), "service-indisponible");
    }

    /** En-tête X-User-Id absent : on ne sait pas qui est le candidat. */
    @ExceptionHandler(MissingRequestHeaderException.class)
    public ProblemDetail enteteManquant(MissingRequestHeaderException e) {
        return probleme(HttpStatus.UNAUTHORIZED, "Utilisateur non identifié",
                "L'en-tête " + e.getHeaderName() + " est obligatoire.", "non-identifie");
    }

    /** Identifiant non UUID dans l'URL ou dans l'en-tête X-User-Id. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail mauvaisType(MethodArgumentTypeMismatchException e) {
        return probleme(HttpStatus.BAD_REQUEST, "Paramètre invalide",
                "La valeur « " + e.getValue() + " » n'est pas valide pour « " + e.getName() + " » (UUID attendu).",
                "parametre-invalide");
    }

    /** Tri demandé sur un champ inconnu (?sort=xyz). */
    @ExceptionHandler(PropertyReferenceException.class)
    public ProblemDetail triInvalide(PropertyReferenceException e) {
        return probleme(HttpStatus.BAD_REQUEST, "Paramètre invalide",
                "Tri impossible sur le champ « " + e.getPropertyName() + " ».", "parametre-invalide");
    }

    /** Erreurs de validation (@Valid) : on ajoute le champ « errors » avec le message de chaque champ. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(@NonNull MethodArgumentNotValidException ex,
                                                                  @NonNull HttpHeaders headers,
                                                                  @NonNull HttpStatusCode status,
                                                                  @NonNull WebRequest request) {
        ProblemDetail pd = probleme(HttpStatus.BAD_REQUEST, "Données invalides",
                "Un ou plusieurs champs sont invalides.", "validation");
        Map<String, String> erreurs = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(fe -> erreurs.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
        pd.setProperty("errors", erreurs);
        return ResponseEntity.badRequest().body(pd);
    }

    /** Filet de sécurité : erreur imprévue, journalisée côté serveur, message neutre côté client. */
    @ExceptionHandler(Exception.class)
    public ProblemDetail inattendue(Exception e) {
        log.error("Erreur inattendue", e);
        return probleme(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne",
                "Une erreur inattendue est survenue.", "erreur-interne");
    }

    private ProblemDetail probleme(HttpStatus status, String titre, String detail, String type) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(titre);
        pd.setType(URI.create(TYPE_BASE + type));
        return pd;
    }
}
