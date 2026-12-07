-- Games: one play-through of a quiz, its players, and their answers.

CREATE TABLE game (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    quiz_id             BIGINT      NOT NULL REFERENCES quiz (id) ON DELETE CASCADE,
    join_code           CHAR(6)     NOT NULL UNIQUE,
    host_token_hash     CHAR(64)    NOT NULL UNIQUE,   -- SHA-256 hex; the token itself is never stored
    status              VARCHAR(20) NOT NULL
        CHECK (status IN ('LOBBY', 'QUESTION_OPEN', 'QUESTION_CLOSED', 'FINISHED')),
    current_question_id BIGINT      REFERENCES quiz_question (id) ON DELETE SET NULL,
    question_number     INT         NOT NULL DEFAULT 0 CHECK (question_number >= 0),
    question_deadline   TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL,
    finished_at         TIMESTAMPTZ,
    version             INT         NOT NULL
);

-- The deadline scheduler polls for open questions past their deadline every second.
CREATE INDEX game_open_deadline_idx ON game (question_deadline) WHERE status = 'QUESTION_OPEN';
-- Keyset pagination over finished games (Phase 5): newest first, id as tie-breaker.
CREATE INDEX game_finished_idx ON game (finished_at DESC, id DESC) WHERE status = 'FINISHED';

CREATE TABLE player (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    game_id      BIGINT      NOT NULL REFERENCES game (id) ON DELETE CASCADE,
    display_name VARCHAR(20) NOT NULL,
    token_hash   CHAR(64)    NOT NULL UNIQUE,
    joined_at    TIMESTAMPTZ NOT NULL
);

-- Names are unique per game, ignoring case ("Gran" and "gran" are the same person).
-- An expression index, because a plain UNIQUE constraint can't apply lower().
CREATE UNIQUE INDEX player_game_name_unique ON player (game_id, lower(display_name));

CREATE TABLE answer (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    game_id        BIGINT       NOT NULL REFERENCES game (id) ON DELETE CASCADE,
    player_id      BIGINT       NOT NULL REFERENCES player (id) ON DELETE CASCADE,
    question_id    BIGINT       NOT NULL REFERENCES quiz_question (id) ON DELETE CASCADE,
    choice_index   INT,
    text           VARCHAR(200),
    awarded_points INT          NOT NULL CHECK (awarded_points >= 0),
    marked_by      VARCHAR(10)  NOT NULL CHECK (marked_by IN ('AUTO', 'HOST')),
    submitted_at   TIMESTAMPTZ  NOT NULL,
    version        INT          NOT NULL,
    CONSTRAINT answer_one_per_question UNIQUE (player_id, question_id),
    CONSTRAINT answer_has_one_value CHECK ((choice_index IS NULL) <> (text IS NULL))
);

-- Host marking screen and leaderboard: all answers in a game, per question.
CREATE INDEX answer_game_question_idx ON answer (game_id, question_id);
