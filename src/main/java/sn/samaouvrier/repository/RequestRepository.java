package sn.samaouvrier.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import sn.samaouvrier.entity.Request;

import java.util.List;

public interface RequestRepository extends JpaRepository<Request, Long> {

    // Demandes d'un client
    List<Request> findByClientIdOrderByCreatedAtDesc(Long clientId);

    // Demandes visibles par un ouvrier (son métier + sa ville, statuts OPEN ou PROPOSALS_SENT)
    @Query("""
        SELECT r FROM Request r
        WHERE r.metier = :metier
          AND r.ville  = :ville
          AND r.status IN :statuses
        ORDER BY r.createdAt DESC
        """)
    List<Request> findAvailableForWorker(
            @Param("metier")   String metier,
            @Param("ville")    String ville,
            @Param("statuses") java.util.Collection<sn.samaouvrier.enums.RequestStatus> statuses
    );

    // Admin : toutes les demandes paginées — JOIN FETCH client pour éviter le N+1 sur clientNom.
    // La pagination SQL reste correcte car @ManyToOne ne produit pas de lignes dupliquées.
    // countQuery séparé : pas besoin du JOIN pour compter.
    @Query(
        value = "SELECT r FROM Request r JOIN FETCH r.client ORDER BY r.createdAt DESC",
        countQuery = "SELECT count(r) FROM Request r"
    )
    Page<Request> findAllForAdmin(Pageable pageable);
}
