package sn.samaouvrier.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import sn.samaouvrier.enums.VerificationStatus;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WorkerProfileResponse {

    private String metier;
    private String description;
    private Short yearsOfExperience;
    private BigDecimal note;
    private int ratingCount;

    @JsonProperty("isAvailable")
    private boolean isAvailable;

    @JsonProperty("isVerified")
    private boolean isVerified;

    private VerificationStatus verificationStatus;
    private String rejectionReason;
    private List<String> languages;

    // URLs documents — null pour les vues publiques
    private String pieceIdentiteRectoUrl;
    private String pieceIdentiteVersoUrl;
    private String certificatUrl;
}
