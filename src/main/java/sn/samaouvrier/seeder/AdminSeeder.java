package sn.samaouvrier.seeder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import sn.samaouvrier.config.AdminSeederProperties;
import sn.samaouvrier.entity.User;
import sn.samaouvrier.enums.Role;
import sn.samaouvrier.repository.UserRepository;

/**
 * Crée le compte ADMIN au démarrage si aucun n'existe encore, à partir des
 * identifiants fournis via app.admin.* (ADMIN_EMAIL / ADMIN_PASSWORD). Idempotent :
 * ne fait rien si un ADMIN existe déjà, quel que soit le nombre de redémarrages.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminSeederProperties properties;

    @Override
    public void run(String... args) {
        if (userRepository.countByRole(Role.ADMIN) > 0) {
            log.debug("[AdminSeeder] Un compte ADMIN existe déjà, aucune création nécessaire.");
            return;
        }

        if (properties.getPassword() == null || properties.getPassword().isBlank()) {
            log.warn("[AdminSeeder] Aucun compte ADMIN trouvé et ADMIN_PASSWORD n'est pas défini : "
                    + "création ignorée. Définissez ADMIN_EMAIL / ADMIN_PASSWORD pour créer l'admin au démarrage.");
            return;
        }

        if (userRepository.existsByEmail(properties.getEmail())) {
            log.warn("[AdminSeeder] Un compte existe déjà avec l'email {} (rôle non-ADMIN) : "
                    + "création ignorée pour éviter un conflit.", properties.getEmail());
            return;
        }

        User admin = User.builder()
                .nom(properties.getNom())
                .email(properties.getEmail())
                .telephone(properties.getTelephone())
                .ville(properties.getVille())
                .passwordHash(passwordEncoder.encode(properties.getPassword()))
                .role(Role.ADMIN)
                .build();

        userRepository.save(admin);
        log.info("[AdminSeeder] Compte ADMIN créé : {}", admin.getEmail());
    }
}
