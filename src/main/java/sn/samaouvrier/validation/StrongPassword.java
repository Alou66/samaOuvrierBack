package sn.samaouvrier.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Valide un mot de passe : au moins 8 caractères, alphanumérique
 * (au moins une lettre et un chiffre).
 */
@Documented
@Constraint(validatedBy = StrongPasswordValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface StrongPassword {

    String message() default "Le mot de passe doit contenir au moins 8 caractères, avec au moins une lettre et un chiffre.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
