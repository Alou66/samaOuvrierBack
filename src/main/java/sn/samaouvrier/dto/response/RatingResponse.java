package sn.samaouvrier.dto.response;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
public class RatingResponse {

    private Long id;
    private Long missionId;
    private Long workerId;
    private String workerNom;
    private Long clientId;
    private String clientNom;
    private Short rating;
    private String comment;
    private Instant createdAt;
}
