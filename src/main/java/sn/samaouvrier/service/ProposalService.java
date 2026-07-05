package sn.samaouvrier.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.samaouvrier.dto.request.CreateProposalDto;
import sn.samaouvrier.dto.response.ProposalResponse;
import sn.samaouvrier.entity.Mission;
import sn.samaouvrier.entity.Proposal;
import sn.samaouvrier.entity.Request;
import sn.samaouvrier.entity.User;
import sn.samaouvrier.entity.WorkerProfile;
import sn.samaouvrier.enums.MissionStatus;
import sn.samaouvrier.enums.ProposalStatus;
import sn.samaouvrier.enums.RequestStatus;
import sn.samaouvrier.exception.BusinessException;
import sn.samaouvrier.exception.ConflictException;
import sn.samaouvrier.exception.ResourceNotFoundException;
import sn.samaouvrier.exception.UnauthorizedException;
import sn.samaouvrier.mapper.ProposalMapper;
import sn.samaouvrier.repository.MissionRepository;
import sn.samaouvrier.repository.ProposalRepository;
import sn.samaouvrier.repository.RequestRepository;
import sn.samaouvrier.repository.UserRepository;
import sn.samaouvrier.repository.WorkerProfileRepository;
import sn.samaouvrier.util.SecurityUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ProposalService {

    private final ProposalRepository      proposalRepository;
    private final RequestRepository       requestRepository;
    private final MissionRepository       missionRepository;
    private final UserRepository          userRepository;
    private final WorkerProfileRepository workerProfileRepository;
    private final ProposalMapper          proposalMapper;

    @Transactional
    public ProposalResponse createProposal(CreateProposalDto dto) {
        Long workerId = SecurityUtils.getCurrentUserId();

        Request request = requestRepository.findById(dto.getRequestId())
                .orElseThrow(() -> new ResourceNotFoundException("Demande", dto.getRequestId()));

        if (request.getStatus() != RequestStatus.OPEN && request.getStatus() != RequestStatus.PROPOSALS_SENT) {
            throw new BusinessException("Cette demande n'accepte plus de propositions.");
        }
        if (proposalRepository.existsByRequestIdAndWorkerId(dto.getRequestId(), workerId)) {
            throw new ConflictException("Vous avez déjà soumis une proposition pour cette demande.");
        }

        WorkerProfile workerProfile = workerProfileRepository.findById(workerId)
                .orElseThrow(() -> new ResourceNotFoundException("Ouvrier", workerId));
        // Un ouvrier en mission (indisponible) ne peut pas recevoir de nouvelle
        // demande : il ne doit donc pas pouvoir soumettre de proposition tant
        // qu'il n'est pas redevenu disponible (voir MissionService, qui pilote ce
        // champ automatiquement au démarrage/à la fin d'une mission).
        if (!workerProfile.isAvailable()) {
            throw new BusinessException("Vous êtes actuellement indisponible (en mission) : vous ne pouvez pas soumettre de proposition.");
        }

        User worker = userRepository.findById(workerId)
                .orElseThrow(() -> new ResourceNotFoundException("Ouvrier", workerId));

        Proposal proposal = Proposal.builder()
                .request(request)
                .worker(worker)
                .price(dto.getPrice())
                .estimatedDurationMinutes(dto.getEstimatedDurationMinutes())
                .message(dto.getMessage())
                .status(ProposalStatus.PENDING)
                .expiresAt(Instant.now().plus(7, ChronoUnit.DAYS))
                .build();

        proposal = proposalRepository.save(proposal);

        if (request.getStatus() == RequestStatus.OPEN) {
            request.setStatus(RequestStatus.PROPOSALS_SENT);
            requestRepository.save(request);
        }

        return proposalMapper.toResponse(proposal, workerProfile);
    }

    public List<ProposalResponse> getProposalsForRequest(Long requestId) {
        Long clientId = SecurityUtils.getCurrentUserId();
        Request request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Demande", requestId));
        // request.client.id : Hibernate proxy ID — pas de SQL supplémentaire
        if (!request.getClient().getId().equals(clientId)) {
            throw new UnauthorizedException("Vous n'êtes pas propriétaire de cette demande.");
        }
        return toResponseList(proposalRepository.findByRequestIdWithWorker(requestId));
    }

    public List<ProposalResponse> getMyProposals() {
        Long workerId = SecurityUtils.getCurrentUserId();
        return toResponseList(proposalRepository.findByWorkerIdWithDetails(workerId));
    }

    @Transactional
    public ProposalResponse acceptProposal(Long proposalId) {
        Long clientId = SecurityUtils.getCurrentUserId();

        Proposal proposal = proposalRepository.findByIdWithDetails(proposalId)
                .orElseThrow(() -> new ResourceNotFoundException("Proposition", proposalId));

        Request request = proposal.getRequest();
        if (!request.getClient().getId().equals(clientId)) {
            throw new UnauthorizedException("Vous n'êtes pas propriétaire de cette demande.");
        }
        if (proposal.getStatus() != ProposalStatus.PENDING) {
            throw new BusinessException("Cette proposition ne peut plus être acceptée (statut : " + proposal.getStatus() + ").");
        }

        WorkerProfile wp = proposal.getWorker().getWorkerProfile(); // préchargé par findByIdWithDetails
        // Filet de sécurité : l'ouvrier était disponible à la soumission de sa
        // proposition, mais a pu démarrer une autre mission entre-temps. Un
        // ouvrier en mission ne doit jamais recevoir une nouvelle demande.
        if (!wp.isAvailable()) {
            throw new BusinessException("Cet ouvrier est actuellement en mission et ne peut pas recevoir cette demande.");
        }
        proposal.setStatus(ProposalStatus.ACCEPTED);
        proposalRepository.save(proposal);

        proposalRepository.rejectAllOtherPending(request.getId(), proposalId,
                ProposalStatus.REJECTED, ProposalStatus.PENDING);

        Mission mission = Mission.builder()
                .request(request)
                .proposal(proposal)
                .client(request.getClient())
                .worker(proposal.getWorker())
                .price(proposal.getPrice())
                .estimatedDurationMinutes(proposal.getEstimatedDurationMinutes())
                .status(MissionStatus.PENDING)
                .acceptedAt(Instant.now())
                .build();
        missionRepository.save(mission);

        request.setStatus(RequestStatus.SELECTED);
        requestRepository.save(request);

        return proposalMapper.toResponse(proposal, wp);
    }

    @Transactional
    public ProposalResponse rejectProposal(Long proposalId) {
        Long clientId = SecurityUtils.getCurrentUserId();

        Proposal proposal = proposalRepository.findByIdWithDetails(proposalId)
                .orElseThrow(() -> new ResourceNotFoundException("Proposition", proposalId));

        if (!proposal.getRequest().getClient().getId().equals(clientId)) {
            throw new UnauthorizedException("Vous n'êtes pas propriétaire de cette demande.");
        }
        if (proposal.getStatus() != ProposalStatus.PENDING) {
            throw new BusinessException("Cette proposition ne peut pas être rejetée (statut : " + proposal.getStatus() + ").");
        }

        WorkerProfile wp = proposal.getWorker().getWorkerProfile(); // préchargé par findByIdWithDetails
        proposal.setStatus(ProposalStatus.REJECTED);
        proposalRepository.save(proposal);
        return proposalMapper.toResponse(proposal, wp);
    }

    @Transactional
    public ProposalResponse withdrawProposal(Long proposalId) {
        Long workerId = SecurityUtils.getCurrentUserId();

        Proposal proposal = proposalRepository.findByIdWithDetails(proposalId)
                .orElseThrow(() -> new ResourceNotFoundException("Proposition", proposalId));

        if (!proposal.getWorker().getId().equals(workerId)) {
            throw new UnauthorizedException("Cette proposition ne vous appartient pas.");
        }
        if (proposal.getStatus() != ProposalStatus.PENDING) {
            throw new BusinessException("Seule une proposition en attente peut être retirée.");
        }

        WorkerProfile wp = proposal.getWorker().getWorkerProfile(); // préchargé par findByIdWithDetails
        proposal.setStatus(ProposalStatus.WITHDRAWN);
        proposal.setWithdrawnAt(Instant.now());
        proposalRepository.save(proposal);
        return proposalMapper.toResponse(proposal, wp);
    }

    public List<ProposalResponse> getAllByRequest(Long requestId) {
        return toResponseList(proposalRepository.findByRequestIdWithWorker(requestId));
    }

    // ── Helpers de mapping ───────────────────────────────────────────────────

    // Charge tous les WorkerProfiles en un seul IN-query puis mappe sans N+1.
    private List<ProposalResponse> toResponseList(List<Proposal> proposals) {
        if (proposals.isEmpty()) return List.of();
        Set<Long> workerIds = proposals.stream()
                .map(p -> p.getWorker().getId())
                .collect(Collectors.toSet());
        Map<Long, WorkerProfile> profileByWorkerId = workerProfileRepository.findAllById(workerIds)
                .stream().collect(Collectors.toMap(WorkerProfile::getId, wp -> wp));
        return proposals.stream()
                .map(p -> proposalMapper.toResponse(p, profileByWorkerId.get(p.getWorker().getId())))
                .toList();
    }

}

