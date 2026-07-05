package sn.samaouvrier.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SuspendRequest {

    @NotBlank(message = "Le motif de suspension est obligatoire.")
    private String reason;
}
