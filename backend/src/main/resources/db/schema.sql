-- Xiangqi Database Schema
-- MySQL 9.5.0

-- Create database
CREATE DATABASE IF NOT EXISTS xiangqi
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE xiangqi;

-- Users table
-- Lookups: id (PK), username (login), email (login). UNIQUE on username/email provide indexes.
CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    avatar VARCHAR(255) DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    UNIQUE KEY uk_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Games table
-- Indexes: (user_id, updated_at) for list/search by user + sort; (is_public, created_at) for public list.
CREATE TABLE IF NOT EXISTS games (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL DEFAULT '新棋谱',
    red_player VARCHAR(100) DEFAULT NULL,
    black_player VARCHAR(100) DEFAULT NULL,
    event VARCHAR(200) DEFAULT NULL,
    game_date DATE DEFAULT NULL,
    result VARCHAR(20) DEFAULT NULL COMMENT 'red_win, black_win, draw, unknown',
    comment TEXT DEFAULT NULL,
    game_data JSON NOT NULL COMMENT 'Move tree and board state data',
    is_public TINYINT(1) NOT NULL DEFAULT 0,
    view_count INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_games_user_updated (user_id, updated_at),
    INDEX idx_games_public_created (is_public, created_at),
    CONSTRAINT fk_games_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Tags table
CREATE TABLE IF NOT EXISTS tags (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    name VARCHAR(50) NOT NULL,
    color VARCHAR(20) DEFAULT '#409EFF' COMMENT 'Hex color code',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_tag (user_id, name),
    INDEX idx_user_id (user_id),
    CONSTRAINT fk_tags_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Game-Tags relationship table
CREATE TABLE IF NOT EXISTS game_tags (
    game_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,
    PRIMARY KEY (game_id, tag_id),
    INDEX idx_game_id (game_id),
    INDEX idx_tag_id (tag_id),
    CONSTRAINT fk_game_tags_game FOREIGN KEY (game_id) REFERENCES games(id) ON DELETE CASCADE,
    CONSTRAINT fk_game_tags_tag FOREIGN KEY (tag_id) REFERENCES tags(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Favorites table
CREATE TABLE IF NOT EXISTS favorites (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    game_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_game (user_id, game_id),
    INDEX idx_user_id (user_id),
    INDEX idx_game_id (game_id),
    CONSTRAINT fk_favorites_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_favorites_game FOREIGN KEY (game_id) REFERENCES games(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Analysis cache table (for Pikafish engine results)
CREATE TABLE IF NOT EXISTS analysis_cache (
    id BIGINT NOT NULL AUTO_INCREMENT,
    game_id BIGINT DEFAULT NULL,
    position_fen VARCHAR(100) NOT NULL COMMENT 'Position FEN string',
    analysis_data JSON NOT NULL COMMENT 'Engine analysis results',
    depth INT NOT NULL DEFAULT 20,
    multi_pv INT NOT NULL DEFAULT 3,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_fen_depth (position_fen, depth, multi_pv),
    INDEX idx_game_id (game_id),
    INDEX idx_position_fen (position_fen),
    CONSTRAINT fk_analysis_game FOREIGN KEY (game_id) REFERENCES games(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
