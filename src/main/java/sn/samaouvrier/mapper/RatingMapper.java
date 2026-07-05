package sn.samaouvrier.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import sn.samaouvrier.dto.response.RatingResponse;
import sn.samaouvrier.entity.Rating;

@Mapper
public interface RatingMapper {

    @Mapping(target = "missionId",  source = "mission.id")
    @Mapping(target = "workerId",   source = "worker.id")
    @Mapping(target = "workerNom",  source = "worker.nom")
    @Mapping(target = "clientId",   source = "client.id")
    @Mapping(target = "clientNom",  source = "client.nom")
    RatingResponse toResponse(Rating rating);
}
