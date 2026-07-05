package sn.samaouvrier.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import sn.samaouvrier.entity.User;
import sn.samaouvrier.enums.Role;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByTelephone(String telephone);

    long countByRole(Role role);

    Page<User> findByRole(Role role, Pageable pageable);

    Optional<User> findByIdAndRole(Long id, Role role);

    // Utilisée par JwtAuthFilter à chaque requête authentifiée : lookup par clé
    // primaire (indexée), coût négligeable comparé à un findById complet.
    boolean existsByIdAndIsSuspendedTrue(Long id);
}
