package be.achzak.civicgrant.persistence.grantapplication;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "information_request")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class InformationRequestJpaEntity {

    @Id
    private UUID grantApplicationId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "grant_application_id")
    private GrantApplicationJpaEntity grantApplication;

    private String requestedByOid;
    private String question;
    private Instant replyBy;
    private Instant requestedAt;

    @Setter(AccessLevel.PACKAGE)
    private @Nullable String answer;

    @Setter(AccessLevel.PACKAGE)
    private @Nullable Instant repliedAt;

    InformationRequestJpaEntity(
            GrantApplicationJpaEntity grantApplication,
            String requestedByOid,
            String question,
            Instant replyBy,
            Instant requestedAt) {
        this.grantApplication = grantApplication;
        this.requestedByOid = requestedByOid;
        this.question = question;
        this.replyBy = replyBy;
        this.requestedAt = requestedAt;
    }
}
