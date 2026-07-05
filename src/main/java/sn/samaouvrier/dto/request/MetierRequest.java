package sn.samaouvrier.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MetierRequest {

    @NotBlank(message = "Le nom du métier est obligatoire.")
    @Size(max = 100, message = "Le nom du métier ne peut pas dépasser 100 caractères.")
    private String name;
}
