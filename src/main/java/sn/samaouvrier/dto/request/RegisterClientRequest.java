package sn.samaouvrier.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import sn.samaouvrier.validation.SenegalPhone;
import sn.samaouvrier.validation.StrongPassword;

@Getter
@Setter
public class RegisterClientRequest {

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

    private String ville;
}
