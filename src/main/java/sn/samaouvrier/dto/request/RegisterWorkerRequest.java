package sn.samaouvrier.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;
import sn.samaouvrier.validation.SenegalPhone;
import sn.samaouvrier.validation.StrongPassword;

@Getter
@Setter
public class RegisterWorkerRequest {

    @NotBlank(message = "Le nom est obligatoire.")
    @Size(max = 100)
    private String nom;

    @NotBlank(message = "L'email est obligatoire.")
    @Email(message = "Format d'email invalide.", regexp = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    @Size(max = 150)
    private String email;

    @NotBlank(message = "Le téléphone est obligatoire.")
    @SenegalPhone
    private String telephone;

    @NotBlank(message = "Le mot de passe est obligatoire.")
    @StrongPassword
    private String password;

    @NotBlank(message = "Le métier est obligatoire.")
    private String metier;

    @NotBlank(message = "La ville est obligatoire.")
    private String ville;

    @NotBlank(message = "La description est obligatoire.")
    private String description;

    @NotNull(message = "Les années d'expérience sont obligatoires.")
    @Min(value = 0, message = "Les années d'expérience ne peuvent pas être négatives.")
    @Max(value = 60, message = "Valeur trop grande.")
    private Short yearsOfExperience;

    @Schema(type = "string", format = "binary", description = "Photo de profil (optionnelle)")
    private MultipartFile photoProfil;

    @Schema(type = "string", format = "binary", description = "Pièce d'identité recto (obligatoire)")
    private MultipartFile pieceIdentiteRecto;

    @Schema(type = "string", format = "binary", description = "Pièce d'identité verso (obligatoire)")
    private MultipartFile pieceIdentiteVerso;

    @Schema(type = "string", format = "binary", description = "Certificat ou diplôme (optionnel)")
    private MultipartFile certificat;
}
