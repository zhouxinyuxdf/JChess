-- Add database indexes for users and games (query performance).
-- Run this on existing databases. New installs use schema.sql which already defines these.
-- MySQL 9.5.0 / 8.x

USE xiangqi;

-- Games: composite indexes for common query patterns
-- (user_id, updated_at) -> list/search by user ordered by updated_at; COUNT by user_id
ALTER TABLE games ADD INDEX idx_games_user_updated (user_id, updated_at);

-- (is_public, created_at) -> public games list ordered by created_at; COUNT is_public
ALTER TABLE games ADD INDEX idx_games_public_created (is_public, created_at);

-- Optional cleanup: drop old single-column indexes if your schema had them.
-- Skip these lines if you get "check that column/key exists" (e.g. fresh install from current schema.sql).
-- ALTER TABLE games DROP INDEX idx_user_id, DROP INDEX idx_created_at, DROP INDEX idx_is_public;
-- ALTER TABLE users DROP INDEX idx_username, DROP INDEX idx_email;
