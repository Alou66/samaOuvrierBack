package sn.samaouvrier.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import sn.samaouvrier.dto.response.MissionResponse;
import sn.samaouvrier.entity.Mission;

@Mapper
public interface MissionMapper {

    @Mapping(target = "requestId",  source = "request.id")
    @Mapping(target = "proposalId", source = "proposal.id")
    @Mapping(target = "clientId",   source = "client.id")
    @Mapping(target = "clientNom",  source = "client.nom")
    @Mapping(target = "workerId",   source = "worker.id")
    @Mapping(target = "workerNom",  source = "worker.nom")
    @Mapping(target = "metier",     source = "request.metier")
    @Mapping(target = "ville",      source = "request.ville")
    @Mapping(target = "adresse",    source = "request.adresse")
    MissionResponse toResponse(Mission mission);
}
