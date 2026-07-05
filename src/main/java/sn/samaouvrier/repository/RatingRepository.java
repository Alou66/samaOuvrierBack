package sn.samaouvrier.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import sn.samaouvrier.entity.Rating;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RatingRepository extends JpaRepository<Rating, Long> {

    List<Rating> findByWorkerId(Long workerId);

    Optional<Rating> findByMissionId(Long missionId);

    // GET /missions/worker/completed — récupère en une passe les avis des missions
    // d'une page, pour les rattacher à chaque MissionResponse (cf. MissionService).
    List<Rating> findByMissionIdIn(Collection<Long> missionIds);

    boolean existsByMissionId(Long missionId);

    // GET /ratings/my (client) — évite le N+1 : RatingMapper accède à worker.nom
    // et client.nom (champs complets, pas seulement les IDs).
    @Query("""
        SELECT r FROM Rating r
        JOIN FETCH r.worker
        JOIN FETCH r.client
        WHERE r.client.id = :clientId
        """)
    List<Rating> findByClientId(@Param("clientId") Long clientId);

    // Admin — charge worker et client en une passe pour éviter les 2N+1 dans RatingMapper.
    // ratingMapper.toResponse accède à worker.nom et client.nom (champs complets, pas des IDs).
    // countQuery séparé : les JOINs ne sont pas nécessaires pour compter.
    @Query(
        value = """
            SELECT r FROM Rating r
            JOIN FETCH r.worker
            JOIN FETCH r.client
            ORDER BY r.createdAt DESC
            """,
        countQuery = "SELECT count(r) FROM Rating r"
    )
    Page<Rating> findAllForAdmin(Pageable pageable);
}
