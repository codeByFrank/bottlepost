-- An entry can carry one memory link: a link, a short label and a sentence about why it goes into the bottle.
-- It follows the rules of the entry text: nobody sees it before the opening date.
-- Label and note only exist together with a link.
ALTER TABLE entry
    ADD COLUMN link_url   VARCHAR(2048),
    ADD COLUMN link_label VARCHAR(80),
    ADD COLUMN link_note  VARCHAR(240),
    ADD CONSTRAINT entry_link_needs_url CHECK (link_url IS NOT NULL OR (link_label IS NULL AND link_note IS NULL));
