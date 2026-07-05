package sn.samaouvrier.util;

import org.springframework.security.core.context.SecurityContextHolder;
import sn.samaouvrier.exception.UnauthorizedException;

/**
 * Utilitaire pour extraire l'ID de l'utilisateur connecté depuis le SecurityContext.
 * Le principal est positionné par JwtAuthFilter sous forme de Long (userId).
 */
public final class SecurityUtils {

    private SecurityUtils() {}

    public static Long getCurrentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new UnauthorizedException("Vous devez être connecté pour effectuer cette action.");
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof Long id) {
            return id;
        }
        throw new UnauthorizedException("Session invalide.");
    }
}
