CREATE TABLE app_user (
                          id           UUID PRIMARY KEY,
                          github_id    VARCHAR(50)              NOT NULL UNIQUE,
                          display_name VARCHAR(100)             NOT NULL,
                          created_at   TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE bottle (
                        id         UUID PRIMARY KEY,
                        title      VARCHAR(100)             NOT NULL,
                        creator_id UUID                     NOT NULL REFERENCES app_user (id),
                        created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_bottle_creator ON bottle (creator_id);

CREATE TABLE round (
                       id              UUID PRIMARY KEY,
                       bottle_id       UUID                     NOT NULL REFERENCES bottle (id),
                       number          INT                      NOT NULL,
                       writing_ends_at TIMESTAMP WITH TIME ZONE NOT NULL,
                       opens_at        TIMESTAMP WITH TIME ZONE NOT NULL,
                       UNIQUE (bottle_id, number),
                       CHECK (opens_at > writing_ends_at)
);

CREATE TABLE entry (
                       id         UUID PRIMARY KEY,
                       round_id   UUID                     NOT NULL REFERENCES round (id),
                       author_id  UUID                     NOT NULL REFERENCES app_user (id),
                       text       VARCHAR(5000)            NOT NULL,
                       updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
                       UNIQUE (round_id, author_id)
);