package sn.samaouvrier.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "rate-limit")
public class RateLimitProperties {

    private Limit login = new Limit(5, Duration.ofMinutes(1));
    private Limit register = new Limit(3, Duration.ofHours(1));

    @Getter
    @Setter
    public static class Limit {

        /** Nombre de requêtes autorisées par fenêtre. */
        private int capacity;

        /** Durée de la fenêtre de rafraîchissement (ex. 1m, 1h). */
        private Duration period;

        public Limit() {
        }

        public Limit(int capacity, Duration period) {
            this.capacity = capacity;
            this.period = period;
        }
    }
}
