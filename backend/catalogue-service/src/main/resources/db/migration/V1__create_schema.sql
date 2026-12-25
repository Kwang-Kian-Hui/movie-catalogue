CREATE TABLE genre (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name        text NOT NULL UNIQUE,
    created_at  timestamptz NOT NULL DEFAULT now(),
    updated_at  timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE movie (
    id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    title         text NOT NULL,
    description   text,
    status        text NOT NULL,
    duration      integer,
    movie_art_id  uuid,
    release_date  date,
    created_at    timestamptz NOT NULL DEFAULT now(),
    updated_at    timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT movie_title_not_blank   CHECK (length(btrim(title)) > 0),
    CONSTRAINT movie_status_valid      CHECK (status IN ('COMING_SOON', 'AIRING', 'CANCELLED', 'ENDED')),
    CONSTRAINT movie_duration_positive CHECK (duration IS NULL OR duration > 0)
);

CREATE TABLE movie_genre (
    movie_id uuid NOT NULL REFERENCES movie (id) ON DELETE CASCADE,
    genre_id uuid NOT NULL REFERENCES genre (id) ON DELETE RESTRICT,
    PRIMARY KEY (movie_id, genre_id)
);
CREATE INDEX idx_movie_genre_genre_id ON movie_genre (genre_id);

CREATE TABLE person (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name         text NOT NULL,
    description  text,
    birth_date   date,
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT person_name_not_blank CHECK (length(btrim(name)) > 0)
);

CREATE TABLE movie_credit (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    movie_id        uuid NOT NULL REFERENCES movie (id) ON DELETE CASCADE,
    person_id       uuid NOT NULL REFERENCES person (id) ON DELETE RESTRICT,
    role            text NOT NULL,
    character_name  text,
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT movie_credit_role_valid CHECK (role IN ('ACTOR', 'DIRECTOR', 'WRITER', 'PRODUCER')),
    CONSTRAINT movie_credit_unique UNIQUE NULLS NOT DISTINCT (movie_id, person_id, role, character_name)
);
CREATE INDEX idx_movie_credit_person_id ON movie_credit (person_id);