package be.achzak.civicgrant.core.grantapplication.application.port.out;

import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.DocumentId;
import java.io.InputStream;

public interface DocumentStorage {

    void store(ApplicationId applicationId, DocumentId documentId, InputStream content, long sizeInBytes);

    InputStream open(ApplicationId applicationId, DocumentId documentId);

    // Does nothing when the file is already gone.
    void delete(ApplicationId applicationId, DocumentId documentId);
}
