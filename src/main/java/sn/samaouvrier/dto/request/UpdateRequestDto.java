package sn.samaouvrier.dto.request;

import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import sn.samaouvrier.enums.Urgency;

@Getter
@Setter
public class UpdateRequestDto {

    private String description;

    @Min(value = 0, message = "Le budget ne peut pas être négatif.")
    private Integer budget;

    private Urgency urgency;
}
