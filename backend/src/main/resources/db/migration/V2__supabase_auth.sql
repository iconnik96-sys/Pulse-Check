-- PulseCheck V2: Link application users to Supabase Auth UUIDs while preserving internal BIGSERIAL PKs

ALTER TABLE users
    ADD COLUMN supabase_user_id UUID UNIQUE;

-- Allow NULL password_hash for users authenticated via Supabase Auth (existing rows, if any, remain intact)
ALTER TABLE users
    ALTER COLUMN password_hash DROP NOT NULL;

CREATE INDEX idx_users_supabase_user_id ON users(supabase_user_id);
