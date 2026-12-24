CREATE FUNCTION refuse_audit_event_change() RETURNS TRIGGER
    LANGUAGE plpgsql AS
$$
BEGIN
    RAISE EXCEPTION 'audit_event is append-only: % refused', TG_OP
        USING ERRCODE = 'integrity_constraint_violation';
END;
$$;

-- TRUNCATE stays possible: loading the demo data starts with one.
CREATE TRIGGER tr_audit_event_append_only
    BEFORE UPDATE OR DELETE
    ON audit_event
    FOR EACH STATEMENT
EXECUTE FUNCTION refuse_audit_event_change();
