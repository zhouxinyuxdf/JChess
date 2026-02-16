-- Fix for JSON Depth Issue
-- This migration changes game_data and analysis_data from JSON to LONGTEXT
-- to avoid MySQL's 100-level depth limit

USE xiangqi;

-- Backup note: Before running this migration, backup your data:
-- mysqldump -u root -p xiangqi games analysis_cache > backup_before_migration.sql

-- Change games.game_data from JSON to LONGTEXT
ALTER TABLE games MODIFY COLUMN game_data LONGTEXT NOT NULL COMMENT 'Move tree and board state data (stored as JSON string)';

-- Change analysis_cache.analysis_data from JSON to LONGTEXT  
ALTER TABLE analysis_cache MODIFY COLUMN analysis_data LONGTEXT NOT NULL COMMENT 'Engine analysis results (stored as JSON string)';

-- Verify the changes
SHOW CREATE TABLE games;
SHOW CREATE TABLE analysis_cache;
