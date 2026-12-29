package tn.esprit.microservices.user.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.microservices.user.domain.Compte;
import tn.esprit.microservices.user.domain.RoleCompte;

import java.net.URI;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Gestion des utilisateurs du realm (API d'administration) et connexion par mot de passe. */
@Component
public class KeycloakClient {

    public record Token(String access_token, long expires_in) {
    }

    private final RestClient http;
    private final String realm;
    private final String clientId;
    private final String clientSecret;

    public KeycloakClient(@Value("${keycloak.url}") String url, @Value("${keycloak.realm}") String realm,
                          @Value("${keycloak.client-id}") String clientId, @Value("${keycloak.client-secret}") String clientSecret) {
        SimpleClientHttpRequestFactory requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(3));
        requests.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().baseUrl(url).requestFactory(requests).build();
        this.realm = realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    /** Connexion par mot de passe (Swagger, tests). Les frontends utilisent la page de connexion de Keycloak. */
    public Token login(String email, String motDePasse) {
        return appeler(client -> {
            try {
                return token(Map.of("grant_type", "password", "username", email, "password", motDePasse, "scope", "openid"));
            } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.BadRequest e) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect");
            }
        });
    }

    /** Cree l'utilisateur et renvoie son identifiant Keycloak. */
    public String creer(Compte compte) {
        return appeler(client -> {
            String admin = adminToken();
            URI location = client.post().uri("/admin/realms/{r}/users", realm).headers(h -> h.setBearerAuth(admin))
                    .contentType(MediaType.APPLICATION_JSON).body(utilisateur(compte)).retrieve().toBodilessEntity().getHeaders().getLocation();
            String id = location.getPath().substring(location.getPath().lastIndexOf('/') + 1);
            try {
                attribuerRole(admin, id, compte.getRole());
            } catch (RestClientException e) {
                supprimer(id);
                throw e;
            }
            return id;
        });
    }

    public void modifier(String id, Compte compte) {
        appeler(client -> {
            String admin = adminToken();
            client.put().uri("/admin/realms/{r}/users/{id}", realm, id).headers(h -> h.setBearerAuth(admin))
                    .contentType(MediaType.APPLICATION_JSON).body(utilisateur(compte)).retrieve().toBodilessEntity();
            attribuerRole(admin, id, compte.getRole());
            return null;
        });
    }

    public void supprimer(String id) {
        appeler(client -> {
            String admin = adminToken();
            try {
                client.delete().uri("/admin/realms/{r}/users/{id}", realm, id).headers(h -> h.setBearerAuth(admin)).retrieve().toBodilessEntity();
            } catch (HttpClientErrorException.NotFound e) {
                // deja absent de Keycloak
            }
            return null;
        });
    }

    private Map<String, Object> utilisateur(Compte compte) {
        Map<String, Object> user = new HashMap<>(Map.of("username", compte.getEmail(), "email", compte.getEmail(), "emailVerified", true,
                "enabled", true, "firstName", compte.getPrenom(), "lastName", compte.getNom()));
        if (compte.getMotDePasse() != null && !compte.getMotDePasse().isBlank()) {
            user.put("credentials", List.of(Map.of("type", "password", "value", compte.getMotDePasse(), "temporary", false)));
        }
        return user;
    }

    /** Un compte a un seul role : CANDIDAT ou RECRUTEUR. */
    private void attribuerRole(String admin, String id, RoleCompte role) {
        String uri = "/admin/realms/{r}/users/{id}/role-mappings/realm";
        List<?> autres = Arrays.stream(RoleCompte.values()).filter(r -> r != role).map(r -> role(admin, r)).toList();
        http.method(HttpMethod.DELETE).uri(uri, realm, id).headers(h -> h.setBearerAuth(admin))
                .contentType(MediaType.APPLICATION_JSON).body(autres).retrieve().toBodilessEntity();
        http.post().uri(uri, realm, id).headers(h -> h.setBearerAuth(admin))
                .contentType(MediaType.APPLICATION_JSON).body(List.of(role(admin, role))).retrieve().toBodilessEntity();
    }

    private Map<?, ?> role(String admin, RoleCompte role) {
        return http.get().uri("/admin/realms/{r}/roles/{role}", realm, role.name()).headers(h -> h.setBearerAuth(admin)).retrieve().body(Map.class);
    }

    /** Le scope kc-admin-api est exige par l'API d'administration depuis Keycloak 26.8.2. */
    private String adminToken() {
        return token(Map.of("grant_type", "client_credentials", "scope", "kc-admin-api")).access_token();
    }

    private Token token(Map<String, String> params) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        params.forEach(form::add);
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        return http.post().uri("/realms/{r}/protocol/openid-connect/token", realm)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body(Token.class);
    }

    /** Traduit les erreurs de Keycloak : 409 email pris, 400 donnees refusees, 503 indisponible ou mal configure. */
    private <T> T appeler(Function<RestClient, T> action) {
        try {
            return action.apply(http);
        } catch (HttpClientErrorException.Conflict e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email deja utilise");
        } catch (HttpClientErrorException.BadRequest e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Keycloak refuse ces donnees (mot de passe de 6 caracteres minimum, nom et email valides)");
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Keycloak indisponible, reessayez plus tard", e);
        }
    }
}
