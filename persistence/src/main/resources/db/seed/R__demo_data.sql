-- Fixed dates, updated on conflict: Flyway reruns a repeatable script only when its text changes.
INSERT INTO funding_call (id, reference, title_nl, title_fr, purpose_nl, purpose_fr, opens_at, closes_at,
                          total_budget, committed_amount, max_amount_per_application, version, created_at)
VALUES ('6f1c2b9e-4a3d-4c1e-9b7a-1d2e3f4a5b6c', 'CALL-2026-01',
        'Buurtprojecten 2026', 'Projets de quartier 2026',
        'Deze oproep steunt kleine projecten die buren samenbrengen: een buurtfeest, een gedeelde tuin, een repair café of activiteiten voor jongeren en ouderen.',
        'Cet appel soutient de petits projets qui rapprochent les voisins : une fête de quartier, un jardin partagé, un repair café ou des activités pour jeunes et aînés.',
        '2026-09-30T22:00:00Z', '2027-12-31T23:00:00Z',
        50000.00, 0.00, 15000.00, 0, now())
ON CONFLICT (id) DO UPDATE SET opens_at = EXCLUDED.opens_at, closes_at = EXCLUDED.closes_at,
                               purpose_nl = EXCLUDED.purpose_nl, purpose_fr = EXCLUDED.purpose_fr;

INSERT INTO eligibility_condition (id, funding_call_id, position, text_nl, text_fr)
VALUES ('0d9e8f7a-1b2c-4d3e-8f4a-5b6c7d8e9f01', '6f1c2b9e-4a3d-4c1e-9b7a-1d2e3f4a5b6c', 0,
        'De aanvrager is een vzw, een ivzw of een stichting.',
        'Le demandeur est une asbl, une aisbl ou une fondation.'),
       ('0d9e8f7a-1b2c-4d3e-8f4a-5b6c7d8e9f02', '6f1c2b9e-4a3d-4c1e-9b7a-1d2e3f4a5b6c', 1,
        'Het project vindt plaats in België en staat open voor alle buurtbewoners.',
        'Le projet se déroule en Belgique et est ouvert à tous les habitants du quartier.'),
       ('0d9e8f7a-1b2c-4d3e-8f4a-5b6c7d8e9f03', '6f1c2b9e-4a3d-4c1e-9b7a-1d2e3f4a5b6c', 2,
        'De activiteiten zijn gratis of vragen hoogstens een kleine bijdrage.',
        'Les activités sont gratuites ou ne demandent qu''une petite participation.')
ON CONFLICT (funding_call_id, position) DO UPDATE SET text_nl = EXCLUDED.text_nl, text_fr = EXCLUDED.text_fr;

INSERT INTO organisation (id, enterprise_number, name, legal_form, created_at)
VALUES ('a3b4c5d6-1e2f-4a5b-8c9d-0e1f2a3b4c5d', '0123456749', 'Buurthuis De Linde', 'VZW_ASBL', now()),
       ('b4c5d6e7-2f3a-4b5c-9d0e-1f2a3b4c5d6e', '0987654394', 'Maison de Quartier Les Tilleuls', 'VZW_ASBL', now())
ON CONFLICT (id) DO NOTHING;
