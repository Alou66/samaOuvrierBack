package sn.samaouvrier.dto.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class UpdateAccountDto {

    @NotBlank(message = "Le nom est obligatoire.")
    @Size(max = 100)
    private String nom;

    @NotBlank(message = "L'email est obligatoire.")
    @Email(message = "Format d'email invalide.")
    private String email;

    private String telephone;

    private String ville;

    // Champs spécifiques aux ouvriers (ignorés pour les clients/admins)
    private String metier;

    private String description;

    @Min(value = 0) @Max(value = 60)
    private Short yearsOfExperience;

    private List<String> languages;
}
