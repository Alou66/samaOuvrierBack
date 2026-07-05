package sn.samaouvrier.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import sn.samaouvrier.enums.VerificationStatus;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "worker_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkerProfile {

    @Id
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "id")
    private User user;

    @Column(nullable = false, length = 100)
    private String metier;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "years_of_experience")
    private Short yearsOfExperience;

    @Column(nullable = false, precision = 3, scale = 2)
    @Builder.Default
    private BigDecimal note = BigDecimal.ZERO;

    @Column(name = "rating_count", nullable = false)
    @Builder.Default
    private int ratingCount = 0;

    @Column(name = "is_available", nullable = false)
    @Builder.Default
    private boolean isAvailable = true;

    @Column(name = "is_verified", nullable = false)
    @Builder.Default
    private boolean isVerified = false;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "verification_status", nullable = false, columnDefinition = "verification_status")
    @Builder.Default
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "piece_identite_recto_url", length = 500)
    private String pieceIdentiteRectoUrl;

    @Column(name = "piece_identite_verso_url", length = 500)
    private String pieceIdentiteVersoUrl;

    @Column(name = "certificat_url", length = 500)
    private String certificatUrl;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "worker_languages",
            joinColumns = @JoinColumn(name = "worker_id")
    )
    @Column(name = "language", length = 50)
    @Builder.Default
    private List<String> languages = new ArrayList<>();
}
