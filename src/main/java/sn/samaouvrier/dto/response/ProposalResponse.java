package sn.samaouvrier.dto.response;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import sn.samaouvrier.enums.ProposalStatus;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
public class ProposalResponse {

    private Long id;
    private Long requestId;
    private Long workerId;
    private String workerNom;
    private BigDecimal workerNote;
    private Integer price;
    private Integer estimatedDurationMinutes;
    private String message;
    private ProposalStatus status;
    private Instant expiresAt;
    private Instant createdAt;
    private Instant withdrawnAt;
}
