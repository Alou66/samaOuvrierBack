package sn.samaouvrier.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bucket;
import org.springframework.stereotype.Component;
import sn.samaouvrier.config.RateLimitProperties;

@Component
public class RateLimiterService {

    private final RateLimitProperties properties;
    private final Cache<String, Bucket> loginBuckets;
    private final Cache<String, Bucket> registerBuckets;

    public RateLimiterService(RateLimitProperties properties) {
        this.properties = properties;

        // Une clé (IP) inactive depuis 2x sa fenêtre de rafraîchissement n'a plus besoin
        // d'être suivie : borne la mémoire du cache sans dépendre d'un job de purge.
        this.loginBuckets = Caffeine.newBuilder()
                .expireAfterAccess(properties.getLogin().getPeriod().multipliedBy(2))
                .maximumSize(50_000)
                .build();
        this.registerBuckets = Caffeine.newBuilder()
                .expireAfterAccess(properties.getRegister().getPeriod().multipliedBy(2))
                .maximumSize(50_000)
                .build();
    }

    public Bucket resolveLoginBucket(String key) {
        return loginBuckets.get(key, k -> newBucket(properties.getLogin()));
    }

    public Bucket resolveRegisterBucket(String key) {
        return registerBuckets.get(key, k -> newBucket(properties.getRegister()));
    }

    private Bucket newBucket(RateLimitProperties.Limit limit) {
        return Bucket.builder()
                .addLimit(b -> b.capacity(limit.getCapacity())
                        .refillGreedy(limit.getCapacity(), limit.getPeriod()))
                .build();
    }
}
