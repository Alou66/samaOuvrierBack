package sn.samaouvrier.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import sn.samaouvrier.dto.response.ProposalResponse;
import sn.samaouvrier.entity.Proposal;
import sn.samaouvrier.entity.WorkerProfile;

@Mapper
public interface ProposalMapper {

    @Mapping(target = "id",                       source = "proposal.id")
    @Mapping(target = "requestId",                source = "proposal.request.id")
    @Mapping(target = "workerId",                 source = "proposal.worker.id")
    @Mapping(target = "workerNom",                source = "proposal.worker.nom")
    @Mapping(target = "workerNote",               source = "wp.note")
    @Mapping(target = "price",                    source = "proposal.price")
    @Mapping(target = "estimatedDurationMinutes", source = "proposal.estimatedDurationMinutes")
    @Mapping(target = "message",                  source = "proposal.message")
    @Mapping(target = "status",                   source = "proposal.status")
    @Mapping(target = "expiresAt",                source = "proposal.expiresAt")
    @Mapping(target = "createdAt",                source = "proposal.createdAt")
    @Mapping(target = "withdrawnAt",              source = "proposal.withdrawnAt")
    ProposalResponse toResponse(Proposal proposal, WorkerProfile wp);
}
