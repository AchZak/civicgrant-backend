ALTER TABLE funding_call
    ADD COLUMN purpose_nl VARCHAR(2000),
    ADD COLUMN purpose_fr VARCHAR(2000);

UPDATE funding_call
SET purpose_nl = 'Deze oproep steunt projecten van verenigingen en stichtingen.',
    purpose_fr = 'Cet appel soutient des projets d''associations et de fondations.';

ALTER TABLE funding_call
    ALTER COLUMN purpose_nl SET NOT NULL,
    ALTER COLUMN purpose_fr SET NOT NULL;

CREATE TABLE eligibility_condition (
    id              UUID         PRIMARY KEY,
    funding_call_id UUID         NOT NULL,
    position        INTEGER      NOT NULL,
    text_nl         VARCHAR(500) NOT NULL,
    text_fr         VARCHAR(500) NOT NULL,

    CONSTRAINT fk_eligibility_condition_funding_call FOREIGN KEY (funding_call_id) REFERENCES funding_call (id),
    CONSTRAINT uq_eligibility_condition_position     UNIQUE (funding_call_id, position)
);

-- Every call needs a condition. Existing ones get the rule that already applied to all of them.
INSERT INTO eligibility_condition (id, funding_call_id, position, text_nl, text_fr)
SELECT gen_random_uuid(), id, 0,
       'De aanvrager is een vzw, een ivzw of een stichting.',
       'Le demandeur est une asbl, une aisbl ou une fondation.'
FROM funding_call;
