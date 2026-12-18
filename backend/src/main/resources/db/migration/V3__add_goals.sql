-- Goals belong to an entry and follow its rules: nobody sees them before the opening date.
-- reached is NULL until the author marks the goal after opening.
CREATE TABLE goal (
                      id       UUID PRIMARY KEY,
                      entry_id UUID         NOT NULL REFERENCES entry (id) ON DELETE CASCADE,
                      position INT          NOT NULL CHECK (position BETWEEN 1 AND 5),
                      text     VARCHAR(100) NOT NULL,
                      reached  BOOLEAN,
                      UNIQUE (entry_id, position)
);
