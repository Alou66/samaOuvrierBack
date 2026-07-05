package sn.samaouvrier.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import sn.samaouvrier.entity.Mission;
import sn.samaouvrier.enums.MissionStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MissionRepository extends JpaRepository<Mission, Long> {

    // GET /missions/my (client) — charge toutes les associations en une passe
    @Query("""
        SELECT m FROM Mission m
        JOIN FETCH m.request
        LEFT JOIN FETCH m.proposal
        JOIN FETCH m.client
        JOIN FETCH m.worker
        WHERE m.client.id = :clientId
        ORDER BY m.acceptedAt DESC
        """)
    List<Mission> findByClientId(@Param("clientId") Long clientId);

    // GET /missions/my (worker) — charge toutes les associations en une passe
    @Query("""
        SELECT m FROM Mission m
        JOIN FETCH m.request
        LEFT JOIN FETCH m.proposal
        JOIN FETCH m.client
        JOIN FETCH m.worker
        WHERE m.worker.id = :workerId
        ORDER BY m.acceptedAt DESC
        """)
    List<Mission> findByWorkerId(@Param("workerId") Long workerId);

    // GET /missions (admin) — JOIN FETCH sur @ManyToOne : pas de produit cartésien,
    // la pagination SQL reste correcte. countQuery séparé pour éviter les JOINs inutiles.
    @Query(
        value = """
            SELECT m FROM Mission m
            JOIN FETCH m.request
            LEFT JOIN FETCH m.proposal
            JOIN FETCH m.client
            JOIN FETCH m.worker
            ORDER BY m.acceptedAt DESC
            """,
        countQuery = "SELECT count(m) FROM Mission m"
    )
    Page<Mission> findAllForAdmin(Pageable pageable);

    // GET /missions/worker/completed — historique paginé et filtrable des missions
    // terminées d'un ouvrier (période sur completedAt, note reçue). Le filtre de note
    // s'appuie sur Rating (relation 1-1 côté Rating, cf. entity/Rating.java) via EXISTS,
    // donc reste correct avec la pagination SQL. countQuery séparé sans les JOIN FETCH
    // (inutiles pour compter).
    @Query(
        value = """
            SELECT m FROM Mission m
            JOIN FETCH m.request
            LEFT JOIN FETCH m.proposal
            JOIN FETCH m.client
            JOIN FETCH m.worker
            WHERE m.worker.id = :workerId
              AND m.status = :status
              AND (CAST(:from AS timestamp) IS NULL OR m.completedAt >= :from)
              AND (CAST(:to AS timestamp) IS NULL OR m.completedAt < :to)
              AND (:unratedOnly = false OR NOT EXISTS (SELECT 1 FROM Rating r WHERE r.mission = m))
              AND (CAST(:minRating AS integer) IS NULL OR EXISTS (SELECT 1 FROM Rating r WHERE r.mission = m AND r.rating >= :minRating))
            ORDER BY m.completedAt DESC
            """,
        countQuery = """
            SELECT count(m) FROM Mission m
            WHERE m.worker.id = :workerId
              AND m.status = :status
              AND (CAST(:from AS timestamp) IS NULL OR m.completedAt >= :from)
              AND (CAST(:to AS timestamp) IS NULL OR m.completedAt < :to)
              AND (:unratedOnly = false OR NOT EXISTS (SELECT 1 FROM Rating r WHERE r.mission = m))
              AND (CAST(:minRating AS integer) IS NULL OR EXISTS (SELECT 1 FROM Rating r WHERE r.mission = m AND r.rating >= :minRating))
            """
    )
    Page<Mission> findCompletedByWorker(
            @Param("workerId") Long workerId,
            @Param("status") MissionStatus status,
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("minRating") Integer minRating,
            @Param("unratedOnly") boolean unratedOnly,
            Pageable pageable
    );

    // Pour les mutations (start / complete / cancel) : charge request, proposal,
    // client et worker en une seule requête pour éviter les N+1 dans toResponse().
    @Query("""
        SELECT m FROM Mission m
        JOIN FETCH m.request
        LEFT JOIN FETCH m.proposal
        JOIN FETCH m.client
        JOIN FETCH m.worker
        WHERE m.id = :id
        """)
    Optional<Mission> findByIdWithDetails(@Param("id") Long id);

    boolean existsByRequestIdAndStatusIn(Long requestId, List<MissionStatus> statuses);

    boolean existsByRequestId(Long requestId);

    boolean existsByWorkerIdAndStatus(Long workerId, MissionStatus status);
}
