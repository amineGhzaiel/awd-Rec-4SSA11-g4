package tn.esprit.jobboard.annonces.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import tn.esprit.jobboard.annonces.client.*;
import tn.esprit.jobboard.annonces.dto.CreerAnnonceRequest;
import tn.esprit.jobboard.annonces.entity.*;
import tn.esprit.jobboard.annonces.exception.AccesInterditException;
import tn.esprit.jobboard.annonces.repository.AnnonceRepository;

class PublicationTest {
    final AnnonceRepository annonces = mock(AnnonceRepository.class);
    final PublicationRepository pending = mock(PublicationRepository.class);
    final CompteClient comptes = mock(CompteClient.class);
    final RabbitTemplate rabbit = mock(RabbitTemplate.class);
    final ObjectMapper json = new ObjectMapper();
    final AnnonceService service = new AnnonceService(annonces, rabbit, json, comptes, mock(CandidatureClient.class), pending);

    CreerAnnonceRequest offre(boolean publier) {
        return new CreerAnnonceRequest("Test", "Description", "Tunis", TypeContrat.CDI, List.of(), publier);
    }

    void recruteur() {
        when(comptes.trouver("rh")).thenReturn(Map.of("role", "RECRUTEUR"));
        when(annonces.save(any())).thenAnswer(call -> {
            Annonce a = call.getArgument(0);
            ReflectionTestUtils.setField(a, "id", 42L);
            when(annonces.findById(42L)).thenReturn(Optional.of(a));
            return a;
        });
    }

    @Test void brouillonPrive() {
        recruteur();
        assertThat(service.creer(offre(false), "rh").statut()).isEqualTo(StatutAnnonce.BROUILLON);
        verifyNoInteractions(pending, rabbit);
    }

    @Test void publicationALaCreation() throws Exception {
        recruteur();
        var created = service.creer(offre(true), "rh");
        assertThat(created.statut()).isEqualTo(StatutAnnonce.PUBLIEE);
        var row = ArgumentCaptor.forClass(PublicationEnAttente.class);
        verify(pending).save(row.capture());
        var message = json.readTree(row.getValue().corps());
        assertThat(message.get("annonceId").asLong()).isEqualTo(created.id());
        assertThat(message.get("titre").asText()).isEqualTo(created.titre());
        verifyNoInteractions(rabbit);
    }

    @Test void candidatRefuseAvantSauvegarde() {
        when(comptes.trouver("c")).thenReturn(Map.of("role", "CANDIDAT"));
        assertThatThrownBy(() -> service.creer(offre(true), "c")).isInstanceOf(AccesInterditException.class);
        verifyNoInteractions(annonces, pending, rabbit);
    }

    @Test void leRelaisConserveUnEnvoiRefusePuisSupprimeApresConfirmation() throws Exception {
        var event = new PublicationEnAttente("payload");
        when(pending.findFirstByOrderByIdAsc()).thenReturn(Optional.of(event));
        var accepted = new java.util.concurrent.atomic.AtomicBoolean(false);
        doAnswer(call -> {
            CorrelationData receipt = call.getArgument(3);
            receipt.getFuture().complete(new CorrelationData.Confirm(accepted.get(), null));
            return null;
        }).when(rabbit).convertAndSend(eq("jobboard.events"), eq("annonce.publiee"), eq("payload"), any(CorrelationData.class));
        var relay = new PublicationRelay(pending, rabbit);
        assertThatThrownBy(relay::transmettre).isInstanceOf(IllegalStateException.class);
        verify(pending, never()).delete(event);
        accepted.set(true);
        relay.transmettre();
        verify(pending).delete(event);
    }
}
