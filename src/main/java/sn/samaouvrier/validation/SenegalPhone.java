package sn.samaouvrier.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Valide un numéro de téléphone sénégalais : 9 chiffres commençant
 * par 70, 75, 76, 77 ou 78 (espaces, points et tirets tolérés en saisie).
 */
@Documented
@Constraint(validatedBy = SenegalPhoneValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface SenegalPhone {

    String message() default "Le téléphone doit être un numéro sénégalais valide (ex. 77 123 45 67).";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
