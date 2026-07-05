package sn.samaouvrier.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import sn.samaouvrier.entity.WorkerProfile;
import sn.samaouvrier.enums.VerificationStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface WorkerProfileRepository extends JpaRepository<WorkerProfile, Long> {

    // Recherche publique : ouvriers approuvés, filtrés par métier et/ou ville
    @Query("""
        SELECT wp FROM WorkerProfile wp
        JOIN FETCH wp.user u
        WHERE wp.verificationStatus = :status
          AND u.isSuspended = false
          AND (:metier IS NULL OR wp.metier = :metier)
          AND (:ville  IS NULL OR u.ville  = :ville)
          AND (:isAvailable IS NULL OR wp.isAvailable = :isAvailable)
          AND (:noteMin IS NULL OR wp.note >= :noteMin)
        """)
    Page<WorkerProfile> findApprovedWorkers(
            @Param("status")      VerificationStatus status,
            @Param("metier")      String metier,
            @Param("ville")       String ville,
            @Param("isAvailable") Boolean isAvailable,
            @Param("noteMin")     BigDecimal noteMin,
            Pageable pageable
    );

    // Requête admin : liste complète avec filtres métier, ville et statut de vérification
    // Note : le "IS NULL" isolé sur :verificationStatus doit être casté (CAST(... AS string))
    // sinon Postgres ne peut pas déterminer le type du paramètre pour ce type ENUM natif
    // ("could not determine data type of parameter") quand aucun filtre n'est fourni.
    @Query("""
        SELECT wp FROM WorkerProfile wp
        JOIN FETCH wp.user u
        WHERE (:metier IS NULL OR wp.metier = :metier)
          AND (:ville  IS NULL OR u.ville   = :ville)
          AND (CAST(:verificationStatus AS string) IS NULL OR wp.verificationStatus = :verificationStatus)
        """)
    Page<WorkerProfile> findAllForAdmin(
            @Param("metier")             String metier,
            @Param("ville")              String ville,
            @Param("verificationStatus") VerificationStatus verificationStatus,
            Pageable pageable
    );

    // Recalcul note après ajout/suppression d'un avis
    @Modifying
    @Query("""
        UPDATE WorkerProfile wp
        SET wp.note = (
            SELECT COALESCE(AVG(CAST(r.rating AS double)), 0)
            FROM Rating r WHERE r.worker.id = :workerId
        ),
        wp.ratingCount = (
            SELECT COUNT(r) FROM Rating r WHERE r.worker.id = :workerId
        )
        WHERE wp.id = :workerId
        """)
    void recalculateNote(@Param("workerId") Long workerId);

    Optional<WorkerProfile> findByUserEmail(String email);

    // Ouvriers à notifier lorsqu'une nouvelle demande correspondant à leur métier
    // et leur ville est publiée : approuvés, disponibles, non suspendus.
    @Query("""
        SELECT wp FROM WorkerProfile wp
        JOIN FETCH wp.user u
        WHERE wp.verificationStatus = sn.samaouvrier.enums.VerificationStatus.APPROVED
          AND wp.isAvailable = true
          AND u.isSuspended = false
          AND wp.metier = :metier
          AND u.ville = :ville
        """)
    List<WorkerProfile> findMatchingAvailableWorkers(@Param("metier") String metier, @Param("ville") String ville);
}
