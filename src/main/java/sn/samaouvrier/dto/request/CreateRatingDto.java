package sn.samaouvrier.dto.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateRatingDto {

    @NotNull(message = "L'identifiant de la mission est obligatoire.")
    private Long missionId;

    @NotNull(message = "La note est obligatoire.")
    @Min(value = 1, message = "La note minimale est 1.")
    @Max(value = 5, message = "La note maximale est 5.")
    private Short rating;

    private String comment;
}
