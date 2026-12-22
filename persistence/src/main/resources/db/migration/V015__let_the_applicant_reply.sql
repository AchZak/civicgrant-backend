ALTER TABLE information_request
    ADD COLUMN answer     TEXT,
    ADD COLUMN replied_at TIMESTAMPTZ,
    ADD CONSTRAINT ck_information_request_reply CHECK ((answer IS NULL) = (replied_at IS NULL)),
    ADD CONSTRAINT ck_information_request_answer CHECK (LENGTH(TRIM(answer)) > 0);

ALTER TABLE audit_event DROP CONSTRAINT ck_audit_event_type;
ALTER TABLE audit_event
    ADD CONSTRAINT ck_audit_event_type
        CHECK (event_type IN ('ORGANISATION_REGISTERED', 'APPLICATION_CREATED', 'APPLICATION_EDITED',
                              'DOCUMENT_ATTACHED', 'DOCUMENT_REMOVED', 'APPLICATION_SUBMITTED',
                              'INFORMATION_REQUESTED', 'INFORMATION_PROVIDED', 'ASSESSMENT_RECORDED',
                              'APPLICATION_APPROVED', 'APPLICATION_REJECTED', 'FUNDING_CALL_OPENED',
                              'FUNDING_CALL_CORRECTED'));
