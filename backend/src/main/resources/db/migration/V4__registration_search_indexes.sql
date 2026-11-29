CREATE INDEX IF NOT EXISTS idx_registrations_status_archived
    ON registrations (status, is_archived);

CREATE INDEX IF NOT EXISTS idx_registrations_tournament_archived
    ON registrations (tournament_id, is_archived);

CREATE INDEX IF NOT EXISTS idx_registrations_rating_eligible
    ON registrations (rating_eligible);

CREATE INDEX IF NOT EXISTS idx_registration_tags_tag
    ON registration_tags (tag);
