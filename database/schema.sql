-- Chess Legends: Beng Beng
-- Skema MariaDB / MySQL Bentuk Normal Ketiga (3NF)

CREATE DATABASE IF NOT EXISTS chess_legends
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE chess_legends;

-- 1. Master pemain (tanpa kolom agregat turunan wins/losses/draws/games_played)
CREATE TABLE IF NOT EXISTS players (
    player_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    username VARCHAR(32) NOT NULL,
    pin_hash CHAR(64) NOT NULL,
    elo_rating INT NOT NULL DEFAULT 1200,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (player_id),
    UNIQUE KEY uq_players_username (username),
    KEY idx_players_elo (elo_rating)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Referensi kontrol waktu agar batas jam tidak terduplikasi di tabel pertandingan
CREATE TABLE IF NOT EXISTS time_controls (
    time_control_code VARCHAR(16) NOT NULL,
    initial_time_ms INT UNSIGNED NOT NULL,
    ai_max_think_ms INT UNSIGNED NOT NULL,
    PRIMARY KEY (time_control_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO time_controls (time_control_code, initial_time_ms, ai_max_think_ms)
VALUES
    ('NORMAL', 600000, 2000),
    ('BLITZ', 180000, 900),
    ('FLASH', 60000, 250)
ON DUPLICATE KEY UPDATE
    initial_time_ms = VALUES(initial_time_ms),
    ai_max_think_ms = VALUES(ai_max_think_ms);

-- 3. Header pertandingan (ai_difficulty NULL = Local PvP; winner_color NULL = Draw)
CREATE TABLE IF NOT EXISTS matches (
    match_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    white_player_id INT UNSIGNED NULL,
    black_player_id INT UNSIGNED NULL,
    time_control_code VARCHAR(16) NOT NULL,
    ai_difficulty ENUM('EASY', 'MEDIUM', 'HARD') NULL,
    winner_color ENUM('WHITE', 'BLACK') NULL,
    end_reason ENUM(
        'CHECKMATE',
        'TIMEOUT',
        'RESIGNATION',
        'STALEMATE',
        'INSUFFICIENT_MATERIAL',
        'FIFTY_MOVE_RULE'
    ) NOT NULL,
    white_elo_delta SMALLINT NOT NULL DEFAULT 0,
    black_elo_delta SMALLINT NOT NULL DEFAULT 0,
    started_at DATETIME NOT NULL,
    finished_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (match_id),
    KEY idx_matches_white_player (white_player_id),
    KEY idx_matches_black_player (black_player_id),
    KEY idx_matches_finished_at (finished_at),
    CONSTRAINT fk_matches_white_player
        FOREIGN KEY (white_player_id) REFERENCES players (player_id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_matches_black_player
        FOREIGN KEY (black_player_id) REFERENCES players (player_id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_matches_time_control
        FOREIGN KEY (time_control_code) REFERENCES time_controls (time_control_code)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Rincian langkah atomik per ply (ply ganjil = Putih, ply genap = Hitam)
CREATE TABLE IF NOT EXISTS match_moves (
    match_id INT UNSIGNED NOT NULL,
    ply_number SMALLINT UNSIGNED NOT NULL,
    piece_type ENUM('PAWN', 'KNIGHT', 'BISHOP', 'ROOK', 'QUEEN', 'KING') NOT NULL,
    action_type ENUM('NORMAL_MOVE', 'SKILL') NOT NULL,
    from_square CHAR(2) NOT NULL,
    to_square CHAR(2) NOT NULL,
    captured_piece ENUM('PAWN', 'KNIGHT', 'BISHOP', 'ROOK', 'QUEEN') NULL,
    PRIMARY KEY (match_id, ply_number),
    CONSTRAINT fk_match_moves_match
        FOREIGN KEY (match_id) REFERENCES matches (match_id)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- View bacaan leaderboard untuk menghindari penyimpanan kolom agregat redundan
CREATE OR REPLACE VIEW v_leaderboard AS
SELECT
    p.player_id,
    p.username,
    p.elo_rating,
    COUNT(m.match_id) AS games_played,
    COALESCE(SUM(CASE
        WHEN (m.white_player_id = p.player_id AND m.winner_color = 'WHITE')
          OR (m.black_player_id = p.player_id AND m.winner_color = 'BLACK')
        THEN 1 ELSE 0
    END), 0) AS wins,
    COALESCE(SUM(CASE
        WHEN (m.white_player_id = p.player_id AND m.winner_color = 'BLACK')
          OR (m.black_player_id = p.player_id AND m.winner_color = 'WHITE')
        THEN 1 ELSE 0
    END), 0) AS losses,
    COALESCE(SUM(CASE
        WHEN m.match_id IS NOT NULL AND m.winner_color IS NULL
        THEN 1 ELSE 0
    END), 0) AS draws
FROM players p
LEFT JOIN matches m
    ON p.player_id = m.white_player_id
    OR p.player_id = m.black_player_id
GROUP BY p.player_id, p.username, p.elo_rating;
