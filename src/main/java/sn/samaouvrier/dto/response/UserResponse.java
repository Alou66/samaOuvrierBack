package sn.samaouvrier.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import sn.samaouvrier.enums.Role;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserResponse {

    private Long id;
    private String nom;
    private String email;
    private String telephone;
    private String ville;
    private Role role;
    private String photoProfilUrl;

    @JsonProperty("isSuspended")
    private boolean isSuspended;

    private String suspensionReason;

    private Instant createdAt;
    private WorkerProfileResponse workerProfile;
}
