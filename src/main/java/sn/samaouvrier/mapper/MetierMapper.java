package sn.samaouvrier.mapper;

import org.mapstruct.Mapper;
import sn.samaouvrier.dto.response.MetierResponse;
import sn.samaouvrier.entity.Metier;

@Mapper
public interface MetierMapper {

    MetierResponse toResponse(Metier metier);
}
