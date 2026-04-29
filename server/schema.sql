-- Network Cell Analyzer schema
-- Run: mysql -u root -p < schema.sql

CREATE DATABASE IF NOT EXISTS network_cell_analyzer
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE network_cell_analyzer;

CREATE TABLE IF NOT EXISTS users (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    username     VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS devices (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    user_id     INT NOT NULL,
    android_id  VARCHAR(64) NOT NULL,
    mac_address VARCHAR(32),
    last_ip     VARCHAR(64),
    last_seen   DATETIME,
    first_seen  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uniq_user_android (user_id, android_id),
    CONSTRAINT fk_devices_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sessions (
    token      VARCHAR(64) PRIMARY KEY,
    user_id    INT NOT NULL,
    device_id  INT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sessions_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_sessions_device FOREIGN KEY (device_id) REFERENCES devices(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS cell_samples (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id       INT NOT NULL,
    operator        VARCHAR(64),
    network_type    VARCHAR(32) NOT NULL,
    signal_dbm      INT,
    sinr_db         DOUBLE,
    frequency_band  VARCHAR(32),
    cell_id         VARCHAR(64),
    sample_time     DATETIME NOT NULL,
    received_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_device_time (device_id, sample_time),
    INDEX idx_time (sample_time),
    INDEX idx_network_type (network_type),
    INDEX idx_operator (operator),
    CONSTRAINT fk_samples_device FOREIGN KEY (device_id) REFERENCES devices(id) ON DELETE CASCADE
) ENGINE=InnoDB;
