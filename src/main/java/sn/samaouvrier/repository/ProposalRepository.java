package sn.samaouvrier.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import sn.samaouvrier.entity.Proposal;
import sn.samaouvrier.enums.ProposalStatus;

import java.util.List;
import java.util.Optional;

public interface ProposalRepository extends JpaRepository<Proposal, Long> {

    // ── Requêtes avec JOIN FETCH pour les endpoints de lecture ──────────────

    // GET /proposals/request/{requestId} : charge worker (nom + id) en une passe
    @Query("""
        SELECT p FROM Proposal p
        JOIN FETCH p.worker
        WHERE p.request.id = :requestId
        ORDER BY p.createdAt DESC
        """)
    List<Proposal> findByRequestIdWithWorker(@Param("requestId") Long requestId);

    // GET /proposals/my : charge request et worker en une passe
    @Query("""
        SELECT p FROM Proposal p
        JOIN FETCH p.request
        JOIN FETCH p.worker
        WHERE p.worker.id = :workerId
        ORDER BY p.createdAt DESC
        """)
    List<Proposal> findByWorkerIdWithDetails(@Param("workerId") Long workerId);

    // Pour les mutations (accept / reject / withdraw) : charge en une passe tout
    // ce que la logique métier et le mapper utilisent — request, son client (auth),
    // worker et son profil (note dans ProposalResponse).
    @Query("""
        SELECT p FROM Proposal p
        JOIN FETCH p.request r
        JOIN FETCH r.client
        JOIN FETCH p.worker w
        LEFT JOIN FETCH w.workerProfile
        WHERE p.id = :id
        """)
    Optional<Proposal> findByIdWithDetails(@Param("id") Long id);

    // ── Requêtes dérivées (gardées pour les listes) ──────────────────────────

    List<Proposal> findByRequestId(Long requestId);

    boolean existsByRequestIdAndWorkerId(Long requestId, Long workerId);

    Optional<Proposal> findByRequestIdAndWorkerId(Long requestId, Long workerId);

    // Rejette en masse toutes les propositions PENDING d'une demande sauf celle acceptée.
    // Utilise des paramètres enum pour que Hibernate utilise le bon type JDBC (NAMED_ENUM).
    @Modifying
    @Query("""
        UPDATE Proposal p
        SET p.status = :rejected
        WHERE p.request.id = :requestId
          AND p.id <> :acceptedProposalId
          AND p.status = :pending
        """)
    void rejectAllOtherPending(
            @Param("requestId")          Long requestId,
            @Param("acceptedProposalId") Long acceptedProposalId,
            @Param("rejected")           ProposalStatus rejected,
            @Param("pending")            ProposalStatus pending
    );

    long countByRequestIdAndStatus(Long requestId, ProposalStatus status);

    boolean existsByRequestIdAndStatus(Long requestId, ProposalStatus status);

    // Supprime, pour une demande donnée, uniquement les propositions "autorisées" —
    // c'est-à-dire jamais acceptées. Une proposition ACCEPTED implique toujours une
    // Mission (créée dans la même transaction que acceptProposal) : elle ne doit
    // jamais être supprimée silencieusement, sous peine de perdre l'historique
    // métier et de laisser une Mission avec une proposal_id orpheline.
    @Modifying
    @Query("""
        DELETE FROM Proposal p
        WHERE p.request.id = :requestId
          AND p.status <> :accepted
        """)
    void deleteAuthorizedByRequestId(
            @Param("requestId") Long requestId,
            @Param("accepted")  ProposalStatus accepted
    );
}
