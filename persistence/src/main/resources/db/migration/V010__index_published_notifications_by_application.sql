-- An application's history shows the published rows, so they stay once relayed.
CREATE INDEX ix_outbox_message_application ON outbox_message (grant_application_id) WHERE published_at IS NOT NULL;
