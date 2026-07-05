package sn.samaouvrier.dto.response;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import sn.samaouvrier.enums.RequestStatus;
import sn.samaouvrier.enums.Urgency;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class RequestResponse {

    private Long id;
    private Long clientId;
    private String clientNom;
    private String metier;
    private String ville;
    private String adresse;
    private String description;
    private Integer budget;
    private Urgency urgency;
    private RequestStatus status;
    private List<String> photos;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant cancelledAt;
}
