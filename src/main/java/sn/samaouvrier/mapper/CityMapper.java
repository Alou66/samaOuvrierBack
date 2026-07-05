package sn.samaouvrier.mapper;

import org.mapstruct.Mapper;
import sn.samaouvrier.dto.response.CityResponse;
import sn.samaouvrier.entity.City;

@Mapper
public interface CityMapper {

    CityResponse toResponse(City city);
}
