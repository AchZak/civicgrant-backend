package be.achzak.civicgrant.persistence.fundingcall;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "eligibility_condition")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class EligibilityConditionJpaEntity {

    @Id
    private UUID id;

    private int position;

    @Setter(AccessLevel.PACKAGE)
    private String textNl;

    @Setter(AccessLevel.PACKAGE)
    private String textFr;

    EligibilityConditionJpaEntity(UUID id, int position, String textNl, String textFr) {
        this.id = id;
        this.position = position;
        this.textNl = textNl;
        this.textFr = textFr;
    }
}
