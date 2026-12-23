package be.achzak.civicgrant.app.demo;

import be.achzak.civicgrant.core.grantapplication.application.port.out.DocumentStorage;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.DocumentId;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.flywaydb.core.api.callback.Callback;
import org.flywaydb.core.api.callback.Context;
import org.flywaydb.core.api.callback.Event;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class DemoDocumentLoader implements Callback {

    private static final String DEMO_DATA_SCRIPT = "R__demo_data.sql";
    private static final Resource SAMPLE_DOCUMENT = new ClassPathResource("db/seed/sample-document.pdf");

    private final DocumentStorage documents;

    @Override
    public boolean supports(Event event, Context context) {
        return event == Event.AFTER_EACH_MIGRATE
                && DEMO_DATA_SCRIPT.equals(context.getMigrationInfo().getScript());
    }

    // The script's own transaction: if storing fails, the demo data isn't loaded and the next start tries again.
    @Override
    public boolean canHandleInTransaction(Event event, Context context) {
        return true;
    }

    @Override
    public void handle(Event event, Context context) {
        new JdbcTemplate(new SingleConnectionDataSource(context.getConnection(), true))
                .query("SELECT grant_application_id, id FROM supporting_document", this::storeSampleDocument);
    }

    @Override
    public String getCallbackName() {
        return getClass().getSimpleName();
    }

    private void storeSampleDocument(ResultSet row) throws SQLException {
        ApplicationId applicationId = new ApplicationId(row.getObject("grant_application_id", UUID.class));
        DocumentId documentId = new DocumentId(row.getObject("id", UUID.class));
        try (InputStream content = SAMPLE_DOCUMENT.getInputStream()) {
            documents.store(applicationId, documentId, content, SAMPLE_DOCUMENT.contentLength());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
