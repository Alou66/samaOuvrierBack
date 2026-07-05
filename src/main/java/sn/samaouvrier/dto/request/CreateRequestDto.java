package sn.samaouvrier.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;
import sn.samaouvrier.enums.Urgency;

@Getter
@Setter
public class CreateRequestDto {

    @NotBlank(message = "Le métier est obligatoire.")
    private String metier;

    @NotBlank(message = "La ville est obligatoire.")
    private String ville;

    @NotBlank(message = "L'adresse est obligatoire.")
    private String adresse;

    @NotBlank(message = "La description est obligatoire.")
    private String description;

    @Min(value = 0, message = "Le budget ne peut pas être négatif.")
    private Integer budget;

    @NotNull(message = "Le niveau d'urgence est obligatoire.")
    private Urgency urgency;

    // Photo optionnelle (multipart)
    private MultipartFile photo;
}
