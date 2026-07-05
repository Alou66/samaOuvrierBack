package sn.samaouvrier.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import sn.samaouvrier.dto.response.MissionResponse;
import sn.samaouvrier.dto.response.PageResponse;
import sn.samaouvrier.entity.Mission;
import sn.samaouvrier.entity.Rating;
import sn.samaouvrier.entity.Request;
import sn.samaouvrier.entity.WorkerProfile;
import sn.samaouvrier.enums.MissionStatus;
import sn.samaouvrier.enums.RequestStatus;
import sn.samaouvrier.exception.BusinessException;
import sn.samaouvrier.exception.ResourceNotFoundException;
import sn.samaouvrier.exception.UnauthorizedException;
import sn.samaouvrier.mapper.MissionMapper;
import sn.samaouvrier.repository.MissionRepository;
import sn.samaouvrier.repository.RatingRepository;
import sn.samaouvrier.repository.RequestRepository;
import sn.samaouvrier.repository.WorkerProfileRepository;
import sn.samaouvrier.util.SecurityUtils;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class MissionService {

    private final MissionRepository       missionRepository;
    private final RequestRepository       requestRepository;
    private final WorkerProfileRepository workerProfileRepository;
    private final RatingRepository        ratingRepository;
    private final MissionMapper           missionMapper;

    public List<MissionResponse> getMissionsAsClient() {
        Long clientId = SecurityUtils.getCurrentUserId();
        return missionRepository.findByClientId(clientId)
                .stream().map(missionMapper::toResponse).toList();
    }

    public List<MissionResponse> getMissionsAsWorker() {
        Long workerId = SecurityUtils.getCurrentUserId();
        return missionRepository.findByWorkerId(workerId)
                .stream().map(missionMapper::toResponse).toList();
    }

    public MissionResponse getMissionById(Long missionId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Mission mission = missionRepository.findByIdWithDetails(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("Mission", missionId));
        boolean isAdmin = SecurityContextHolder.getContext().getAuthentication()
                .getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin) {
            boolean isParticipant = mission.getClient().getId().equals(currentUserId)
                    || mission.getWorker().getId().equals(currentUserId);
            if (!isParticipant) {
                throw new UnauthorizedException("Vous n'avez pas accès à cette mission.");
            }
        }
        return missionMapper.toResponse(mission);
    }

    public PageResponse<MissionResponse> getAllForAdmin(Pageable pageable) {
        return PageResponse.of(
                missionRepository.findAllForAdmin(pageable).map(missionMapper::toResponse)
        );
    }

    // GET /missions/worker/completed - historique paginé des missions terminées de
    // l'ouvrier connecté, avec l'avis reçu (s'il existe) rattaché à chaque mission.
    public PageResponse<MissionResponse> getCompletedMissionsForWorker(
            Pageable pageable, Instant from, Instant to, Integer minRating, boolean unratedOnly
    ) {
        Long workerId = SecurityUtils.getCurrentUserId();
        Page<Mission> missions = missionRepository.findCompletedByWorker(
                workerId, MissionStatus.COMPLETED, from, to, minRating, unratedOnly, pageable
        );

        List<MissionResponse> content = missions.getContent().stream()
                .map(missionMapper::toResponse).toList();

        List<Long> missionIds = content.stream().map(MissionResponse::getId).toList();
        Map<Long, Rating> ratingsByMissionId = ratingRepository.findByMissionIdIn(missionIds).stream()
                .collect(Collectors.toMap(r -> r.getMission().getId(), Function.identity()));

        content.forEach(mr -> {
            Rating rating = ratingsByMissionId.get(mr.getId());
            if (rating != null) {
                mr.setRatingValue(rating.getRating());
                mr.setRatingComment(rating.getComment());
                mr.setRatingCreatedAt(rating.getCreatedAt());
            }
        });

        return PageResponse.of(new PageImpl<>(content, pageable, missions.getTotalElements()));
    }

    @Transactional
    public MissionResponse startMission(Long missionId) {
        Mission mission = getOwnedMissionAsWorker(missionId);
        if (mission.getStatus() != MissionStatus.PENDING) {
            throw new BusinessException("Seule une mission en attente peut être démarrée.");
        }
        mission.setStatus(MissionStatus.STARTED);
        mission.setStartedAt(Instant.now());
        updateRequestStatus(mission.getRequest(), RequestStatus.IN_PROGRESS);
        MissionResponse response = missionMapper.toResponse(missionRepository.save(mission));
        syncWorkerAvailability(mission.getWorker().getId());
        return response;
    }

    @Transactional
    public MissionResponse completeMission(Long missionId) {
        Mission mission = getOwnedMissionAsWorker(missionId);
        if (mission.getStatus() != MissionStatus.STARTED) {
            throw new BusinessException("Seule une mission démarrée peut être marquée comme terminée.");
        }
        mission.setStatus(MissionStatus.COMPLETED);
        mission.setCompletedAt(Instant.now());
        updateRequestStatus(mission.getRequest(), RequestStatus.CLOSED);
        MissionResponse response = missionMapper.toResponse(missionRepository.save(mission));
        syncWorkerAvailability(mission.getWorker().getId());
        return response;
    }

    @Transactional
    public MissionResponse cancelMission(Long missionId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Mission mission = missionRepository.findByIdWithDetails(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("Mission", missionId));

        boolean isWorker = mission.getWorker().getId().equals(currentUserId);
        boolean isClient = mission.getClient().getId().equals(currentUserId);

        if (!isWorker && !isClient) {
            throw new UnauthorizedException("Vous n'êtes pas autorisé à annuler cette mission.");
        }
        if (mission.getStatus() == MissionStatus.COMPLETED || mission.getStatus() == MissionStatus.CANCELLED) {
            throw new BusinessException("La mission ne peut pas être annulée (statut : " + mission.getStatus() + ").");
        }

        mission.setStatus(MissionStatus.CANCELLED);
        mission.setCancelledAt(Instant.now());
        updateRequestStatus(mission.getRequest(), RequestStatus.OPEN);
        MissionResponse response = missionMapper.toResponse(missionRepository.save(mission));
        syncWorkerAvailability(mission.getWorker().getId());
        return response;
    }

    private Mission getOwnedMissionAsWorker(Long missionId) {
        Long workerId = SecurityUtils.getCurrentUserId();
        Mission mission = missionRepository.findByIdWithDetails(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("Mission", missionId));
        if (!mission.getWorker().getId().equals(workerId)) {
            throw new UnauthorizedException("Cette mission ne vous est pas assignée.");
        }
        return mission;
    }

    private void updateRequestStatus(Request request, RequestStatus status) {
        request.setStatus(status);
        requestRepository.save(request);
    }

    // Recalcule la disponibilité de l'ouvrier à partir de ses missions réellement
    // en cours (STARTED) : un ouvrier en mission ne doit pas apparaître comme
    // disponible ni pouvoir recevoir de nouvelle demande (voir ProposalService).
    // On recalcule plutôt que d'inverser bêtement le booléen, pour rester correct
    // même si l'ouvrier a d'autres missions STARTED en parallèle.
    private void syncWorkerAvailability(Long workerId) {
        WorkerProfile wp = workerProfileRepository.findById(workerId).orElse(null);
        if (wp == null) return;
        boolean hasActiveMission = missionRepository.existsByWorkerIdAndStatus(workerId, MissionStatus.STARTED);
        wp.setAvailable(!hasActiveMission);
        workerProfileRepository.save(wp);
    }
}
