-- Quiz authoring: three small aggregates (quiz, round, question) linked by foreign keys.
-- They're separate aggregates, not one big Quiz aggregate, because Spring Data JDBC saves an
-- aggregate by deleting and re-inserting its child rows. That would give every question a new
-- ID on each edit, and Phase 2's answers reference question IDs.

CREATE TABLE quiz (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title       VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    version     INT          NOT NULL   -- optimistic locking (@Version)
);

CREATE TABLE quiz_round (
    id       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    quiz_id  BIGINT       NOT NULL REFERENCES quiz (id) ON DELETE CASCADE,
    position INT          NOT NULL CHECK (position >= 1),
    title    VARCHAR(100) NOT NULL,
    version  INT          NOT NULL,
    -- DEFERRABLE: deleting a round shifts later positions down with a single UPDATE. A
    -- non-deferred unique constraint is checked row by row and could fail midway through.
    CONSTRAINT quiz_round_position_unique UNIQUE (quiz_id, position) DEFERRABLE INITIALLY DEFERRED
);

CREATE TABLE quiz_question (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    round_id           BIGINT       NOT NULL REFERENCES quiz_round (id) ON DELETE CASCADE,
    position           INT          NOT NULL CHECK (position >= 1),
    kind               VARCHAR(20)  NOT NULL CHECK (kind IN ('MULTIPLE_CHOICE', 'FREE_TEXT')),
    prompt             VARCHAR(500) NOT NULL,
    points             INT          NOT NULL CHECK (points BETWEEN 1 AND 100),
    time_limit_seconds INT          NOT NULL CHECK (time_limit_seconds BETWEEN 5 AND 300),
    -- Multiple choice: option labels plus the index of the correct one. Choices are values
    -- that belong to their question, so they live in an array column rather than a child table.
    choices            TEXT[],
    correct_index      INT,
    -- Free text: accepted answers.
    accepted_answers   TEXT[],
    version            INT          NOT NULL,
    CONSTRAINT quiz_question_position_unique UNIQUE (round_id, position) DEFERRABLE INITIALLY DEFERRED,
    -- The database also enforces that each row has exactly the columns for its kind.
    CONSTRAINT quiz_question_kind_shape CHECK (
        (kind = 'MULTIPLE_CHOICE' AND choices IS NOT NULL AND correct_index IS NOT NULL AND accepted_answers IS NULL)
     OR (kind = 'FREE_TEXT' AND accepted_answers IS NOT NULL AND choices IS NULL AND correct_index IS NULL)
    )
);

-- No separate indexes on quiz_round.quiz_id or quiz_question.round_id: the unique constraints
-- above create indexes whose leading column is that foreign key, so lookups and the
-- ON DELETE CASCADE already use them.
