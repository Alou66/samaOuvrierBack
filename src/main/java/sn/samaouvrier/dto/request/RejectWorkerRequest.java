package sn.samaouvrier.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RejectWorkerRequest {

    @NotBlank(message = "Le motif de rejet est obligatoire.")
    private String reason;
}
