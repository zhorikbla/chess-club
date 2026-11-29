ALTER TABLE users   
    ADD COLUMN password_hash VARCHAR(255),
    ADD COLUMN public_id UUID NOT NULL DEFAULT gen_random_uuid(),
    ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN locked_until TIMESTAMP WITH TIME ZONE;

ALTER TABLE users
    ADD CONSTRAINT users_public_id_unique UNIQUE (public_id);


ALTER TABLE tournaments
    ADD COLUMN public_id UUID NOT NULL DEFAULT gen_random_uuid(),
    ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE tournaments
    ADD CONSTRAINT tournament_public_id_unique UNIQUE(public_id);
ALTER TABLE registrations
    ADD COLUMN public_id UUID NOT NULL DEFAULT gen_random_uuid(),
    ADD COLUMN registration_code VARCHAR(30),
    ADD COLUMN is_archived BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN rating_eligible BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN version INTEGER NOT NULL DEFAULT 0;

UPDATE registrations
SET registration_code='REG-' || LPAD(id::TEXT, 6, '0');

UPDATE registrations r
SET rating_eligible =
    (t.min_rating IS NULL OR u.rating>=t.min_rating) 
    AND
    (t.max_rating IS NULL OR u.rating <= t.max_rating)
FROM users u, tournaments t
WHERE r.user_id = u.id
    AND r.tournament_id = t.id;
ALTER TABLE registrations
    ALTER COLUMN registration_code SET NOT NULL;

ALTER TABLE registrations
    ADD CONSTRAINT registrations_public_id_unique UNIQUE (public_id),
    ADD CONSTRAINT registrations_code_unique UNIQUE (registration_code),
    ADD CONSTRAINT registrations_version_non_negative CHECK (version>=0);

CREATE INDEX registrations_archive_idx
    ON REGISTRATIONS (is_archived);

DROP INDEX registrations_one_active_per_player;

CREATE UNIQUE INDEX registrations_one_active_per_player
    ON registrations (user_id, tournament_id)
    WHERE is_archived = FALSE
      AND status IN ('PENDING', 'CONFIRMED');

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role VARCHAR(20) NOT NULL,
    CONSTRAINT user_role_pk PRIMARY KEY (user_id, role),
    CONSTRAINT user_roles_role_valid
        CHECK (role IN('VIEWER', 'EDITOR', 'ADMIN'))
);

INSERT INTO user_roles(user_id, role)
SELECT id,
        CASE role
            WHEN 'ADMIN' THEN 'ADMIN'
            ELSE 'VIEWER'
        END
FROM users;

CREATE TABLE registration_tags(
    registration_id BIGINT NOT NULL 
        REFERENCES registrations (id) ON DELETE CASCADE,
    tag VARCHAR(40) NOT NULL,
    CONSTRAINT registration_tags_pk PRIMARY KEY (registration_id, tag),
    CONSTRAINT registration_tags_not_blank CHECK (BTRIM(tag) <> '')

);

CREATE TABLE registration_notes (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    registration_id BIGINT NOT NULL
        REFERENCES registrations (id) ON DELETE CASCADE,
    author_user_id BIGINT NOT NULL
        REFERENCES users (id) ON DELETE RESTRICT,
    body TEXT NOT NULL,
    is_pinned BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT registration_notes_body_not_blank CHECK(BTRIM(body)<>'')

);

CREATE INDEX registration_notes_registration_idx
    ON registration_notes (registration_id);

CREATE TABLE refresh_sessions(
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT refresh_sessions_expiration_order
        CHECK (expires_at > created_at)

);

CREATE INDEX refresh_sessions_user_idx
    ON refresh_sessions (user_id);

CREATE TABLE audit_events (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT REFERENCES users (id) ON DELETE SET NULL,
    event_type VARCHAR(80) NOT NULL,
    entity_type VARCHAR(40) NOT NULL,
    entity_public_id UUID,
    correlation_id UUID NOT NULL,
    description VARCHAR(500),
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX audit_events_user_idx
    ON audit_events (user_id);

CREATE INDEX audit_events_time_idx
    ON audit_events (occurred_at);
