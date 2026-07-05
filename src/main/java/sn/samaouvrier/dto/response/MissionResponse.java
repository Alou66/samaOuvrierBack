package sn.samaouvrier.dto.response;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import sn.samaouvrier.enums.MissionStatus;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
public class MissionResponse {

    private Long id;
    private Long requestId;
    private Long proposalId;
    private Long clientId;
    private String clientNom;
    private Long workerId;
    private String workerNom;
    private Integer price;
    private Integer estimatedDurationMinutes;
    private MissionStatus status;
    private Instant acceptedAt;
    private Instant startedAt;
    private Instant completedAt;
    private Instant cancelledAt;

    // Infos de la demande d'origine, utiles pour afficher une mission sans
    // recharger la demande séparément — notamment pour l'historique des
    // missions terminées, où la demande n'est plus dans les "disponibles".
    private String metier;
    private String ville;
    private String adresse;

    // Avis laissé sur cette mission (rempli seulement s'il existe, cf.
    // MissionService.getCompletedMissionsForWorker) — évite un second appel
    // pour corréler chaque mission terminée à sa note.
    private Short ratingValue;
    private String ratingComment;
    private Instant ratingCreatedAt;
}
