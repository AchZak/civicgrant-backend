CREATE TABLE information_request (
    grant_application_id UUID        PRIMARY KEY,
    requested_by_oid     VARCHAR(64) NOT NULL,
    question             TEXT        NOT NULL,
    reply_by             TIMESTAMPTZ NOT NULL,
    requested_at         TIMESTAMPTZ NOT NULL,

    CONSTRAINT fk_information_request_application
        FOREIGN KEY (grant_application_id) REFERENCES grant_application (id),
    CONSTRAINT ck_information_request_question CHECK (LENGTH(TRIM(question)) > 0),
    CONSTRAINT ck_information_request_reply_by CHECK (reply_by > requested_at)
);

ALTER TABLE grant_application DROP CONSTRAINT ck_grant_application_status;
ALTER TABLE grant_application
    ALTER COLUMN status TYPE VARCHAR(30),
    ADD CONSTRAINT ck_grant_application_status
        CHECK (status IN ('DRAFT', 'SUBMITTED', 'INFORMATION_REQUESTED', 'ASSESSED', 'APPROVED', 'REJECTED'));

ALTER TABLE audit_event DROP CONSTRAINT ck_audit_event_type;
ALTER TABLE audit_event
    ADD CONSTRAINT ck_audit_event_type
        CHECK (event_type IN ('ORGANISATION_REGISTERED', 'APPLICATION_CREATED', 'APPLICATION_EDITED',
                              'DOCUMENT_ATTACHED', 'DOCUMENT_REMOVED', 'APPLICATION_SUBMITTED',
                              'INFORMATION_REQUESTED', 'ASSESSMENT_RECORDED', 'APPLICATION_APPROVED',
                              'APPLICATION_REJECTED', 'FUNDING_CALL_OPENED', 'FUNDING_CALL_CORRECTED'));
