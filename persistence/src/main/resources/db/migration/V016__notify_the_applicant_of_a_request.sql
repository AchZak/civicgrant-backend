ALTER TABLE outbox_message DROP CONSTRAINT ck_outbox_message_kind;
ALTER TABLE outbox_message
    ADD CONSTRAINT ck_outbox_message_kind
        CHECK (kind IN ('APPLICATION_RECEIVED', 'INFORMATION_REQUESTED', 'DECISION_AVAILABLE'));
