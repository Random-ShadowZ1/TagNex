-- Run in MySQL Workbench or the mysql client. Existing records are preserved.
CREATE DATABASE IF NOT EXISTS tagnex CHARACTER SET utf8mb4;
USE tagnex;

CREATE TABLE IF NOT EXISTS users (
    user_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARBINARY(32) NOT NULL,
    salt VARBINARY(16) NOT NULL,
    iterations INT NOT NULL CHECK (iterations > 0),
    role ENUM('ADMIN', 'OPERATOR') NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS owners (
    owner_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL CHECK (CHAR_LENGTH(TRIM(name)) > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vehicles (
    registration_number VARCHAR(15) PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    category ENUM('CAR', 'BUS', 'TRUCK') NOT NULL,
    FOREIGN KEY (owner_id) REFERENCES owners(owner_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS wallets (
    wallet_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    owner_id BIGINT NOT NULL,
    balance_paise BIGINT NOT NULL DEFAULT 0 CHECK (balance_paise >= 0),
    FOREIGN KEY (owner_id) REFERENCES owners(owner_id)
) ENGINE=InnoDB AUTO_INCREMENT=101;

CREATE TABLE IF NOT EXISTS tags (
    tag_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    registration_number VARCHAR(15) NOT NULL UNIQUE,
    wallet_id BIGINT NOT NULL,
    status ENUM('ACTIVE', 'BLOCKED') NOT NULL DEFAULT 'ACTIVE',
    FOREIGN KEY (registration_number) REFERENCES vehicles(registration_number),
    FOREIGN KEY (wallet_id) REFERENCES wallets(wallet_id)
) ENGINE=InnoDB AUTO_INCREMENT=101;

CREATE TABLE IF NOT EXISTS toll_plazas (
    plaza_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS toll_lanes (
    plaza_id BIGINT NOT NULL,
    lane_id VARCHAR(40) NOT NULL,
    category ENUM('CAR', 'BUS', 'TRUCK') NOT NULL,
    PRIMARY KEY (plaza_id, lane_id),
    UNIQUE (plaza_id, category),
    FOREIGN KEY (plaza_id) REFERENCES toll_plazas(plaza_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS toll_rates (
    plaza_id BIGINT NOT NULL,
    category ENUM('CAR', 'BUS', 'TRUCK') NOT NULL,
    amount_paise BIGINT NOT NULL CHECK (amount_paise > 0),
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (plaza_id, category),
    FOREIGN KEY (plaza_id) REFERENCES toll_plazas(plaza_id)
) ENGINE=InnoDB;

-- A failed toll records the attempted fee. Only successful tolls count as revenue.
CREATE TABLE IF NOT EXISTS transactions (
    transaction_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tx_type ENUM('TOLL', 'RECHARGE') NOT NULL,
    wallet_id BIGINT NOT NULL,
    amount_paise BIGINT NOT NULL CHECK (amount_paise > 0),
    balance_after_paise BIGINT NOT NULL CHECK (balance_after_paise >= 0),
    status ENUM('SUCCESS', 'FAILED', 'PENDING') NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    passage_id VARCHAR(40) UNIQUE,
    tag_id BIGINT,
    plaza_id BIGINT,
    lane_id VARCHAR(40),
    message VARCHAR(255),
    FOREIGN KEY (wallet_id) REFERENCES wallets(wallet_id),
    FOREIGN KEY (tag_id) REFERENCES tags(tag_id),
    FOREIGN KEY (plaza_id, lane_id) REFERENCES toll_lanes(plaza_id, lane_id),
    INDEX (tx_type, created_at),
    CONSTRAINT valid_transaction_details CHECK (
        (tx_type = 'TOLL' AND passage_id IS NOT NULL AND CHAR_LENGTH(TRIM(passage_id)) > 0
            AND tag_id IS NOT NULL AND plaza_id IS NOT NULL AND lane_id IS NOT NULL)
        OR
        (tx_type = 'RECHARGE' AND passage_id IS NULL AND tag_id IS NULL
            AND plaza_id IS NULL AND lane_id IS NULL)
    )
) ENGINE=InnoDB AUTO_INCREMENT=101;
