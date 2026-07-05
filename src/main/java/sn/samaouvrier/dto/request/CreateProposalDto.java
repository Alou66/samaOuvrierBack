package sn.samaouvrier.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateProposalDto {

    @NotNull(message = "L'identifiant de la demande est obligatoire.")
    private Long requestId;

    @NotNull(message = "Le prix est obligatoire.")
    @Min(value = 0, message = "Le prix ne peut pas être négatif.")
    private Integer price;

    @NotNull(message = "La durée estimée est obligatoire.")
    @Min(value = 1, message = "La durée doit être d'au moins 1 minute.")
    private Integer estimatedDurationMinutes;

    private String message;
}
