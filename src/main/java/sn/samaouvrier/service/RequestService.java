package sn.samaouvrier.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import sn.samaouvrier.dto.request.CreateRequestDto;
import sn.samaouvrier.dto.request.UpdateRequestDto;
import sn.samaouvrier.dto.response.PageResponse;
import sn.samaouvrier.dto.response.RequestResponse;
import sn.samaouvrier.entity.Request;
import sn.samaouvrier.entity.RequestPhoto;
import sn.samaouvrier.entity.User;
import sn.samaouvrier.enums.ProposalStatus;
import sn.samaouvrier.enums.RequestStatus;
import sn.samaouvrier.enums.VerificationStatus;
import sn.samaouvrier.exception.BusinessException;
import sn.samaouvrier.exception.ResourceNotFoundException;
import sn.samaouvrier.exception.UnauthorizedException;
import sn.samaouvrier.entity.WorkerProfile;
import sn.samaouvrier.mapper.RequestMapper;
import sn.samaouvrier.repository.MissionRepository;
import sn.samaouvrier.repository.ProposalRepository;
import sn.samaouvrier.repository.RequestRepository;
import sn.samaouvrier.repository.UserRepository;
import sn.samaouvrier.repository.WorkerProfileRepository;
import sn.samaouvrier.util.SecurityUtils;

import java.time.Instant;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class RequestService {

    private final RequestRepository       requestRepository;
    private final UserRepository          userRepository;
    private final CloudinaryService       cloudinaryService;
    private final RequestMapper           requestMapper;
    private final MetierService           metierService;
    private final ProposalRepository      proposalRepository;
    private final MissionRepository       missionRepository;
    private final WorkerProfileRepository workerProfileRepository;
    private final EmailService            emailService;

    @Transactional
    public RequestResponse createRequest(CreateRequestDto dto) {
        metierService.validateMetierExists(dto.getMetier());

        Long clientId = SecurityUtils.getCurrentUserId();
        User client = userRepository.findById(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Client", clientId));

        Request request = Request.builder()
                .client(client)
                .metier(dto.getMetier())
                .ville(dto.getVille())
                .adresse(dto.getAdresse())
                .description(dto.getDescription())
                .budget(dto.getBudget())
                .urgency(dto.getUrgency())
                .status(RequestStatus.OPEN)
                .build();

        if (dto.getPhoto() != null && !dto.getPhoto().isEmpty()) {
            String photoUrl = cloudinaryService.upload(dto.getPhoto(), "samaouvrier/requests");
            request.addPhoto(photoUrl);
        }

        request = requestRepository.save(request);

        sendNewRequestEmailsAfterCommit(request, client);

        return requestMapper.toResponse(request);
    }

    private void sendNewRequestEmailsAfterCommit(Request request, User client) {
        String metier = request.getMetier();
        String ville  = request.getVille();
        List<WorkerProfile> matchingWorkers = workerProfileRepository.findMatchingAvailableWorkers(
                metier, ville, VerificationStatus.APPROVED);

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                emailService.send(client.getEmail(), client.getNom(), "Votre demande a bien été enregistrée",
                        "<p>Bonjour " + client.getNom() + ",</p>" +
                        "<p>Votre demande (" + metier + " à " + ville + ") a bien été enregistrée.</p>" +
                        "<p>Vous recevrez un email dès qu'un ouvrier vous fera une proposition.</p>" +
                        "<p>L'équipe Sama Ouvrier</p>");

                for (WorkerProfile wp : matchingWorkers) {
                    User worker = wp.getUser();
                    emailService.send(worker.getEmail(), worker.getNom(), "Nouvelle demande disponible près de chez vous",
                            "<p>Bonjour " + worker.getNom() + ",</p>" +
                            "<p>Une nouvelle demande de type \"" + metier + "\" vient d'être publiée à " + ville + ".</p>" +
                            "<p>Connectez-vous à Sama Ouvrier pour la consulter et proposer vos services.</p>" +
                            "<p>L'équipe Sama Ouvrier</p>");
                }
            }
        });
    }

    public List<RequestResponse> getMyRequests() {
        Long clientId = SecurityUtils.getCurrentUserId();
        return requestRepository.findByClientIdOrderByCreatedAtDesc(clientId)
                .stream().map(requestMapper::toResponse).toList();
    }

    public List<RequestResponse> getAvailableForWorker(String metier, String ville) {
        return requestRepository.findAvailableForWorker(
                        metier, ville, Set.of(RequestStatus.OPEN, RequestStatus.PROPOSALS_SENT))
                .stream().map(requestMapper::toResponse).toList();
    }

    public PageResponse<RequestResponse> getAllForAdmin(Pageable pageable) {
        return PageResponse.of(
                requestRepository.findAllForAdmin(pageable).map(requestMapper::toResponse)
        );
    }

    @Transactional
    public RequestResponse updateRequest(Long requestId, UpdateRequestDto dto) {
        Request request = getOwnedRequest(requestId);
        if (request.getStatus() != RequestStatus.OPEN) {
            throw new BusinessException("Seule une demande avec le statut OPEN peut être modifiée.");
        }
        if (dto.getDescription() != null) request.setDescription(dto.getDescription());
        if (dto.getBudget()      != null) request.setBudget(dto.getBudget());
        if (dto.getUrgency()     != null) request.setUrgency(dto.getUrgency());
        return requestMapper.toResponse(requestRepository.save(request));
    }

    @Transactional
    public RequestResponse cancelRequest(Long requestId) {
        Request request = getOwnedRequest(requestId);
        if (request.getStatus() == RequestStatus.CANCELLED) {
            throw new BusinessException("La demande est déjà annulée.");
        }
        if (request.getStatus() == RequestStatus.CLOSED) {
            throw new BusinessException("Impossible d'annuler une demande clôturée.");
        }
        request.setStatus(RequestStatus.CANCELLED);
        request.setCancelledAt(Instant.now());
        return requestMapper.toResponse(requestRepository.save(request));
    }

    @Transactional
    public void deleteRequest(Long requestId) {
        Request request = getOwnedRequest(requestId);
        if (request.getStatus() != RequestStatus.OPEN && request.getStatus() != RequestStatus.CANCELLED) {
            throw new BusinessException("Impossible de supprimer une demande en cours de traitement.");
        }
        // Une demande ayant donné lieu à une mission (même annulée depuis) ou à une
        // proposition acceptée porte un historique métier réel : elle ne doit jamais
        // être supprimée, sous peine de violer la contrainte de clé étrangère
        // missions.request_id / de perdre cet historique.
        if (missionRepository.existsByRequestId(requestId)
                || proposalRepository.existsByRequestIdAndStatus(requestId, ProposalStatus.ACCEPTED)) {
            throw new BusinessException(
                    "Impossible de supprimer une demande ayant fait l'objet d'une proposition acceptée ou d'une mission.");
        }
        // Les propositions restantes (PENDING, REJECTED, WITHDRAWN, EXPIRED) n'ont
        // aucune valeur métier une fois la demande fermée : elles peuvent être
        // supprimées avant la demande pour respecter la contrainte de clé étrangère
        // proposals.request_id (pas de cascade au niveau base ni JPA, par choix : on
        // ne veut pas qu'une suppression de demande puisse silencieusement emporter
        // une proposition acceptée).
        proposalRepository.deleteAuthorizedByRequestId(requestId, ProposalStatus.ACCEPTED);

        // Copie des URLs avant suppression : une fois l'entité supprimée, on ne
        // peut plus se fier à request.getPhotos() (et le rollback éventuel de la
        // transaction ne doit pas être impacté par un appel réseau Cloudinary).
        List<String> photoUrls = request.getPhotos().stream().map(RequestPhoto::getPhotoUrl).toList();

        requestRepository.delete(request);

        // Cloudinary n'est pas transactionnel avec la base : si on supprimait les
        // fichiers avant le commit et qu'un rollback survenait ensuite, la demande
        // resterait en base avec des photos déjà détruites côté Cloudinary. On ne
        // déclenche donc le nettoyage qu'après le commit effectif — le seul risque
        // résiduel (fichier orphelin si l'appel Cloudinary échoue après un commit
        // réussi) est journalisé pour un nettoyage manuel, préférable à des
        // références cassées en base.
        if (!photoUrls.isEmpty()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deletePhotosFromCloudinary(requestId, photoUrls);
                }
            });
        }
    }

    private void deletePhotosFromCloudinary(Long requestId, List<String> photoUrls) {
        for (String photoUrl : photoUrls) {
            try {
                cloudinaryService.delete(photoUrl);
            } catch (Exception e) {
                log.error("[RequestService] Échec de suppression Cloudinary pour la demande {} (url={}) : {}",
                        requestId, photoUrl, e.getMessage());
            }
        }
    }

    @Transactional
    public void updateStatus(Long requestId, RequestStatus status) {
        Request request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Demande", requestId));
        request.setStatus(status);
        requestRepository.save(request);
    }

    private Request getOwnedRequest(Long requestId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Request request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Demande", requestId));
        if (!request.getClient().getId().equals(currentUserId)) {
            throw new UnauthorizedException("Vous n'êtes pas propriétaire de cette demande.");
        }
        return request;
    }
}
