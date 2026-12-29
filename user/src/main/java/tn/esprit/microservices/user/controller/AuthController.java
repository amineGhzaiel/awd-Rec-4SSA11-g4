package tn.esprit.microservices.user.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.microservices.user.domain.Compte;
import tn.esprit.microservices.user.domain.RoleCompte;
import tn.esprit.microservices.user.security.KeycloakClient;
import tn.esprit.microservices.user.service.CompteService;

/** Routes publiques : inscription et connexion. Le token (emis par Keycloak) sert pour tous les microservices. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final CompteService service;
    private final KeycloakClient keycloak;

    public AuthController(CompteService service, KeycloakClient keycloak) {
        this.service = service;
        this.keycloak = keycloak;
    }

    public record RegisterRequest(@NotBlank String nom,
                                  @NotBlank String prenom,
                                  @Email @NotBlank String email,
                                  @NotBlank @Size(min = 6, max = 72) String motDePasse,
                                  @NotNull RoleCompte role) {
    }

    public record LoginRequest(@Email @NotBlank String email, @NotBlank String motDePasse) {
    }

    public record AuthResponse(String token, String type, long expiresIn, Compte compte) {
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        Compte compte = service.create(Compte.builder()
                .nom(request.nom())
                .prenom(request.prenom())
                .email(request.email())
                .motDePasse(request.motDePasse())
                .role(request.role())
                .build());
        return reponse(compte, request.motDePasse());
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        KeycloakClient.Token token = keycloak.login(request.email(), request.motDePasse());
        return new AuthResponse(token.access_token(), "Bearer", token.expires_in(), service.findByEmail(request.email()));
    }

    private AuthResponse reponse(Compte compte, String motDePasse) {
        KeycloakClient.Token token = keycloak.login(compte.getEmail(), motDePasse);
        return new AuthResponse(token.access_token(), "Bearer", token.expires_in(), compte);
    }
}
