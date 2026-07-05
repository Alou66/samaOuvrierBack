package sn.samaouvrier.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import sn.samaouvrier.util.PhoneUtils;

import java.util.regex.Pattern;

public class SenegalPhoneValidator implements ConstraintValidator<SenegalPhone, String> {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^(70|75|76|77|78)\\d{7}$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true; // @NotBlank gère déjà le cas vide
        }
        return PHONE_PATTERN.matcher(PhoneUtils.normalize(value)).matches();
    }
}
