package tn.esprit.microservices.user.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "comptes")
public class Compte {

    /** Identifiant de l'utilisateur dans Keycloak (claim "sub" du token). */
    @Id
    private String id;

    @NotBlank
    private String nom;

    @NotBlank
    private String prenom;

    @Email
    @NotBlank
    @Indexed(unique = true)
    private String email;

    /** Transmis a Keycloak ; jamais enregistre dans MongoDB, jamais renvoye. */
    @Transient
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String motDePasse;

    @NotNull
    private RoleCompte role;

    @Builder.Default
    private Instant dateCreation = Instant.now();
}
