TRUNCATE TABLE role RESTART IDENTITY CASCADE;
TRUNCATE TABLE organisation_unit RESTART IDENTITY CASCADE;
TRUNCATE TABLE certificate_type RESTART IDENTITY CASCADE;
TRUNCATE TABLE leadership_experience_type RESTART IDENTITY CASCADE;
TRUNCATE TABLE experience_type RESTART IDENTITY CASCADE;
TRUNCATE TABLE degree_type RESTART IDENTITY CASCADE;
TRUNCATE TABLE tag RESTART IDENTITY CASCADE;
TRUNCATE TABLE certificate_type_tag RESTART IDENTITY CASCADE;
TRUNCATE TABLE member RESTART IDENTITY CASCADE;
TRUNCATE TABLE experience RESTART IDENTITY CASCADE;
TRUNCATE TABLE degree RESTART IDENTITY CASCADE;
TRUNCATE TABLE certificate RESTART IDENTITY CASCADE;
TRUNCATE TABLE leadership_experience RESTART IDENTITY CASCADE;
TRUNCATE TABLE calculation RESTART IDENTITY CASCADE;
TRUNCATE TABLE experience_calculation RESTART IDENTITY CASCADE;
TRUNCATE TABLE degree_calculation RESTART IDENTITY CASCADE;
TRUNCATE TABLE certificate_calculation RESTART IDENTITY CASCADE;
TRUNCATE TABLE leadership_experience_calculation RESTART IDENTITY CASCADE;

INSERT INTO role (name, is_management)
VALUES
    ('Administrator', TRUE),
    ('Manager', TRUE),
    ('Team Lead', TRUE),
    ('Developer', FALSE),
    ('Intern', FALSE),
    ('Extern', FALSE),
    ('Consultant', FALSE);

INSERT INTO organisation_unit (name)
VALUES
    ('/zh'),
    ('/mobility'),
    ('/bbt'),
    ('/mid');

INSERT INTO certificate_type (name, points, deleted_at, comment, effort, exam_duration, link, exam_type, publisher, link_error_count, link_last_checked_at)
VALUES
    ('CompTIA A+', 5.0, NULL, 'Entry-level IT certification covering hardware, software, and troubleshooting', 5, 120, 'https://example.com/', 'MULTIPLE_CHOICE', 'Puzzle ITC', 0, NULL),
    ('Cisco CCNA', 7.5, '2023-06-20 14:21:27.063055', 'Cisco Certified Network Associate – networking fundamentals and routing/switching', 5, 120, 'https://example.com/', 'MULTIPLE_CHOICE', 'Puzzle ITC', 0, NULL),
    ('Microsoft 365 Administrator Associate', 6.0, NULL, 'Cloud and productivity administration in Microsoft 365 environments', 5, 120, 'https://example.com/', 'MULTIPLE_CHOICE', 'Puzzle ITC', 0, NULL),
    ('AWS Certified Solutions Architect – Associate', 8.0, NULL, 'Amazon Web Services cloud design and deployment certification', 5, 120, 'https://example.com/', 'MULTIPLE_CHOICE', 'Puzzle ITC', 0, NULL),
    ('ITIL 4 Foundation', 4.0, NULL, 'Certification in IT service management best practices', 5, 120, 'https://example.com/', 'MULTIPLE_CHOICE', 'Puzzle ITC', 0, NULL),
    ('Google IT Support Professional', 5.5, NULL, 'Foundational IT skills including networking, OS, and security basics', 5, 120, 'https://example.com/', 'MULTIPLE_CHOICE', 'Puzzle ITC', 0, NULL),
    ('Red Hat Certified System Administrator (RHCSA)', 7.0, NULL, 'Linux administration and system management certification', 5, 120, 'https://example.com/', 'MULTIPLE_CHOICE', 'Puzzle ITC', 0, NULL),
    ('Certified Information Systems Security Professional (CISSP)', 9.0, NULL, 'Advanced cybersecurity certification for security leadership roles', 5, 120, 'https://example.com/', 'MULTIPLE_CHOICE', 'Puzzle ITC', 0, NULL),
    ('Project Management Professional (PMP)', 8.5, NULL, 'Globally recognized project management certification', 5, 120, 'https://example.com/', 'MULTIPLE_CHOICE', 'Puzzle ITC', 0, NULL),
    ('Microsoft Certified: Azure Administrator Associate', 7.5, NULL, 'Managing Azure cloud services and resources', 5, 120, 'https://example.com/', 'MULTIPLE_CHOICE', 'Puzzle ITC', 0, NULL);

INSERT INTO leadership_experience_type (name, points, comment, experience_kind, deleted_at)
VALUES
    ('Führungskurs', 5, 'Leadership training', 'LEADERSHIP_TRAINING', NULL),
    ('Skicamp Leiter', 2, 'Youth and sport', 'YOUTH_AND_SPORT', NULL),
    ('Soldat', 7.5, 'Military function', 'MILITARY_FUNCTION', NULL);

INSERT INTO experience_type (name, highly_relevant_points, limited_relevant_points, little_relevant_points)
VALUES
    ('Praktikum', 2, 1.33, 0.67),
    ('Berufserfahrung', 3, 2, 1),
    ('Nebenerwerb', 3, 2, 1);

INSERT INTO degree_type (name, highly_relevant_points, limited_relevant_points, little_relevant_points)
VALUES
    ('Bachelor''s Degree', 21.575, 16.5, 11),
    ('Master''s Degree', 25, 17.99, 15.325),
    ('PhD', 16, 13.555, 10.25),
    ('Associate Degree', 11, 9.5, 5.75);

INSERT INTO tag (name)
VALUES
    ('Machine learning'),
    ('GitLab Sales Core'),
    ('AWSA01'),
    ('Berufsbildner'),
    ('GitLab 101');

INSERT INTO certificate_type_tag (certificate_type_id, tag_id)
VALUES
    (1, 1),
    (3, 2),
    (4, 3),
    (7, 4),
    (10, 4),
    (10, 5);

INSERT INTO member (first_name, last_name, ldap_name, abbreviation, employment_state, date_of_hire, birth_date, organisation_unit, ptime_id, last_successful_sync, sync_error_count)
VALUES
    ('Lena', 'Müller', 'lmueller', 'LM', 'MEMBER', '2021-07-15', '1999-08-10', 1, NULL, NULL, NULL),
    ('Jonas', 'Schmidt', 'jschmidt', 'JS', 'MEMBER', '2020-06-01', '1998-03-03', 2, 2, '2025-01-28', 0),
    ('Sophie', 'Keller', 'skeller', 'SK', 'APPLICANT', '2019-11-22', '1999-02-28', 3, 3, '2025-01-28', 0),
    ('Tobias', 'Weber', 'tweber', 'TW', 'APPLICANT', '2022-02-14', '2000-07-06', 4, 4, '2025-01-28', 0),
    ('Mara', 'Becker', 'mbecker', 'MB', 'EX_MEMBER', '2023-01-09', '2001-08-05', NULL, 5, '2025-01-28', 0),
    ('Felix', 'Hofmann', 'fhofmann', 'FH', 'EX_MEMBER', '2021-09-17', '2000-02-29', 1, 6, '2025-01-28', 0),
    ('Jaya', 'Norris', 'gl', 'JN', 'MEMBER', '2021-09-17', '2000-02-29', 1, NULL, NULL, NULL),
    ('Abraham', 'Woodard', 'member', 'AW', 'MEMBER', '2021-09-17', '2004-02-29', 3, NULL, NULL, NULL),
    ('Ashleigh', 'Russell', 'arussell', 'AR', 'APPLICANT', NULL, '1998-02-19', NULL, NULL, NULL, NULL);

INSERT INTO experience (member_id, name, employer, percent, experience_type_id, comment, start_date, end_date)
SELECT
    m.id,
    (ARRAY['Junior Software Engineer', 'Backend Developer', 'Cloud & DevOps Engineer', 'Freelance Web Developer'])[gs],
    (ARRAY['TechNova Solutions', 'SwissData GmbH', 'Puzzle ITC', 'Freelance'])[gs],
    (ARRAY[80, 100, 90, 50])[gs],
    (ARRAY[1, 2, 2, 3])[gs],
    'Experience #' || gs || ' for ' || m.first_name || ' ' || m.last_name,
    MAKE_DATE(2017 + gs, 1, 1),
    CASE WHEN gs = 3 THEN NULL ELSE MAKE_DATE(2018 + gs, 12, 31) END
FROM member m
CROSS JOIN generate_series(1, 4) AS gs;

INSERT INTO degree (member_id, name, institution, completed, degree_type_id, start_date, end_date, comment)
SELECT
    m.id,
    (ARRAY[
         'Bachelor of Science in Computer Science',
     'Master of Science in Distributed Systems',
     'PhD in Applied Informatics',
     'Associate Degree in IT Systems'
         ])[gs],
    (ARRAY['ETH Zürich', 'EPFL', 'Universität Bern', 'BFH Bern'])[gs],
    (gs <> 3),
    gs,
    MAKE_DATE(2013 + gs * 2, 9, 1),
    MAKE_DATE(2015 + gs * 2, 6, 30),
    'Degree #' || gs || ' for ' || m.first_name || ' ' || m.last_name
FROM member m
    CROSS JOIN generate_series(1, 4) AS gs;

INSERT INTO certificate (member_id, certificate_type_id, completed_at, valid_until, comment, deleted_at)
SELECT
    m.id,
    ((m.id + gs * 2 - 2) % 10) + 1,
    MAKE_DATE(2020 + gs, 3, 15),
    CASE WHEN gs = 2 THEN NULL ELSE MAKE_DATE(2023 + gs, 3, 14) END,
    'Certificate #' || gs || ' for ' || m.first_name || ' ' || m.last_name,
    NULL
FROM member m
CROSS JOIN generate_series(1, 4) AS gs;

INSERT INTO leadership_experience (member_id, leadership_experience_type_id, comment, deleted_at)
SELECT
    m.id,
    ((m.id + gs - 2) % 3) + 1,
    (ARRAY[
    'Internal leadership seminar completed',
    'Youth camp team coordination',
    'Military leadership assignment',
    'Project team onboarding lead'
    ])[gs],
    NULL
FROM member m
    CROSS JOIN generate_series(1, 4) AS gs;

INSERT INTO calculation (member_id, role_id, state, publication_date, publicized_by)
SELECT
    m.id,
    CASE WHEN r_idx = 1 THEN ((m.id - 1) % 7) + 1 ELSE ((m.id + 2) % 7) + 1 END AS role_id,
    (ARRAY['ARCHIVED', 'ACTIVE', 'DRAFT'])[c_idx] AS state,
    (ARRAY[DATE '2024-06-15', DATE '2025-02-01', NULL])[c_idx] AS publication_date,
    (ARRAY['admin_user', 'system', NULL])[c_idx] AS publicized_by
FROM member m
    CROSS JOIN generate_series(1, 2) AS r_idx
    CROSS JOIN generate_series(1, 3) AS c_idx;

INSERT INTO experience_calculation (calculation_id, experience_id, relevancy, comment)
SELECT
    c.id,
    e.id,
    (ARRAY['STRONGLY', 'NORMAL', 'POORLY'])[((c.id + e.id) % 3) + 1],
    'Evaluated for calculation #' || c.id || ' (' || c.state || ')'
FROM calculation c
    JOIN experience e ON e.member_id = c.member_id;

INSERT INTO degree_calculation (calculation_id, degree_id, comment)
SELECT
    c.id,
    d.id,
    'Degree evaluation for calculation #' || c.id || ' (' || c.state || ')'
FROM calculation c
         JOIN degree d ON d.member_id = c.member_id;

INSERT INTO degree_calculation_weight (weight, relevancy, degree_calculation_id)
SELECT
    100,
    (ARRAY['STRONGLY', 'NORMAL', 'POORLY'])[((dc.id) % 3) + 1],
    dc.id
FROM degree_calculation dc;

WITH ranked_certs AS (
    SELECT id, member_id, ROW_NUMBER() OVER (PARTITION BY member_id ORDER BY id) AS rn
    FROM certificate
)
INSERT INTO certificate_calculation (calculation_id, certificate_id)
SELECT
    c.id,
    rc.id
FROM calculation c
         JOIN ranked_certs rc ON rc.member_id = c.member_id
WHERE (c.state = 'ARCHIVED' AND rc.rn <= 2)
   OR (c.state = 'ACTIVE' AND rc.rn <= 3)
   OR (c.state = 'DRAFT' AND rc.rn <= 4);

WITH ranked_leadership AS (
    SELECT id, member_id, ROW_NUMBER() OVER (PARTITION BY member_id ORDER BY id) AS rn
    FROM leadership_experience
)
INSERT INTO leadership_experience_calculation (calculation_id, leadership_experience_id)
SELECT
    c.id,
    rl.id
FROM calculation c
         JOIN ranked_leadership rl ON rl.member_id = c.member_id
WHERE (c.state = 'ARCHIVED' AND rl.rn <= 2)
   OR (c.state = 'ACTIVE' AND rl.rn <= 3)
   OR (c.state = 'DRAFT' AND rl.rn <= 4);