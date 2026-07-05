package sn.samaouvrier.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import sn.samaouvrier.dto.request.RejectWorkerRequest;
import sn.samaouvrier.dto.request.SuspendRequest;
import sn.samaouvrier.dto.response.PageResponse;
import sn.samaouvrier.dto.response.UserResponse;
import sn.samaouvrier.entity.User;
import sn.samaouvrier.entity.WorkerProfile;
import sn.samaouvrier.enums.MissionStatus;
import sn.samaouvrier.enums.VerificationStatus;
import sn.samaouvrier.exception.BusinessException;
import sn.samaouvrier.exception.ResourceNotFoundException;
import sn.samaouvrier.mapper.UserMapper;
import sn.samaouvrier.repository.MissionRepository;
import sn.samaouvrier.repository.UserRepository;
import sn.samaouvrier.repository.WorkerProfileRepository;
import sn.samaouvrier.util.SecurityUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class WorkerService {

    private final UserRepository          userRepository;
    private final WorkerProfileRepository workerProfileRepository;
    private final MissionRepository       missionRepository;
    private final CloudinaryService       cloudinaryService;
    private final UserMapper              userMapper;
    private final EmailService            emailService;

    public PageResponse<UserResponse> getApprovedWorkers(
            String metier, String ville, Boolean isAvailable, BigDecimal noteMin, Pageable pageable
    ) {
        return PageResponse.of(
                workerProfileRepository.findApprovedWorkers(VerificationStatus.APPROVED, metier, ville, isAvailable, noteMin, pageable)
                        .map(wp -> userMapper.toPublicResponse(wp.getUser(), wp))
        );
    }

    public UserResponse getWorkerById(Long workerId) {
        WorkerProfile wp = workerProfileRepository.findById(workerId)
                .orElseThrow(() -> new ResourceNotFoundException("Ouvrier", workerId));
        return userMapper.toPublicResponse(wp.getUser(), wp);
    }

    @Transactional
    public UserResponse updateAvailability(boolean available) {
        Long workerId = SecurityUtils.getCurrentUserId();
        WorkerProfile wp = getProfile(workerId);
        // Une mission démarrée verrouille la disponibilité : l'ouvrier ne peut pas
        // se déclarer disponible tant qu'il n'a pas terminé ou annulé sa mission en
        // cours (voir MissionService, qui pilote ce champ automatiquement au fil du
        // cycle de vie de la mission).
        if (available && missionRepository.existsByWorkerIdAndStatus(workerId, MissionStatus.STARTED)) {
            throw new BusinessException("Vous êtes en mission : impossible de repasser disponible avant de la terminer ou de l'annuler.");
        }
        wp.setAvailable(available);
        workerProfileRepository.save(wp);
        return userMapper.toFullResponse(wp.getUser(), wp);
    }

    public PageResponse<UserResponse> getAllWorkersForAdmin(
            String metier, String ville, VerificationStatus verificationStatus, Pageable pageable
    ) {
        return PageResponse.of(
                workerProfileRepository.findAllForAdmin(metier, ville, verificationStatus, pageable)
                        .map(wp -> userMapper.toFullResponse(wp.getUser(), wp))
        );
    }

    @Transactional
    public UserResponse approveWorker(Long workerId) {
        WorkerProfile wp = getProfile(workerId);
        if (wp.getVerificationStatus() == VerificationStatus.APPROVED) {
            throw new BusinessException("Cet ouvrier est déjà approuvé.");
        }
        wp.setVerificationStatus(VerificationStatus.APPROVED);
        wp.setVerified(true);
        wp.setRejectionReason(null);
        workerProfileRepository.save(wp);

        sendApprovalEmailAfterCommit(wp.getUser().getEmail(), wp.getUser().getNom());

        return userMapper.toFullResponse(wp.getUser(), wp);
    }

    @Transactional
    public UserResponse rejectWorker(Long workerId, RejectWorkerRequest req) {
        WorkerProfile wp = getProfile(workerId);

        // Les documents d'identité (recto/verso + certificat) — pas la photo de
        // profil, qui n'est pas un document d'identité et reste valable.
        List<String> documentUrls = Stream.of(
                        wp.getPieceIdentiteRectoUrl(),
                        wp.getPieceIdentiteVersoUrl(),
                        wp.getCertificatUrl())
                .filter(Objects::nonNull)
                .toList();

        wp.setVerificationStatus(VerificationStatus.REJECTED);
        wp.setVerified(false);
        wp.setRejectionReason(req.getReason());
        // On efface aussi les références en base : sans ça, le profil continuerait
        // à pointer vers des fichiers Cloudinary qui n'existeront plus une fois le
        // nettoyage effectué (liens cassés dans l'admin, incohérence DB/Cloudinary).
        wp.setPieceIdentiteRectoUrl(null);
        wp.setPieceIdentiteVersoUrl(null);
        wp.setCertificatUrl(null);
        workerProfileRepository.save(wp);

        // Comme pour la suppression d'une demande : la suppression Cloudinary n'est
        // déclenchée qu'après le commit effectif de cette transaction. Si on
        // supprimait les fichiers avant et que la transaction (mise à jour du
        // statut + nettoyage des URLs) échouait ensuite, le profil resterait en
        // PENDING/APPROVED tout en pointant vers des documents déjà détruits. En
        // supprimant après coup, le pire cas résiduel est un fichier Cloudinary
        // orphelin si l'appel échoue après un commit réussi — journalisé pour
        // nettoyage manuel, sans jamais exposer de lien cassé côté base.
        if (!documentUrls.isEmpty()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteDocumentsFromCloudinary(workerId, documentUrls);
                }
            });
        }

        sendRejectionEmailAfterCommit(wp.getUser().getEmail(), wp.getUser().getNom(), req.getReason());

        return userMapper.toFullResponse(wp.getUser(), wp);
    }

    private void sendApprovalEmailAfterCommit(String email, String nom) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                emailService.send(email, nom, "Votre dossier a été approuvé",
                        "<p>Bonjour " + nom + ",</p>" +
                        "<p>Bonne nouvelle : votre dossier ouvrier vient d'être approuvé par notre équipe.</p>" +
                        "<p>Vous pouvez désormais vous connecter et recevoir des demandes de clients.</p>" +
                        "<p>L'équipe Sama Ouvrier</p>");
            }
        });
    }

    private void sendRejectionEmailAfterCommit(String email, String nom, String reason) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                emailService.send(email, nom, "Votre dossier n'a pas été approuvé",
                        "<p>Bonjour " + nom + ",</p>" +
                        "<p>Nous sommes désolés de vous informer que votre dossier ouvrier n'a pas été approuvé.</p>" +
                        (reason != null ? "<p>Motif : \"" + reason + "\"</p>" : "") +
                        "<p>L'équipe Sama Ouvrier</p>");
            }
        });
    }

    private void deleteDocumentsFromCloudinary(Long workerId, List<String> documentUrls) {
        for (String documentUrl : documentUrls) {
            try {
                cloudinaryService.delete(documentUrl);
            } catch (Exception e) {
                log.error("[WorkerService] Échec de suppression Cloudinary pour l'ouvrier {} (url={}) : {}",
                        workerId, documentUrl, e.getMessage());
            }
        }
    }

    @Transactional
    public UserResponse suspendWorker(Long workerId, SuspendRequest req) {
        User user = getUser(workerId);
        if (user.isSuspended()) {
            throw new BusinessException("Cet ouvrier est déjà suspendu.");
        }
        user.setSuspended(true);
        user.setSuspensionReason(req.getReason());
        userRepository.save(user);
        WorkerProfile wp = workerProfileRepository.findById(workerId).orElse(null);
        return userMapper.toFullResponse(user, wp);
    }

    @Transactional
    public UserResponse unsuspendWorker(Long workerId) {
        User user = getUser(workerId);
        user.setSuspended(false);
        user.setSuspensionReason(null);
        userRepository.save(user);
        WorkerProfile wp = workerProfileRepository.findById(workerId).orElse(null);
        return userMapper.toFullResponse(user, wp);
    }

    private WorkerProfile getProfile(Long workerId) {
        return workerProfileRepository.findById(workerId)
                .orElseThrow(() -> new ResourceNotFoundException("Ouvrier", workerId));
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", userId));
    }
}
