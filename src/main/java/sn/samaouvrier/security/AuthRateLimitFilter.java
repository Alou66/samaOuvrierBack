package sn.samaouvrier.security;

import tools.jackson.databind.ObjectMapper;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import sn.samaouvrier.exception.ErrorResponse;

import java.io.IOException;
import java.time.Duration;

/**
 * Limite le débit des endpoints d'authentification (login, register) par adresse IP
 * afin de freiner le brute-force et l'abus d'inscription. Compteurs en mémoire locale
 * (Bucket4j + Caffeine) : suffisant pour une instance unique de l'application.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final String LOGIN_PATH = "/api/auth/login";
    private static final String REGISTER_PREFIX = "/api/auth/register/";

    private final RateLimiterService rateLimiterService;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String uri = request.getRequestURI();
        boolean isPost = HttpMethod.POST.matches(request.getMethod());
        boolean isLogin = isPost && uri.equals(LOGIN_PATH);
        boolean isRegister = isPost && uri.startsWith(REGISTER_PREFIX);

        if (!isLogin && !isRegister) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientIp = resolveClientIp(request);
        Bucket bucket = isLogin
                ? rateLimiterService.resolveLoginBucket(clientIp)
                : rateLimiterService.resolveRegisterBucket(clientIp);

        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        if (probe.isConsumed()) {
            response.setHeader("X-RateLimit-Remaining", String.valueOf(probe.getRemainingTokens()));
            filterChain.doFilter(request, response);
            return;
        }

        long waitSeconds = Math.max(1, Duration.ofNanos(probe.getNanosToWaitForRefill()).toSeconds());
        log.warn("[AuthRateLimitFilter] Limite dépassée pour {} sur {}", clientIp, uri);
        writeTooManyRequests(response, waitSeconds);
    }

    private void writeTooManyRequests(HttpServletResponse response, long waitSeconds) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader("Retry-After", String.valueOf(waitSeconds));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        ErrorResponse body = ErrorResponse.builder()
                .status(HttpStatus.TOO_MANY_REQUESTS.value())
                .error("TOO_MANY_REQUESTS")
                .message("Trop de tentatives. Veuillez réessayer dans " + waitSeconds + " secondes.")
                .build();

        response.getWriter().write(objectMapper.writeValueAsString(body));
    }

    // X-Forwarded-For n'est fiable que derrière un reverse proxy de confiance qui
    // écrase tout en-tête entrant du client (nginx, load balancer). À adapter si
    // l'application est exposée directement sans proxy.
    private String resolveClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
