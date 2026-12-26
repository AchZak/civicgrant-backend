-- Assessments recorded before this have no checks: nobody made them.
CREATE TABLE condition_check (
    grant_application_id     UUID    NOT NULL,
    eligibility_condition_id UUID    NOT NULL,
    met                      BOOLEAN NOT NULL,

    PRIMARY KEY (grant_application_id, eligibility_condition_id),
    CONSTRAINT fk_condition_check_assessment
        FOREIGN KEY (grant_application_id) REFERENCES assessment (grant_application_id),
    CONSTRAINT fk_condition_check_eligibility_condition
        FOREIGN KEY (eligibility_condition_id) REFERENCES eligibility_condition (id)
);

CREATE INDEX ix_condition_check_eligibility_condition_id ON condition_check (eligibility_condition_id);
