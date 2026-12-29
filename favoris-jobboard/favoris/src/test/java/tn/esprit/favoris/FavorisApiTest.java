package tn.esprit.favoris;

import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tn.esprit.favoris.client.AnnonceClient;
import tn.esprit.favoris.client.AnnonceResume;
import tn.esprit.favoris.repository.ListeFavorisRepository;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Teste le contrat d'API de la présentation, de bout en bout (base H2, Annonces simulé). */
@SpringBootTest
@AutoConfigureMockMvc
class FavorisApiTest {

    private static final String SARRA = "11111111-1111-1111-1111-111111111111";
    private static final String AUTRE = "22222222-2222-2222-2222-222222222222";
    private static final Long ANNONCE = 1L;
    private static final Long ANNONCE_INCONNUE = 999L;

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired ListeFavorisRepository listeRepository;
    @MockitoBean AnnonceClient annonceClient;

    @BeforeEach
    void init() {
        listeRepository.deleteAll();
        reset(annonceClient);
        when(annonceClient.trouverParId(ANNONCE)).thenReturn(new AnnonceResume(ANNONCE, "Développeur Angular", "PUBLIEE"));
        Request req = Request.create(Request.HttpMethod.GET, "/api/annonces/x", new HashMap<>(), null, StandardCharsets.UTF_8, null);
        when(annonceClient.trouverParId(ANNONCE_INCONNUE))
                .thenThrow(new FeignException.NotFound("Not Found", req, null, null));
    }

    private String creerListe(String candidat, String nom) throws Exception {
        MvcResult r = mvc.perform(post("/api/listes").header("X-User-Id", candidat)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"" + nom + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/listes/")))
                .andReturn();
        return json.readTree(r.getResponse().getContentAsString()).get("id").asText();
    }

    private String ajouter(String candidat, String listeId, Long annonce) throws Exception {
        MvcResult r = mvc.perform(post("/api/listes/{id}/favoris", listeId).header("X-User-Id", candidat)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"annonceId\":" + annonce + "}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/favoris/")))
                .andReturn();
        return json.readTree(r.getResponse().getContentAsString()).get("id").asText();
    }

    @Test
    void scenarioNominal_creerAjouterListerSupprimer() throws Exception {
        String liste = creerListe(SARRA, "Stages");
        String favori = ajouter(SARRA, liste, ANNONCE);

        mvc.perform(get("/api/listes").header("X-User-Id", SARRA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].nom").value("Stages"))
                .andExpect(jsonPath("$.content[0].favoris[0].annonceId").value(ANNONCE.intValue()))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        mvc.perform(delete("/api/favoris/{id}", favori).header("X-User-Id", SARRA))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/favoris/{id}", favori).header("X-User-Id", SARRA))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(get("/api/listes/{id}", liste).header("X-User-Id", SARRA))
                .andExpect(jsonPath("$.nombreFavoris").value(0));
    }

    @Test
    void creerListe_nomVide_400AvecChampErrors() throws Exception {
        mvc.perform(post("/api/listes").header("X-User-Id", SARRA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.nom").exists());
    }

    @Test
    void creerListe_memeNom_409() throws Exception {
        creerListe(SARRA, "Stages");
        mvc.perform(post("/api/listes").header("X-User-Id", SARRA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"stages\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflit avec l'état actuel"));
        // Un autre candidat peut utiliser le même nom
        creerListe(AUTRE, "Stages");
    }

    @Test
    void ajouter_annonceInconnue_404_etDoublon_409() throws Exception {
        String liste = creerListe(SARRA, "À postuler");
        mvc.perform(post("/api/listes/{id}/favoris", liste).header("X-User-Id", SARRA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"annonceId\":" + ANNONCE_INCONNUE + "}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail", containsString("annonce")));

        ajouter(SARRA, liste, ANNONCE);
        mvc.perform(post("/api/listes/{id}/favoris", liste).header("X-User-Id", SARRA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"annonceId\":" + ANNONCE + "}"))
                .andExpect(status().isConflict());
    }

    @Test
    void listeDunAutreCandidat_403() throws Exception {
        String liste = creerListe(SARRA, "Privée");
        String favori = ajouter(SARRA, liste, ANNONCE);
        mvc.perform(post("/api/listes/{id}/favoris", liste).header("X-User-Id", AUTRE)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"annonceId\":" + ANNONCE + "}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/favoris/{id}", favori).header("X-User-Id", AUTRE))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/listes").header("X-User-Id", AUTRE))
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void annoncesIndisponible_503() throws Exception {
        String liste = creerListe(SARRA, "Tech");
        Long autre = 12345L;
        when(annonceClient.trouverParId(eq(autre))).thenThrow(new RuntimeException("No servers available for service: annonces"));
        mvc.perform(post("/api/listes/{id}/favoris", liste).header("X-User-Id", SARRA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"annonceId\":" + autre + "}"))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void sansEnteteUtilisateur_401_etIdNonUuid_400() throws Exception {
        mvc.perform(get("/api/listes")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/favoris/abc").header("X-User-Id", SARRA)).andExpect(status().isBadRequest());
        verify(annonceClient, never()).trouverParId(any());
    }
}
