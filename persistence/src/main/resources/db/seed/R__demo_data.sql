-- Loading this script empties the database first, so the demo data is always exactly what's written here.
DO $$
BEGIN
    IF current_database() NOT IN ('civicgrant', 'civicgrant_tst') THEN
        RAISE EXCEPTION 'Demo data is for local and tst only, not for %', current_database();
    END IF;
END $$;

TRUNCATE funding_call, organisation, grant_application, outbox_message RESTART IDENTITY CASCADE;

INSERT INTO funding_call (id, reference, title_nl, title_fr, purpose_nl, purpose_fr, opens_at, closes_at,
                          total_budget, max_amount_per_application, created_at)
VALUES
    ('c0000000-0000-4000-8000-000000000001', 'ERF-2026',
     'Lokaal erfgoed bewaren en delen 2026', 'Préserver et partager le patrimoine local 2026',
     'Verenigingen en stichtingen bewaren een groot deel van ons lokale erfgoed: archieven, fotocollecties, verhalen en ambachten. Vaak ontbreekt het geld om dat erfgoed te beschermen en aan het publiek te tonen.

Deze oproep betaalt onder meer digitalisering, restauratie, veilige bewaring, tentoonstellingen en wandelroutes.',
     'Les associations et les fondations conservent une grande partie de notre patrimoine local : archives, collections de photos, récits et savoir-faire. Elles manquent souvent de moyens pour le protéger et le montrer au public.

Cet appel finance notamment la numérisation, la restauration, la conservation, les expositions et les parcours.',
     '2026-03-31T22:00:00Z', '2026-10-31T23:00:00Z', 120000.00, 25000.00, '2026-03-16T09:00:00Z'),
    ('c0000000-0000-4000-8000-000000000002', 'CUL-2026',
     'Cultuur voor bezoekers met een beperking 2026', 'La culture accessible aux personnes handicapées 2026',
     'Wie slecht hoort, slecht ziet of snel overprikkeld raakt, blijft vaak weg uit theaters, concertzalen en musea. Deze oproep maakt voorstellingen en tentoonstellingen ook voor hen toegankelijk.

De subsidie betaalt onder meer gebarentolken, audiodescriptie, ringleidingen en prikkelarme voorstellingen.',
     'Les personnes malentendantes, malvoyantes ou sensibles aux stimulations restent souvent à l''écart des théâtres, des salles de concert et des musées. Cet appel leur rend les spectacles et les expositions accessibles.

La subvention finance notamment des interprètes en langue des signes, l''audiodescription, des boucles magnétiques et des représentations adaptées.',
     '2026-04-30T22:00:00Z', '2028-03-31T22:00:00Z', 75000.00, 25000.00, '2026-04-13T09:00:00Z'),
    ('c0000000-0000-4000-8000-000000000003', 'ENE-2026',
     'Energiezuinige gebouwen voor verenigingen 2026-2028', 'Des bâtiments associatifs économes en énergie 2026-2028',
     'Veel verenigingen werken in oude gebouwen met hoge energiekosten. Deze oproep helpt hen om minder energie te verbruiken, zodat er meer geld overblijft voor hun werking.

De subsidie betaalt onder meer isolatie, hoogrendementsglas, warmtepompen, ventilatie, zonnepanelen en ledverlichting.',
     'De nombreuses associations occupent des bâtiments anciens dont les factures d''énergie sont élevées. Cet appel les aide à consommer moins, afin de libérer des moyens pour leurs activités.

La subvention finance notamment l''isolation, le vitrage à haut rendement, les pompes à chaleur, la ventilation, les panneaux solaires et l''éclairage LED.',
     '2026-08-31T22:00:00Z', '2028-12-31T23:00:00Z', 500000.00, 50000.00, '2026-08-10T09:00:00Z'),
    ('c0000000-0000-4000-8000-000000000004', 'DIG-2026',
     'Digitale hulp in de buurt 2026-2027', 'Aide numérique de proximité 2026-2027',
     'Bankieren, een afspraak maken bij de dokter of een attest aanvragen gebeurt steeds vaker online. Deze oproep steunt organisaties die mensen helpen voor wie dat niet vanzelf gaat.

De subsidie betaalt onder meer persoonlijke begeleiding, computerlessen, de opleiding van vrijwilligers en toestellen om uit te lenen.',
     'Les opérations bancaires, les rendez-vous médicaux et les demandes d''attestation se font de plus en plus souvent en ligne. Cet appel soutient les organisations qui aident les personnes pour qui cela ne va pas de soi.

La subvention finance notamment l''accompagnement individuel, les cours d''informatique, la formation de bénévoles et le prêt d''appareils.',
     '2026-09-30T22:00:00Z', '2027-12-31T23:00:00Z', 240000.00, 30000.00, '2026-09-07T09:00:00Z'),
    ('c0000000-0000-4000-8000-000000000005', 'JWZ-2028',
     'Mentaal welzijn van jongeren 2028', 'Bien-être mental des jeunes 2028',
     'Jongeren die het moeilijk hebben, zoeken niet altijd de weg naar professionele hulp. Deze oproep steunt plekken waar ze met hun verhaal terechtkunnen, dicht bij huis en zonder wachtlijst.

De subsidie betaalt onder meer inloopmomenten, groepsgesprekken, een chatlijn en de opleiding van jeugdwerkers.',
     'Les jeunes en difficulté ne trouvent pas toujours le chemin vers une aide professionnelle. Cet appel soutient des lieux où ils peuvent se confier, près de chez eux et sans liste d''attente.

La subvention finance notamment des permanences, des groupes de parole, une ligne de chat et la formation d''animateurs.',
     '2028-02-29T23:00:00Z', '2028-10-31T23:00:00Z', 300000.00, 40000.00, '2026-12-14T09:00:00Z');

INSERT INTO eligibility_condition (id, funding_call_id, position, text_nl, text_fr)
SELECT gen_random_uuid(), call.id, condition.position, condition.text_nl, condition.text_fr
FROM (VALUES
    ('ERF-2026', 0, 'Het project bewaart of ontsluit bestaand erfgoed in België.',
     'Le projet préserve un patrimoine existant en Belgique ou le rend accessible.'),
    ('ERF-2026', 1, 'Minstens vijf vrijwilligers werken actief mee.',
     'Au moins cinq bénévoles participent activement au projet.'),
    ('ERF-2026', 2, 'Het resultaat blijft minstens drie jaar gratis toegankelijk voor het publiek.',
     'Le résultat reste accessible gratuitement au public pendant au moins trois ans.'),
    ('ERF-2026', 3, 'Het project is klaar binnen achttien maanden na de beslissing.',
     'Le projet est terminé dans les dix-huit mois qui suivent la décision.'),
    ('ERF-2026', 4, 'Geen andere subsidie dekt dezelfde kosten.',
     'Aucune autre subvention ne couvre les mêmes coûts.'),
    ('CUL-2026', 0, 'De voorstelling of tentoonstelling is open voor het publiek in België.',
     'Le spectacle ou l''exposition est ouvert au public en Belgique.'),
    ('CUL-2026', 1, 'De aanpassingen komen personen met een beperking rechtstreeks ten goede.',
     'Les aménagements profitent directement aux personnes en situation de handicap.'),
    ('CUL-2026', 2, 'Personen met een beperking denken mee over de aanpak en testen die vooraf.',
     'Des personnes en situation de handicap participent à la préparation et testent les aménagements.'),
    ('CUL-2026', 3, 'Bezoekers met een beperking betalen niet meer dan andere bezoekers.',
     'Les visiteurs en situation de handicap ne paient pas plus que les autres.'),
    ('CUL-2026', 4, 'Geen andere subsidie dekt dezelfde kosten.',
     'Aucune autre subvention ne couvre les mêmes coûts.'),
    ('ENE-2026', 0, 'Het gebouw ligt in België en de vereniging gebruikt het voor haar werking.',
     'Le bâtiment est situé en Belgique et l''association l''utilise pour ses activités.'),
    ('ENE-2026', 1, 'De vereniging is eigenaar of mag het gebouw nog minstens vijf jaar gebruiken.',
     'L''association est propriétaire du bâtiment ou peut encore l''occuper au moins cinq ans.'),
    ('ENE-2026', 2, 'De werken zijn nog niet begonnen wanneer de aanvraag wordt ingediend.',
     'Les travaux n''ont pas commencé au moment de l''introduction de la demande.'),
    ('ENE-2026', 3, 'Een energieaudit of een offerte onderbouwt de verwachte besparing.',
     'Un audit énergétique ou un devis étaye l''économie attendue.'),
    ('ENE-2026', 4, 'Geen andere subsidie dekt dezelfde kosten.',
     'Aucune autre subvention ne couvre les mêmes coûts.'),
    ('DIG-2026', 0, 'De deelname is gratis.',
     'La participation est gratuite.'),
    ('DIG-2026', 1, 'Het project richt zich op mensen met weinig digitale vaardigheden of zonder eigen toestel.',
     'Le projet s''adresse à des personnes peu à l''aise avec le numérique ou sans appareil.'),
    ('DIG-2026', 2, 'Deelnemers krijgen ter plaatse hulp, minstens zes maanden lang.',
     'Les participants reçoivent une aide sur place pendant au moins six mois.'),
    ('DIG-2026', 3, 'De begeleiders zijn opgeleid en gaan vertrouwelijk om met persoonlijke gegevens.',
     'Les accompagnateurs sont formés et traitent les données personnelles de manière confidentielle.'),
    ('DIG-2026', 4, 'Geen andere subsidie dekt dezelfde kosten.',
     'Aucune autre subvention ne couvre les mêmes coûts.'),
    ('JWZ-2028', 0, 'De deelnemers zijn tussen 12 en 25 jaar oud.',
     'Les participants ont entre 12 et 25 ans.'),
    ('JWZ-2028', 1, 'De deelname is gratis en vraagt geen doorverwijzing.',
     'La participation est gratuite et ne nécessite pas d''orientation préalable.'),
    ('JWZ-2028', 2, 'Een erkende welzijns- of gezondheidsorganisatie is partner van het project.',
     'Une organisation agréée du secteur du bien-être ou de la santé est partenaire du projet.'),
    ('JWZ-2028', 3, 'Wie met minderjarigen werkt, legt een uittreksel uit het strafregister voor.',
     'Toute personne qui travaille avec des mineurs présente un extrait de casier judiciaire.'),
    ('JWZ-2028', 4, 'Geen andere subsidie dekt dezelfde kosten.',
     'Aucune autre subvention ne couvre les mêmes coûts.')
) AS condition (call_reference, position, text_nl, text_fr)
JOIN funding_call call ON call.reference = condition.call_reference;

INSERT INTO organisation (id, name, legal_form, enterprise_number, created_at)
VALUES
    ('b0000000-0000-4000-8000-000000000001', 'Heemkring De Drie Molens', 'VZW_ASBL', '0911042707', '2026-03-02T09:00:00Z'),
    ('b0000000-0000-4000-8000-000000000002', 'Fondation Mémoire Ouvrière', 'FOUNDATION', '0912035867', '2026-03-02T09:00:00Z'),
    ('b0000000-0000-4000-8000-000000000003', 'Theatergezelschap Zonder Drempel', 'VZW_ASBL', '0913028633', '2026-03-02T09:00:00Z'),
    ('b0000000-0000-4000-8000-000000000004', 'Centre culturel La Passerelle', 'VZW_ASBL', '0914071976', '2026-03-02T09:00:00Z'),
    ('b0000000-0000-4000-8000-000000000005', 'Jeugdhuis Het Baken', 'VZW_ASBL', '0915064346', '2026-03-02T09:00:00Z'),
    ('b0000000-0000-4000-8000-000000000006', 'Stichting Toegankelijk Podium', 'FOUNDATION', '0916057211', '2026-03-02T09:00:00Z'),
    ('b0000000-0000-4000-8000-000000000007', 'Buurthuis De Linde', 'VZW_ASBL', '0917083134', '2026-03-02T09:00:00Z'),
    ('b0000000-0000-4000-8000-000000000008', 'Digiwijzer Rivierenland', 'VZW_ASBL', '0918096486', '2026-03-02T09:00:00Z'),
    ('b0000000-0000-4000-8000-000000000009', 'Maison de quartier Les Tilleuls', 'VZW_ASBL', '0919021550', '2026-03-02T09:00:00Z'),
    ('b0000000-0000-4000-8000-000000000010', 'Atelier numérique du Canal', 'VZW_ASBL', '0921038754', '2026-03-02T09:00:00Z'),
    ('b0000000-0000-4000-8000-000000000011', 'European Network for Digital Skills', 'IVZW_AISBL', '0922049633', '2026-03-02T09:00:00Z');

-- The people behind these applications don't exist in Entra ID, so any staff member can assess and decide on them.
INSERT INTO grant_application (id, reference, funding_call_id, organisation_id, applicant_oid, project_title,
                               project_description, requested_amount, total_project_budget, language, status,
                               submitted_at, created_at, updated_at)
SELECT ('a0000000-0000-4000-8000-' || lpad(demo.number::text, 12, '0'))::uuid,
       'CG-2026-' || lpad(demo.number::text, 6, '0'),
       call.id, organisation.id, 'demo-applicant-' || organisation.enterprise_number,
       demo.title, demo.description, demo.requested_amount, demo.total_budget, demo.language, 'SUBMITTED',
       demo.submitted_at::timestamptz, demo.created_at::timestamptz, demo.submitted_at::timestamptz
FROM (VALUES
    (1, 'ERF-2026', 'Heemkring De Drie Molens', 'NL', 18500.00, 26000.00,
     '2026-04-20T09:12:00Z', '2026-05-12T13:40:00Z',
     'Het dorpsarchief en de fotocollectie digitaliseren',
     'Waarom: De heemkring bewaart ongeveer 6.200 foto''s, prentkaarten en parochieregisters uit de periode 1880-1975. Een deel is door vocht aangetast en alles is alleen op afspraak te bekijken.

Wat we doen: We scannen de volledige collectie en beschrijven elk stuk samen met oudere dorpsbewoners. Acht vrijwilligers volgen vooraf een opleiding over het hanteren van kwetsbaar materiaal.

Resultaat: Na twaalf maanden staat de hele collectie op een gratis beeldbank, die we minstens drie jaar online houden. De originelen liggen veilig in zuurvrije dozen.'),
    (2, 'ERF-2026', 'Fondation Mémoire Ouvrière', 'FR', 24000.00, 38500.00,
     '2026-05-06T08:30:00Z', '2026-05-28T14:15:00Z',
     'Un parcours sonore avec les témoignages d''anciens mineurs',
     'Pourquoi : La fondation a recueilli quarante témoignages d''anciens mineurs et de leurs familles. Ces enregistrements ne sont aujourd''hui consultables que dans nos bureaux.

Ce que nous faisons : Neuf bénévoles et un ingénieur du son en tirent un parcours de douze étapes le long de l''ancien charbonnage. Une version avec transcription est prévue pour les visiteurs malentendants.

Résultat : Dès l''été 2027, chacun peut suivre le parcours gratuitement, avec son téléphone ou un lecteur prêté sur place. Il reste ouvert au moins cinq ans.'),
    (3, 'CUL-2026', 'Theatergezelschap Zonder Drempel', 'NL', 25000.00, 41000.00,
     '2026-05-18T10:05:00Z', '2026-06-04T09:25:00Z',
     'Twaalf theatervoorstellingen met een tolk Vlaamse Gebarentaal',
     'Waarom: Van de zestig voorstellingen die we per seizoen spelen, is er vandaag geen enkele getolkt. Dove toeschouwers kunnen dus nergens terecht.

Wat we doen: We spelen twaalf voorstellingen met twee tolken Vlaamse Gebarentaal, die deel uitmaken van de regie en niet aan de rand van het podium staan. Zes dove toeschouwers kiezen mee de stukken en wonen de repetities bij.

Resultaat: In het seizoen 2026-2027 bereiken we naar schatting 700 dove en slechthorende bezoekers, voor dezelfde ticketprijs als iedereen.'),
    (4, 'CUL-2026', 'Centre culturel La Passerelle', 'FR', 25000.00, 34000.00,
     '2026-06-15T12:40:00Z', '2026-07-07T08:55:00Z',
     'Dix spectacles avec audiodescription pour les personnes malvoyantes',
     'Pourquoi : Le centre culturel accueille chaque année quelque 4 500 spectateurs. Pour les personnes aveugles ou malvoyantes, aucun spectacle n''est actuellement décrit.

Ce que nous faisons : Nous proposons l''audiodescription en direct pour dix spectacles, avec une visite tactile du décor avant chaque représentation. Deux descripteurs se forment avec un groupe test de spectateurs malvoyants.

Résultat : D''ici juin 2027, quelque 300 spectateurs malvoyants assistent à un spectacle au tarif habituel. Le matériel est ensuite prêté à d''autres salles de la région.'),
    (5, 'ERF-2026', 'Jeugdhuis Het Baken', 'NL', 8000.00, 10500.00,
     '2026-08-24T13:00:00Z', '2026-09-03T15:10:00Z',
     'Vier nieuwe muurschilderingen langs het jaagpad',
     'Waarom: Jongeren hebben weinig plekken waar ze hun werk aan de hele gemeente kunnen tonen.

Wat we doen: Twaalf jongeren ontwerpen samen met een kunstenaar vier nieuwe muurschilderingen langs het jaagpad, over hun toekomstbeeld van de gemeente.

Resultaat: In de lente van 2027 kan de buurt de werken ontdekken op een gratis openluchtfeest. Ze blijven minstens vijf jaar te zien.'),
    (6, 'CUL-2026', 'Stichting Toegankelijk Podium', 'NL', 25000.00, 32500.00,
     '2026-08-31T07:50:00Z', '2026-09-17T11:30:00Z',
     'Mobiele ringleidingen voor slechthorenden in kleine concertzalen',
     'Waarom: Kleine zalen hebben zelden een ringleiding, waardoor mensen met een hoorapparaat vooral lawaai horen.

Wat we doen: Wij kopen twee mobiele ringleidingen en lenen ze gratis uit aan concertzalen met minder dan driehonderd plaatsen. Een technicus helpt bij de eerste opstelling en leidt de zaalploeg op. Slechthorende bezoekers testen het geluid vooraf.

Resultaat: In het eerste jaar zijn veertig concerten in negen zalen goed te volgen met een hoorapparaat.'),
    (7, 'ENE-2026', 'Buurthuis De Linde', 'NL', 48000.00, 72000.00,
     '2026-09-07T08:20:00Z', '2026-09-29T12:45:00Z',
     'Dakisolatie en zonnepanelen voor het buurthuis',
     'Waarom: Het dak van ons buurthuis uit 1964, waarvan wij eigenaar zijn, is niet geïsoleerd. De energieaudit van juni 2026 toont dat we daarlangs een derde van onze warmte verliezen.

Wat we doen: We isoleren het volledige dak (310 m²) en leggen 38 zonnepanelen. De werken gebeuren in de zomer van 2027, wanneer de naschoolse opvang gesloten is.

Resultaat: Volgens de audit daalt ons gasverbruik met 34 % en wekken we 60 % van onze elektriciteit zelf op. Dat spaart ongeveer 6.400 euro per jaar uit voor de buurtwerking.'),
    (8, 'CUL-2026', 'Theatergezelschap Zonder Drempel', 'NL', 15000.00, 21000.00,
     '2026-09-21T09:30:00Z', '2026-10-13T10:20:00Z',
     'Prikkelarme familievoorstellingen voor kinderen met autisme',
     'Waarom: Voor kinderen met autisme is een gewone familievoorstelling vaak te luid en te druk. Hun gezinnen blijven daarom thuis.

Wat we doen: We spelen acht voorstellingen met gedempt licht, zachter geluid, minder toeschouwers en een rustruimte. Een oudervereniging test de aanpak vooraf en stelt mee het boekje samen waarmee gezinnen zich thuis voorbereiden.

Resultaat: In de lente van 2027 gaan zo 640 kinderen en ouders samen naar het theater, aan de gewone ticketprijs.'),
    (9, 'DIG-2026', 'Digiwijzer Rivierenland', 'NL', 30000.00, 44000.00,
     '2026-10-05T07:45:00Z', '2026-10-21T12:30:00Z',
     'Wekelijkse digitale hulp in vijf dorpsbibliotheken',
     'Waarom: In vijf dorpen is het laatste bankkantoor gesloten. Wie niet vlot online werkt, kan er nergens meer terecht met een vraag.

Wat we doen: Elke week helpen we inwoners in de bibliotheek bij online bankieren, itsme, Mijn Burgerprofiel en doktersafspraken. Wie geen computer heeft, leent een laptop. Twee medewerkers en vijftien opgeleide vrijwilligers begeleiden hen gratis.

Resultaat: We helpen naar schatting 900 inwoners in een jaar. De bibliotheken stellen hun ruimte gratis ter beschikking.'),
    (10, 'ENE-2026', 'Maison de quartier Les Tilleuls', 'FR', 50000.00, 83500.00,
     '2026-10-12T11:25:00Z', '2026-11-03T09:50:00Z',
     'Une pompe à chaleur pour remplacer la chaudière au mazout',
     'Pourquoi : Notre chaudière au mazout date de 1991 et consomme 9 400 litres par an. Une panne nous a obligés à fermer la maison de quartier pendant onze jours l''hiver dernier. La commune nous met le bâtiment à disposition jusqu''en 2041.

Ce que nous faisons : Nous la remplaçons par une pompe à chaleur air-eau et adaptons les radiateurs des trois salles principales. Les travaux ont lieu en juillet et août 2027.

Résultat : L''audit énergétique prévoit une baisse de 62 % des émissions et une économie d''environ 5 800 euros par an, que nous consacrerons à l''école de devoirs.'),
    (11, 'ENE-2026', 'Centre culturel La Passerelle', 'FR', 41000.00, 58000.00,
     '2026-10-19T08:15:00Z', '2026-10-27T13:20:00Z',
     'Isolation des murs de la salle de spectacle',
     'Pourquoi : La salle de spectacle, dont nous sommes propriétaires, a été construite en 1972. Ses murs ne sont pas isolés et le chauffage représente notre plus grosse facture.

Ce que nous faisons : Nous isolons les quatre façades par l''extérieur, soit 420 m², et remplaçons les portes d''accès.

Résultat : Nous espérons réduire nettement notre consommation de gaz et garder la salle ouverte tout l''hiver.'),
    (12, 'DIG-2026', 'Atelier numérique du Canal', 'FR', 22400.00, 31000.00,
     '2026-10-26T13:35:00Z', '2026-11-17T08:40:00Z',
     'Aide numérique hebdomadaire pour les aînés en résidence-services',
     'Pourquoi : Beaucoup d''aînés n''osent plus consulter leurs résultats médicaux ou payer une facture en ligne, par peur de se tromper ou d''être victimes d''une fraude.

Ce que nous faisons : Nos animateurs, formés à cet accompagnement, se rendent chaque semaine dans quatre résidences-services. Chaque participant avance gratuitement à son rythme et reçoit un carnet pratique en grands caractères.

Résultat : En dix mois, environ 260 personnes apprennent à faire elles-mêmes leurs démarches et à reconnaître un message frauduleux.'),
    (13, 'DIG-2026', 'Fondation Mémoire Ouvrière', 'FR', 27000.00, 35000.00,
     '2026-10-28T09:25:00Z', '2026-11-05T14:50:00Z',
     'Cours d''informatique pour les seniors',
     'Pourquoi : Les seniors ont souvent des difficultés avec l''informatique.

Ce que nous faisons : Nous organisons des cours gratuits dans nos locaux pendant huit mois. Le programme et le nombre de groupes seront fixés plus tard, selon les inscriptions.

Résultat : Les participants seront plus à l''aise avec un ordinateur.'),
    (14, 'DIG-2026', 'Buurthuis De Linde', 'NL', 17800.00, 24500.00,
     '2026-11-09T08:55:00Z', '2026-11-24T13:05:00Z',
     'Laptops en computerlessen voor gezinnen zonder computer',
     'Waarom: In onze naschoolse opvang heeft een op de vier kinderen thuis geen computer. Hun ouders moeten schoolrekeningen en rapporten nochtans online opvolgen.

Wat we doen: We lenen dertig gereviseerde laptops gratis uit voor een volledig schooljaar. Elke woensdag geven twee opgeleide lesgevers les aan ouders en kinderen samen. Een lokale school en het OCMW verwijzen gezinnen door.

Resultaat: Dertig gezinnen kunnen thuis online werken en regelen hun schoolzaken na een jaar zelfstandig.'),
    (15, 'ENE-2026', 'Jeugdhuis Het Baken', 'NL', 32500.00, 46000.00,
     '2026-11-16T14:00:00Z', '2026-12-08T10:55:00Z',
     'Nieuwe ramen met hoogrendementsglas voor het jeugdhuis',
     'Waarom: De ramen van het jeugdhuis dateren van 1978 en hebben enkel glas. In de winter blijft de grote zaal onder de 17 graden, waardoor we activiteiten moeten schrappen. We huren het gebouw van een privé-eigenaar, met een overeenkomst tot 2029.

Wat we doen: We vervangen 64 m² glas en schrijnwerk door houten ramen met hoogrendementsglas.

Resultaat: We verwachten 22 % minder gasverbruik en kunnen de zaal ook in januari en februari gebruiken, voor 140 jongeren per week.'),
    (16, 'DIG-2026', 'European Network for Digital Skills', 'NL', 28750.00, 39000.00,
     '2026-11-23T10:15:00Z', '2026-12-03T09:10:00Z',
     'Digitale hulp voor nieuwkomers in hun eigen taal',
     'Waarom: Wie pas in België aankomt, moet zich snel inschrijven bij een school, een ziekenfonds en de VDAB, en dat bijna altijd online en in een nieuwe taal.

Wat we doen: We leiden twintig nieuwkomers die al langer in het land zijn op tot digicoach. Zij helpen anderen gratis in hun eigen taal, elke week op vaste momenten in drie onthaalcentra.

Resultaat: In twaalf maanden helpen we 400 mensen met hun eerste online aanvragen in België.'),
    (17, 'ENE-2026', 'Heemkring De Drie Molens', 'NL', 14200.00, 19800.00,
     '2026-12-07T09:40:00Z', '2026-12-15T13:20:00Z',
     'Ledverlichting en ventilatie voor het documentatiecentrum',
     'Waarom: Ons documentatiecentrum heeft nog 86 tl-lampen en geen mechanische ventilatie. De vochtigheid schommelt sterk, wat slecht is voor de collectie en voor onze bezoekers. We zijn eigenaar van het gebouw.

Wat we doen: We plaatsen ledverlichting met aanwezigheidsdetectie en een ventilatiesysteem dat warmte terugwint.

Resultaat: Volgens de offerte voor de verlichting besparen we daarmee al 4.300 kWh per jaar. De ventilatie houdt de vochtigheid het hele jaar stabiel.'),
    (18, 'DIG-2026', 'Centre culturel La Passerelle', 'FR', 11600.00, 15200.00,
     '2026-12-14T15:05:00Z', '2026-12-22T10:35:00Z',
     'Ateliers sur la sécurité en ligne pour les parents',
     'Pourquoi : Beaucoup de parents se sentent dépassés par les applications que leurs enfants utilisent et ne savent pas comment réagir en cas de problème.

Ce que nous faisons : Deux formateurs animent deux séries de huit ateliers gratuits sur les mots de passe, le contrôle parental, le harcèlement en ligne et les arnaques. Une garderie est prévue pendant les ateliers.

Résultat : Soixante parents apprennent à protéger leur famille en ligne. Ceux qui le souhaitent sont ensuite suivis individuellement pendant six mois.')
) AS demo (number, call_reference, organisation_name, language, requested_amount, total_budget, created_at,
           submitted_at, title, description)
JOIN funding_call call ON call.reference = demo.call_reference
JOIN organisation ON organisation.name = demo.organisation_name;

SELECT setval('application_reference_seq', (SELECT count(*) FROM grant_application));

-- Every document is the same file, sample-document.pdf, which the application stores after this script.
INSERT INTO supporting_document (id, grant_application_id, original_filename, content_type, size_bytes,
                                 uploaded_by_oid, uploaded_at)
SELECT ('d0000000-0000-4000-8000-' || lpad(demo.number::text, 10, '0') || lpad(demo.position::text, 2, '0'))::uuid,
       application.id, demo.file_name, 'application/pdf', 45273, application.applicant_oid,
       demo.uploaded_at::timestamptz
FROM (VALUES
    (1, 1, 'projectbegroting.pdf', '2026-05-12T13:28:00Z'),
    (2, 1, 'budget-du-projet.pdf', '2026-05-28T14:03:00Z'),
    (3, 1, 'projectbegroting.pdf', '2026-06-04T09:13:00Z'),
    (4, 1, 'budget-du-projet.pdf', '2026-07-07T08:43:00Z'),
    (5, 1, 'projectbegroting.pdf', '2026-09-03T14:58:00Z'),
    (6, 1, 'projectbegroting.pdf', '2026-09-17T11:18:00Z'),
    (7, 1, 'projectbegroting.pdf', '2026-09-29T12:33:00Z'),
    (8, 1, 'projectbegroting.pdf', '2026-10-13T10:08:00Z'),
    (9, 1, 'projectbegroting.pdf', '2026-10-21T12:18:00Z'),
    (10, 1, 'budget-du-projet.pdf', '2026-11-03T09:38:00Z'),
    (11, 1, 'budget-du-projet.pdf', '2026-10-27T13:08:00Z'),
    (12, 1, 'budget-du-projet.pdf', '2026-11-17T08:28:00Z'),
    (12, 2, 'convention-de-partenariat.pdf', '2026-12-09T14:19:00Z'),
    (13, 1, 'budget-du-projet.pdf', '2026-11-05T14:38:00Z'),
    (14, 1, 'projectbegroting.pdf', '2026-11-24T12:53:00Z'),
    (15, 1, 'projectbegroting.pdf', '2026-12-08T10:43:00Z'),
    (16, 1, 'projectbegroting.pdf', '2026-12-03T08:58:00Z'),
    (17, 1, 'projectbegroting.pdf', '2026-12-15T13:08:00Z'),
    (18, 1, 'budget-du-projet.pdf', '2026-12-22T10:23:00Z')
) AS demo (number, position, file_name, uploaded_at)
JOIN grant_application application ON application.reference = 'CG-2026-' || lpad(demo.number::text, 6, '0');

INSERT INTO information_request (grant_application_id, requested_by_oid, question, reply_by, requested_at, answer,
                                 replied_at)
SELECT application.id, 'demo-assessor', demo.question, demo.reply_by::timestamptz, demo.requested_at::timestamptz,
       demo.answer, demo.replied_at::timestamptz
FROM (VALUES
    (11, '2026-11-03T09:40:00Z', '2026-11-17T23:00:00Z', NULL,
     'Votre demande ne contient ni audit énergétique ni devis, alors que l''appel demande de justifier l''économie attendue. Pouvez-vous ajouter l''un de ces documents ?',
     NULL),
    (12, '2026-11-30T10:10:00Z', '2026-12-14T23:00:00Z', '2026-12-09T14:25:00Z',
     'Votre demande mentionne quatre résidences-services, mais aucun accord écrit n''y est joint. Pouvez-vous ajouter les conventions de partenariat ? Merci également de préciser qui assure les permanences pendant les congés scolaires.',
     'Vous trouverez en annexe la convention signée par les quatre résidences. Pendant les congés scolaires, deux animatrices bénévoles assurent les permanences, comme le prévoit l''article 4 de la convention.'),
    (15, '2026-12-21T09:30:00Z', '2027-01-11T23:00:00Z', NULL,
     'De huurovereenkomst die u beschrijft, loopt af in 2029, terwijl de oproep vraagt dat u het gebouw nog minstens vijf jaar mag gebruiken. Kunt u een verlenging of een verklaring van de eigenaar toevoegen? Voeg ook de offerte van de schrijnwerker toe.',
     NULL),
    (17, '2026-12-22T10:05:00Z', '2027-01-05T23:00:00Z', NULL,
     'U vermeldt een offerte voor de verlichting, maar niet voor de ventilatie, die meer dan de helft van de kosten uitmaakt. Kunt u een offerte voor het ventilatiesysteem toevoegen, met de verwachte energiebesparing?',
     NULL)
) AS demo (number, requested_at, reply_by, replied_at, question, answer)
JOIN grant_application application ON application.reference = 'CG-2026-' || lpad(demo.number::text, 6, '0');

INSERT INTO assessment (grant_application_id, assessor_oid, eligible, recommendation, proposed_amount, comment,
                        assessed_at)
SELECT application.id, 'demo-assessor', demo.eligible, demo.recommendation, demo.proposed_amount, demo.comment,
       demo.assessed_at::timestamptz
FROM (VALUES
    (1, '2026-06-02T08:50:00Z', true, 'APPROVE', 18500.00,
     'Unieke collectie met een aantoonbaar risico op verlies. De planning is realistisch en de beeldbank blijft na het project gratis raadpleegbaar. De heemkring brengt zelf bijna 30 % van de kosten in.'),
    (2, '2026-06-18T09:20:00Z', true, 'APPROVE', 21000.00,
     'Projet de qualité, porté par une équipe de neuf bénévoles. Le poste « bornes et signalisation » dépasse les prix du marché : une réduction de 3 000 euros est proposée.'),
    (3, '2026-06-25T11:10:00Z', true, 'APPROVE', 25000.00,
     'Sterk voorstel: de tolken zitten in de regie en dove toeschouwers beslissen mee. Het bereik is goed onderbouwd met cijfers van twee eerdere proefvoorstellingen.'),
    (4, '2026-08-20T09:35:00Z', true, 'APPROVE', 25000.00,
     'Le matériel servira au-delà du projet et sera prêté à d''autres salles de la région. Budget clair, partenariat solide avec les spectateurs concernés.'),
    (5, '2026-09-22T10:15:00Z', false, 'REJECT', NULL,
     'Mooi jongerenproject, maar het gaat om nieuw werk en niet om het bewaren of ontsluiten van bestaand erfgoed. De eerste voorwaarde van de oproep is dus niet vervuld.'),
    (6, '2026-10-08T08:25:00Z', true, 'APPROVE', 25000.00,
     'Het uitleensysteem bereikt veel zalen met een beperkt budget. Negen zalen hebben al schriftelijk toegezegd.'),
    (7, '2026-10-20T09:05:00Z', true, 'APPROVE', 45000.00,
     'De besparing is goed onderbouwd met een audit en twee offertes. De kosten van de energieaudit zijn vóór de aanvraag gemaakt en komen niet in aanmerking, vandaar het lagere voorgestelde bedrag.'),
    (8, '2026-10-29T13:15:00Z', true, 'APPROVE', 15000.00,
     'Inhoudelijk een goed en haalbaar project dat aan alle voorwaarden voldoet. Het budget van de oproep is intussen wel volledig toegekend.'),
    (9, '2026-11-12T10:40:00Z', true, 'APPROVE', 30000.00,
     'Het project vult een duidelijke leemte in dorpen zonder bankkantoor. De vijf bibliotheken hebben een samenwerkingsakkoord ondertekend.'),
    (10, '2026-12-10T10:30:00Z', true, 'APPROVE', 50000.00,
     'Dossier complet, avec un audit et trois devis comparables. L''économie attendue est crédible et le risque de fermeture en hiver disparaît. Avis favorable pour le montant demandé.'),
    (11, '2026-11-24T10:20:00Z', false, 'REJECT', NULL,
     'Aucune réponse n''est arrivée avant la date limite. Sans audit ni devis, ni l''économie attendue ni le coût des travaux ne peuvent être vérifiés.'),
    (13, '2026-11-19T11:05:00Z', true, 'REJECT', NULL,
     'Les conditions de l''appel sont remplies, mais le projet reste trop vague : ni programme, ni nombre de participants, ni méthode. Le matériel représente 60 % du budget, sans explication. Avis défavorable.'),
    (14, '2026-12-15T09:45:00Z', true, 'APPROVE', 15000.00,
     'Goed project met een duidelijke doelgroep. Voor beheer en herstellingen ontbreekt een offerte, en die post lijkt te hoog ingeschat. Een subsidie van 15.000 euro volstaat om het project uit te voeren.')
) AS demo (number, assessed_at, eligible, recommendation, proposed_amount, comment)
JOIN grant_application application ON application.reference = 'CG-2026-' || lpad(demo.number::text, 6, '0');

INSERT INTO condition_check (grant_application_id, eligibility_condition_id, met)
SELECT application.id, condition.id, unmet.position IS NULL
FROM assessment
JOIN grant_application application ON application.id = assessment.grant_application_id
JOIN eligibility_condition condition ON condition.funding_call_id = application.funding_call_id
LEFT JOIN (VALUES
    (5, 0),
    (11, 3)
) AS unmet (number, position) ON application.reference = 'CG-2026-' || lpad(unmet.number::text, 6, '0')
                                AND unmet.position = condition.position;

INSERT INTO decision (grant_application_id, decision_maker_oid, outcome, granted_amount, rejection_ground, motivation,
                      decided_at)
SELECT application.id, 'demo-decision-maker', demo.outcome, demo.granted_amount, demo.rejection_ground,
       demo.motivation, demo.decided_at::timestamptz
FROM (VALUES
    (1, '2026-06-16T12:05:00Z', 'APPROVED', 18500.00, NULL,
     'Het project voldoet aan alle voorwaarden van de oproep. Het behoedt een kwetsbare collectie voor verlies en maakt ze gratis toegankelijk voor het publiek. De begroting is gedetailleerd en in verhouding tot het resultaat. Het gevraagde bedrag wordt volledig toegekend.'),
    (2, '2026-07-02T13:30:00Z', 'APPROVED', 21000.00, NULL,
     'Le projet remplit toutes les conditions de l''appel et rend accessibles des témoignages uniques. Le montant est ramené à 21 000 euros, car le coût des bornes dépasse les prix habituels pour ce type de matériel. Les autres postes sont acceptés.'),
    (3, '2026-07-09T08:45:00Z', 'APPROVED', 25000.00, NULL,
     'Het project maakt een volledig aanbod toegankelijk in plaats van een enkele voorstelling, en betrekt dove toeschouwers vanaf het begin. De voorwaarden zijn vervuld en de kosten zijn redelijk. Het gevraagde bedrag wordt toegekend.'),
    (4, '2026-09-03T12:20:00Z', 'APPROVED', 25000.00, NULL,
     'Toutes les conditions sont remplies. Le projet touche un public qui n''a aujourd''hui aucune offre dans la région et le matériel acquis restera utilisé après le projet. Le montant demandé est octroyé dans son intégralité.'),
    (5, '2026-10-06T09:40:00Z', 'REJECTED', NULL, 'INELIGIBLE',
     'De oproep steunt projecten die bestaand erfgoed bewaren of ontsluiten. De aanvraag betreft nieuwe muurschilderingen zonder band met bestaand erfgoed, zodat de eerste voorwaarde niet vervuld is. De aanvraag kan daarom niet worden goedgekeurd, los van de waarde van het project voor de jongeren.'),
    (6, '2026-10-22T13:50:00Z', 'APPROVED', 25000.00, NULL,
     'Met een beperkte investering worden veel kleine zalen toegankelijk voor slechthorende bezoekers. De voorwaarden zijn vervuld en negen zalen hebben hun medewerking bevestigd. Het gevraagde bedrag wordt toegekend. Daarmee is het budget van deze oproep volledig besteed.'),
    (7, '2026-11-05T14:10:00Z', 'APPROVED', 45000.00, NULL,
     'Het project levert een aantoonbare en blijvende energiebesparing op in een gebouw dat dagelijks gebruikt wordt. Alle voorwaarden zijn vervuld. De energieaudit is uitgevoerd vóór de indiening en komt niet voor subsidie in aanmerking. Er wordt 45.000 euro toegekend.'),
    (8, '2026-11-12T08:35:00Z', 'REJECTED', NULL, 'BUDGET_EXHAUSTED',
     'De aanvraag voldoet aan de voorwaarden en kreeg een gunstig advies. Aanvragen worden behandeld in volgorde van indiening. Het budget van 75.000 euro is op 22 oktober 2026 volledig toegekend aan eerder ingediende aanvragen, zodat er geen middelen meer beschikbaar zijn.'),
    (9, '2026-11-26T09:15:00Z', 'APPROVED', 30000.00, NULL,
     'Het project bereikt inwoners die door het verdwijnen van loketten de grootste drempel ervaren. De begeleiding is gratis, gebeurt ter plaatse en loopt een volledig jaar. De voorwaarden zijn vervuld en de begroting is evenwichtig. Het gevraagde bedrag wordt toegekend.'),
    (11, '2026-12-08T13:15:00Z', 'REJECTED', NULL, 'INCOMPLETE',
     'L''appel demande un audit énergétique ou un devis. Ce document manquait à la demande et n''a pas été transmis avant le 17 novembre 2026, malgré notre question du 3 novembre. L''économie attendue ne peut donc pas être vérifiée. L''appel reste ouvert jusqu''au 31 décembre 2028 : une nouvelle demande complète peut encore être introduite.'),
    (13, '2026-12-03T10:25:00Z', 'REJECTED', NULL, 'INSUFFICIENT_QUALITY',
     'La demande remplit les conditions de l''appel, mais elle ne permet pas de juger ce que le projet apportera. Le programme, le nombre de participants et la méthode ne sont pas décrits, et l''achat de matériel, qui représente 60 % du budget, n''est pas justifié. Une demande plus détaillée peut encore être introduite jusqu''au 31 décembre 2027.')
) AS demo (number, decided_at, outcome, granted_amount, rejection_ground, motivation)
JOIN grant_application application ON application.reference = 'CG-2026-' || lpad(demo.number::text, 6, '0');

-- Everything below follows from the rows above.
UPDATE grant_application application
SET status = CASE
                 WHEN decision.outcome IS NOT NULL THEN decision.outcome
                 WHEN assessment.assessed_at IS NOT NULL THEN 'ASSESSED'
                 WHEN request.requested_at IS NOT NULL AND request.replied_at IS NULL THEN 'INFORMATION_REQUESTED'
                 ELSE 'SUBMITTED'
             END,
    updated_at = GREATEST(application.submitted_at, request.requested_at, request.replied_at, assessment.assessed_at,
                          decision.decided_at)
FROM grant_application demo
LEFT JOIN information_request request ON request.grant_application_id = demo.id
LEFT JOIN assessment ON assessment.grant_application_id = demo.id
LEFT JOIN decision ON decision.grant_application_id = demo.id
WHERE demo.id = application.id;

UPDATE funding_call call
SET committed_amount = granted.total
FROM (SELECT application.funding_call_id, sum(decision.granted_amount) AS total
      FROM decision
      JOIN grant_application application ON application.id = decision.grant_application_id
      WHERE decision.outcome = 'APPROVED'
      GROUP BY application.funding_call_id) granted
WHERE granted.funding_call_id = call.id;

INSERT INTO audit_event (funding_call_id, event_type, actor_oid, occurred_at, details)
SELECT id, 'FUNDING_CALL_LAUNCHED', 'demo-programme-manager', created_at,
       jsonb_build_object('reference', reference, 'totalBudget', total_budget::text)
FROM funding_call;

INSERT INTO audit_event (organisation_id, event_type, actor_oid, occurred_at, details)
SELECT id, 'ORGANISATION_REGISTERED', 'demo-applicant-' || enterprise_number, created_at,
       jsonb_build_object('enterpriseNumber', enterprise_number)
FROM organisation;

INSERT INTO audit_event (grant_application_id, event_type, actor_oid, occurred_at, details)
SELECT id, 'APPLICATION_CREATED', applicant_oid, created_at,
       jsonb_build_object('fundingCallId', funding_call_id::text, 'organisationId', organisation_id::text)
FROM grant_application
UNION ALL
SELECT grant_application_id, 'DOCUMENT_ATTACHED', uploaded_by_oid, uploaded_at,
       jsonb_build_object('documentId', id::text)
FROM supporting_document
UNION ALL
SELECT id, 'APPLICATION_SUBMITTED', applicant_oid, submitted_at,
       jsonb_build_object('requestedAmount', requested_amount::text)
FROM grant_application
UNION ALL
SELECT grant_application_id, 'INFORMATION_REQUESTED', requested_by_oid, requested_at,
       jsonb_build_object('replyBy', to_char(reply_by AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"'))
FROM information_request
UNION ALL
SELECT request.grant_application_id, 'INFORMATION_PROVIDED', application.applicant_oid, request.replied_at, '{}'
FROM information_request request
JOIN grant_application application ON application.id = request.grant_application_id
WHERE request.replied_at IS NOT NULL
UNION ALL
SELECT grant_application_id, 'ASSESSMENT_RECORDED', assessor_oid, assessed_at,
       jsonb_strip_nulls(jsonb_build_object('eligible', eligible::text, 'recommendation', recommendation,
                                            'proposedAmount', proposed_amount::text))
FROM assessment
UNION ALL
SELECT grant_application_id, 'APPLICATION_' || outcome, decision_maker_oid, decided_at,
       jsonb_strip_nulls(jsonb_build_object('grantedAmount', granted_amount::text,
                                            'rejectionGround', rejection_ground))
FROM decision
ORDER BY 4;

-- Already published, so the relay never sends an e-mail for them.
INSERT INTO outbox_message (id, kind, grant_application_id, application_reference, applicant_oid, language, occurred_at,
                            published_at)
SELECT gen_random_uuid(), message.kind, application.id, application.reference, application.applicant_oid,
       application.language, message.occurred_at, message.occurred_at + INTERVAL '4 seconds'
FROM (SELECT id AS grant_application_id, 'APPLICATION_RECEIVED' AS kind, submitted_at AS occurred_at
      FROM grant_application
      UNION ALL
      SELECT grant_application_id, 'INFORMATION_REQUESTED', requested_at FROM information_request
      UNION ALL
      SELECT grant_application_id, 'DECISION_AVAILABLE', decided_at FROM decision) message
JOIN grant_application application ON application.id = message.grant_application_id;
