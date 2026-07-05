package sn.samaouvrier.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.samaouvrier.dto.request.CreateRatingDto;
import sn.samaouvrier.dto.response.PageResponse;
import sn.samaouvrier.dto.response.RatingResponse;
import sn.samaouvrier.entity.Mission;
import sn.samaouvrier.entity.Rating;
import sn.samaouvrier.enums.MissionStatus;
import sn.samaouvrier.exception.BusinessException;
import sn.samaouvrier.exception.ConflictException;
import sn.samaouvrier.exception.ResourceNotFoundException;
import sn.samaouvrier.exception.UnauthorizedException;
import sn.samaouvrier.mapper.RatingMapper;
import sn.samaouvrier.repository.MissionRepository;
import sn.samaouvrier.repository.RatingRepository;
import sn.samaouvrier.repository.WorkerProfileRepository;
import sn.samaouvrier.util.SecurityUtils;

import java.util.List;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class RatingService {

    private final RatingRepository        ratingRepository;
    private final MissionRepository       missionRepository;
    private final WorkerProfileRepository workerProfileRepository;
    private final RatingMapper            ratingMapper;

    @Transactional
    public RatingResponse saveRating(CreateRatingDto dto) {
        Long clientId = SecurityUtils.getCurrentUserId();

        Mission mission = missionRepository.findById(dto.getMissionId())
                .orElseThrow(() -> new ResourceNotFoundException("Mission", dto.getMissionId()));

        if (!mission.getClient().getId().equals(clientId)) {
            throw new UnauthorizedException("Vous ne pouvez noter que vos propres missions.");
        }
        if (mission.getStatus() != MissionStatus.COMPLETED) {
            throw new BusinessException("Seule une mission terminée peut être notée.");
        }
        if (ratingRepository.existsByMissionId(dto.getMissionId())) {
            throw new ConflictException("Vous avez déjà noté cette mission.");
        }

        Rating rating = Rating.builder()
                .mission(mission)
                .worker(mission.getWorker())
                .client(mission.getClient())
                .rating(dto.getRating())
                .comment(dto.getComment())
                .build();

        rating = ratingRepository.save(rating);
        workerProfileRepository.recalculateNote(mission.getWorker().getId());

        return ratingMapper.toResponse(rating);
    }

    public List<RatingResponse> getRatingsForWorker(Long workerId) {
        return ratingRepository.findByWorkerId(workerId)
                .stream().map(ratingMapper::toResponse).toList();
    }

    public List<RatingResponse> getMyRatingsAsClient() {
        Long clientId = SecurityUtils.getCurrentUserId();
        return ratingRepository.findByClientId(clientId)
                .stream().map(ratingMapper::toResponse).toList();
    }

    public PageResponse<RatingResponse> getAllForAdmin(Pageable pageable) {
        return PageResponse.of(
                ratingRepository.findAllForAdmin(pageable).map(ratingMapper::toResponse)
        );
    }

    @Transactional
    public void deleteRating(Long ratingId) {
        Rating rating = ratingRepository.findById(ratingId)
                .orElseThrow(() -> new ResourceNotFoundException("Avis", ratingId));
        Long workerId = rating.getWorker().getId();
        ratingRepository.delete(rating);
        workerProfileRepository.recalculateNote(workerId);
    }
}
