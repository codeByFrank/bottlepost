CREATE TABLE bottle_member (
                               id        UUID PRIMARY KEY,
                               bottle_id UUID                     NOT NULL REFERENCES bottle (id),
                               user_id   UUID                     NOT NULL REFERENCES app_user (id),
                               joined_at TIMESTAMP WITH TIME ZONE NOT NULL,
                               UNIQUE (bottle_id, user_id)
);

CREATE INDEX idx_bottle_member_user ON bottle_member (user_id);

CREATE TABLE invitation (
                            code       VARCHAR(64) PRIMARY KEY,
                            bottle_id  UUID                     NOT NULL UNIQUE REFERENCES bottle (id),
                            created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Every existing bottle: its creator becomes its first member and it gets an invite code.
INSERT INTO bottle_member (id, bottle_id, user_id, joined_at)
SELECT gen_random_uuid(), id, creator_id, created_at
FROM bottle;

INSERT INTO invitation (code, bottle_id, created_at)
SELECT replace(gen_random_uuid()::text, '-', ''), id, created_at
FROM bottle;
