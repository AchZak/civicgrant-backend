package be.achzak.civicgrant.persistence.grantapplication;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "assessment")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
// A builder, not a constructor: eight values, more than Sonar's seven parameters.
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PACKAGE)
class AssessmentJpaEntity {

    @Id
    private UUID grantApplicationId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "grant_application_id")
    private GrantApplicationJpaEntity grantApplication;

    private String assessorOid;
    private boolean eligible;

    @Enumerated(EnumType.STRING)
    private AssessmentRecommendation recommendation;

    private @Nullable BigDecimal proposedAmount;
    private String comment;
    private Instant assessedAt;

    @ElementCollection
    @CollectionTable(name = "condition_check", joinColumns = @JoinColumn(name = "grant_application_id"))
    private Set<ConditionCheckEmbeddable> conditionChecks;
}
