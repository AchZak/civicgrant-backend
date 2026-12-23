package be.achzak.civicgrant.persistence.grantapplication;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

// Only for the list to join: organisations are written by the organisation package.
@Entity
@Immutable
@Table(name = "organisation")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class ApplyingOrganisationJpaEntity {

    @Id
    private UUID id;

    private String name;
}
