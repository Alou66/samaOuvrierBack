package sn.samaouvrier.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateAvailabilityDto {

    @NotNull(message = "La disponibilité est obligatoire.")
    private Boolean available;
}
