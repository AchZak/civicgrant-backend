package be.achzak.civicgrant.app.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import be.achzak.civicgrant.core.grantapplication.application.port.out.DocumentStorage;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.DocumentId;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@DisplayName("Demo documents")
class DemoDocumentLoaderTest {

    // The demo script refuses to run on a database with another name.
    @Container
    private static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:18").withDatabaseName("civicgrant");

    private final StoredSizes storage = new StoredSizes();

    @BeforeEach
    void emptyTheDatabase() {
        flyway("classpath:db/migration").clean();
    }

    @Test
    @DisplayName("stores a PDF of the listed size for every document in the demo data")
    void storesAPdfOfTheListedSizeForEveryDocumentInTheDemoData() {
        // when
        flyway("classpath:db/migration", "classpath:db/seed").migrate();

        // then
        assertThat(storage.sizes).isNotEmpty().isEqualTo(sizesListedInTheDatabase());
    }

    @Test
    @DisplayName("stores nothing where the demo data isn't loaded")
    void storesNothingWhereTheDemoDataIsNotLoaded() {
        // when
        flyway("classpath:db/migration").migrate();

        // then
        assertThat(storage.sizes).isEmpty();
    }

    @Test
    @DisplayName("loads no demo data when a document can't be stored")
    void loadsNoDemoDataWhenADocumentCannotBeStored() {
        // given
        storage.unavailable = true;

        // when
        Throwable thrown = catchThrowable(
                () -> flyway("classpath:db/migration", "classpath:db/seed").migrate());

        // then
        assertThat(thrown).hasStackTraceContaining("storage unavailable");
        assertThat(sizesListedInTheDatabase()).isEmpty();
    }

    private Flyway flyway(String... locations) {
        return Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .schemas("civicgrant")
                .locations(locations)
                .callbacks(new DemoDocumentLoader(storage))
                .cleanDisabled(false)
                .load();
    }

    private Map<UUID, Long> sizesListedInTheDatabase() {
        Map<UUID, Long> sizes = new HashMap<>();
        JdbcClient.create(flyway("classpath:db/migration").getConfiguration().getDataSource())
                .sql("SELECT id, size_bytes FROM civicgrant.supporting_document")
                .query(row -> {
                    sizes.put(row.getObject("id", UUID.class), row.getLong("size_bytes"));
                });
        return sizes;
    }

    private static class StoredSizes implements DocumentStorage {

        private final Map<UUID, Long> sizes = new HashMap<>();
        private boolean unavailable;

        @Override
        public void store(ApplicationId applicationId, DocumentId documentId, InputStream content, long sizeInBytes) {
            if (unavailable) {
                throw new IllegalStateException("storage unavailable");
            }
            try {
                sizes.put(documentId.value(), (long) content.readAllBytes().length);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        public InputStream open(ApplicationId applicationId, DocumentId documentId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void delete(ApplicationId applicationId, DocumentId documentId) {
            throw new UnsupportedOperationException();
        }
    }
}
