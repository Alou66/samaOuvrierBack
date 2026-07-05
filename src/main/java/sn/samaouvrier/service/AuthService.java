package sn.samaouvrier.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import sn.samaouvrier.dto.request.LoginRequest;
import sn.samaouvrier.dto.request.RegisterClientRequest;
import sn.samaouvrier.dto.request.RegisterWorkerRequest;
import sn.samaouvrier.dto.response.AuthResponse;
import sn.samaouvrier.entity.User;
import sn.samaouvrier.entity.WorkerProfile;
import sn.samaouvrier.enums.Role;
import sn.samaouvrier.enums.VerificationStatus;
import sn.samaouvrier.exception.BusinessException;
import sn.samaouvrier.exception.ConflictException;
import sn.samaouvrier.mapper.UserMapper;
import sn.samaouvrier.repository.UserRepository;
import sn.samaouvrier.repository.WorkerProfileRepository;
import sn.samaouvrier.security.JwtService;
import sn.samaouvrier.util.PhoneUtils;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository          userRepository;
    private final WorkerProfileRepository workerProfileRepository;
    private final PasswordEncoder         passwordEncoder;
    private final JwtService              jwtService;
    private final CloudinaryService       cloudinaryService;
    private final UserMapper              userMapper;
    private final MetierService           metierService;
    private final CityService             cityService;
    private final EmailService            emailService;

    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByEmail(req.getEmail())
                .orElseThrow(() -> new BusinessException("Aucun compte trouvé avec cet email.", HttpStatus.UNAUTHORIZED));

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new BusinessException("Mot de passe incorrect.", HttpStatus.UNAUTHORIZED);
        }

        if (user.isSuspended()) {
            String msg = "Votre compte a été suspendu.";
            if (user.getSuspensionReason() != null) {
                msg += " Motif : \"" + user.getSuspensionReason() + "\"";
            }
            throw new BusinessException(msg, HttpStatus.FORBIDDEN);
        }

        WorkerProfile wp = null;
        if (user.getRole() == Role.WORKER) {
            wp = workerProfileRepository.findById(user.getId()).orElseThrow();
            if (wp.getVerificationStatus() == VerificationStatus.PENDING) {
                throw new BusinessException(
                        "Votre dossier est en cours de vérification. Vous serez contacté une fois approuvé.",
                        HttpStatus.FORBIDDEN
                );
            }
            if (wp.getVerificationStatus() == VerificationStatus.REJECTED) {
                String msg = "Votre dossier n'a pas été approuvé.";
                if (wp.getRejectionReason() != null) {
                    msg += " Motif : \"" + wp.getRejectionReason() + "\"";
                }
                throw new BusinessException(msg, HttpStatus.FORBIDDEN);
            }
        }

        return AuthResponse.builder()
                .token(jwtService.generateToken(user))
                .user(userMapper.toFullResponse(user, wp))
                .build();
    }

    @Transactional
    public AuthResponse registerClient(RegisterClientRequest req) {
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new ConflictException("Un compte existe déjà avec cet email.");
        }

        String telephone = PhoneUtils.normalize(req.getTelephone());
        if (userRepository.existsByTelephone(telephone)) {
            throw new ConflictException("Un compte existe déjà avec ce numéro de téléphone.");
        }

        User user = User.builder()
                .nom(req.getNom())
                .email(req.getEmail())
                .telephone(telephone)
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .ville(req.getVille())
                .role(Role.CLIENT)
                .build();

        user = userRepository.save(user);

        sendWelcomeEmailAfterCommit(user.getEmail(), user.getNom());

        return AuthResponse.builder()
                .token(jwtService.generateToken(user))
                .user(userMapper.toResponse(user))
                .build();
    }

    @Transactional
    public void registerWorker(RegisterWorkerRequest req) {
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new ConflictException("Un compte existe déjà avec cet email.");
        }

        String telephone = PhoneUtils.normalize(req.getTelephone());
        if (userRepository.existsByTelephone(telephone)) {
            throw new ConflictException("Un compte existe déjà avec ce numéro de téléphone.");
        }

        metierService.validateMetierExists(req.getMetier());
        cityService.validateCityExists(req.getVille());

        if (req.getPieceIdentiteRecto() == null || req.getPieceIdentiteRecto().isEmpty()) {
            throw new BusinessException("La photo recto de votre pièce d'identité est obligatoire.");
        }
        if (req.getPieceIdentiteVerso() == null || req.getPieceIdentiteVerso().isEmpty()) {
            throw new BusinessException("La photo verso de votre pièce d'identité est obligatoire.");
        }

        // Les uploads Cloudinary précèdent l'écriture en base (on ne veut pas de
        // ligne WorkerProfile sans documents), mais Cloudinary et PostgreSQL ne
        // partagent aucune transaction distribuée : un upload réussi ne peut pas
        // être annulé par un rollback DB. On trace donc chaque upload au fur et à
        // mesure et on enregistre une compensation (best effort) qui se déclenche
        // si la transaction finit par échouer — y compris un échec survenant après
        // le retour de cette méthode, au moment du commit (contrainte différée,
        // perte de connexion...), qu'un simple try/catch autour de ce bloc ne
        // pourrait pas intercepter.
        List<String> uploadedUrls = new ArrayList<>();
        registerCloudinaryCompensation(req.getEmail(), uploadedUrls);

        String photoProfilUrl        = uploadTracked(req.getPhotoProfil(),        "samaouvrier/workers/photos",    uploadedUrls);
        String pieceIdentiteRectoUrl = uploadTracked(req.getPieceIdentiteRecto(), "samaouvrier/workers/documents", uploadedUrls);
        String pieceIdentiteVersoUrl = uploadTracked(req.getPieceIdentiteVerso(), "samaouvrier/workers/documents", uploadedUrls);
        String certificatUrl         = uploadTracked(req.getCertificat(),         "samaouvrier/workers/documents", uploadedUrls);

        User user = User.builder()
                .nom(req.getNom())
                .email(req.getEmail())
                .telephone(telephone)
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .ville(req.getVille())
                .role(Role.WORKER)
                .photoProfilUrl(photoProfilUrl)
                .build();

        user = userRepository.save(user);

        WorkerProfile profile = WorkerProfile.builder()
                .user(user)
                .metier(req.getMetier())
                .description(req.getDescription())
                .yearsOfExperience(req.getYearsOfExperience())
                .verificationStatus(VerificationStatus.PENDING)
                .pieceIdentiteRectoUrl(pieceIdentiteRectoUrl)
                .pieceIdentiteVersoUrl(pieceIdentiteVersoUrl)
                .certificatUrl(certificatUrl)
                .languages(new ArrayList<>())
                .build();

        workerProfileRepository.save(profile);

        sendWorkerRegistrationEmailAfterCommit(user.getEmail(), user.getNom());
    }

    private void sendWelcomeEmailAfterCommit(String email, String nom) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                emailService.send(email, nom, "Bienvenue sur Sama Ouvrier",
                        "<p>Bonjour " + nom + ",</p>" +
                        "<p>Bienvenue sur Sama Ouvrier ! Votre compte a bien été créé.</p>" +
                        "<p>Vous pouvez dès maintenant publier une demande et recevoir des propositions d'ouvriers qualifiés.</p>" +
                        "<p>L'équipe Sama Ouvrier</p>");
            }
        });
    }

    private void sendWorkerRegistrationEmailAfterCommit(String email, String nom) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                emailService.send(email, nom, "Bienvenue sur Sama Ouvrier",
                        "<p>Bonjour " + nom + ",</p>" +
                        "<p>Bienvenue sur Sama Ouvrier ! Votre inscription a bien été reçue.</p>" +
                        "<p>Votre dossier est en cours de vérification par notre équipe. Vous serez notifié par email dès qu'il aura été approuvé.</p>" +
                        "<p>L'équipe Sama Ouvrier</p>");
            }
        });
    }

    private String uploadTracked(MultipartFile file, String folder, List<String> uploadedUrls) {
        String url = cloudinaryService.upload(file, folder);
        if (url != null) {
            uploadedUrls.add(url);
        }
        return url;
    }

    // Déclenche la compensation uniquement si la transaction ne se termine PAS par
    // un commit (rollback applicatif, exception au flush, échec au commit lui-même).
    // On se base sur l'issue réelle de la transaction plutôt que sur un try/catch
    // autour du bloc d'upload : ça couvre aussi les échecs qui surviennent après le
    // retour de la méthode, au moment où Spring commit effectivement la transaction.
    private void registerCloudinaryCompensation(String email, List<String> uploadedUrls) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != TransactionSynchronization.STATUS_COMMITTED && !uploadedUrls.isEmpty()) {
                    compensateCloudinaryUploads(email, uploadedUrls);
                }
            }
        });
    }

    // Sagas / compensating transaction : Cloudinary n'a pas de fournisseur de
    // ressources XA compatible avec une transaction distribuée JTA aux côtés de
    // PostgreSQL — la seule option est de défaire manuellement, après coup, ce qui
    // a été fait avant l'échec. Chaque fichier est traité indépendamment : l'échec
    // de compensation de l'un ne doit pas empêcher de tenter les autres.
    private void compensateCloudinaryUploads(String email, List<String> uploadedUrls) {
        for (String url : uploadedUrls) {
            boolean deleted = cloudinaryService.delete(url);
            if (!deleted) {
                // La compensation elle-même a échoué : le fichier reste orphelin sur
                // Cloudinary. On journalise tout ce qu'il faut pour le retrouver et le
                // supprimer manuellement (l'URL suffit à en dériver le public_id), avec
                // le contexte de l'inscription qui a échoué pour faciliter le tri.
                log.error("[AuthService] Fichier Cloudinary orphelin après échec d'inscription " +
                                "ouvrier (email={}, url={}) — nettoyage manuel requis.",
                        email, url);
            }
        }
    }
}
