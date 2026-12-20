-- No foreign key on the application: a row is a message in transit, like the queue it's relayed to.
CREATE TABLE outbox_message (
    id                    UUID         PRIMARY KEY,
    kind                  VARCHAR(30)  NOT NULL,
    grant_application_id  UUID         NOT NULL,
    application_reference VARCHAR(30)  NOT NULL,
    applicant_oid         VARCHAR(64)  NOT NULL,
    language              VARCHAR(2)   NOT NULL,
    occurred_at           TIMESTAMPTZ  NOT NULL,
    published_at          TIMESTAMPTZ,

    CONSTRAINT ck_outbox_message_kind     CHECK (kind IN ('APPLICATION_RECEIVED', 'DECISION_AVAILABLE')),
    CONSTRAINT ck_outbox_message_language CHECK (language IN ('NL', 'FR'))
);

CREATE INDEX ix_outbox_message_unpublished ON outbox_message (occurred_at, id) WHERE published_at IS NULL;
