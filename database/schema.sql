-- Run the whole file once in MySQL Workbench.
-- Running it again keeps existing tables and data. It does not change old tables.
CREATE DATABASE IF NOT EXISTS tagnex_phase2 CHARACTER SET utf8mb4;
USE tagnex_phase2;

-- 1. Staff accounts. The first admin creates the operators.
CREATE TABLE IF NOT EXISTS users (
    user_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    -- Plain text for the classroom demo. Use dummy passwords only.
    demo_password VARCHAR(128) NOT NULL CHECK (CHAR_LENGTH(demo_password) >= 8),
    role ENUM('ADMIN', 'OPERATOR') NOT NULL,
    -- MySQL fills this column. Only one row can have 1. Many rows can have NULL.
    admin_slot TINYINT AS (
        CASE WHEN role = 'ADMIN' THEN 1 ELSE NULL END
    ) UNIQUE
);

-- 2. One owner can register several vehicles.
CREATE TABLE IF NOT EXISTS owners (
    owner_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL CHECK (TRIM(name) <> '')
);

-- 3. A registration number identifies one vehicle.
CREATE TABLE IF NOT EXISTS vehicles (
    registration_number VARCHAR(15) PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    category ENUM('CAR', 'BUS', 'TRUCK') NOT NULL,
    FOREIGN KEY (owner_id) REFERENCES owners(owner_id)
);

-- 4. All money is stored in paise. Rs. 80 is 8000 paise.
CREATE TABLE IF NOT EXISTS wallets (
    wallet_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    owner_id BIGINT NOT NULL,
    balance_paise BIGINT NOT NULL DEFAULT 0 CHECK (balance_paise >= 0),
    FOREIGN KEY (owner_id) REFERENCES owners(owner_id)
) AUTO_INCREMENT=101;

-- 5. Each vehicle can have only one FASTag.
CREATE TABLE IF NOT EXISTS tags (
    tag_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    registration_number VARCHAR(15) NOT NULL UNIQUE,
    wallet_id BIGINT NOT NULL,
    status ENUM('ACTIVE', 'BLOCKED') NOT NULL DEFAULT 'ACTIVE',
    FOREIGN KEY (registration_number) REFERENCES vehicles(registration_number),
    FOREIGN KEY (wallet_id) REFERENCES wallets(wallet_id)
) AUTO_INCREMENT=101;

-- 6. Each toll plaza has its own lanes and rates.
CREATE TABLE IF NOT EXISTS toll_plazas (
    plaza_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL
);

-- 7. Each plaza has one lane per vehicle category.
CREATE TABLE IF NOT EXISTS toll_lanes (
    plaza_id BIGINT NOT NULL,
    lane_id VARCHAR(40) NOT NULL,
    category ENUM('CAR', 'BUS', 'TRUCK') NOT NULL,
    PRIMARY KEY (plaza_id, lane_id),
    UNIQUE (plaza_id, category),
    FOREIGN KEY (plaza_id) REFERENCES toll_plazas(plaza_id)
);

-- 8. Each plaza sets a fee for each category.
CREATE TABLE IF NOT EXISTS toll_rates (
    plaza_id BIGINT NOT NULL,
    category ENUM('CAR', 'BUS', 'TRUCK') NOT NULL,
    amount_paise BIGINT NOT NULL CHECK (amount_paise > 0),
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (plaza_id, category),
    FOREIGN KEY (plaza_id) REFERENCES toll_plazas(plaza_id)
);

-- 9. Both wallet recharges and toll payments go into this history.
CREATE TABLE IF NOT EXISTS transactions (
    transaction_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tx_type ENUM('TOLL', 'RECHARGE') NOT NULL,
    wallet_id BIGINT NOT NULL,
    amount_paise BIGINT NOT NULL CHECK (amount_paise > 0),
    balance_after_paise BIGINT NOT NULL CHECK (balance_after_paise >= 0),
    status ENUM('SUCCESS', 'FAILED', 'PENDING') NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    -- One passage can be charged only once. Recharges have no passage ID.
    passage_id VARCHAR(40) UNIQUE CHECK (TRIM(passage_id) <> ''),
    tag_id BIGINT,
    plaza_id BIGINT,
    lane_id VARCHAR(40),
    message VARCHAR(255),
    FOREIGN KEY (wallet_id) REFERENCES wallets(wallet_id),
    FOREIGN KEY (tag_id) REFERENCES tags(tag_id),
    FOREIGN KEY (plaza_id, lane_id) REFERENCES toll_lanes(plaza_id, lane_id),
    INDEX (tx_type, created_at),
    -- A toll needs all four crossing details. A recharge has none.
    CHECK (
        (tx_type = 'TOLL'
            AND passage_id IS NOT NULL
            AND tag_id IS NOT NULL
            AND plaza_id IS NOT NULL
            AND lane_id IS NOT NULL)
        OR
        (tx_type = 'RECHARGE'
            AND passage_id IS NULL
            AND tag_id IS NULL
            AND plaza_id IS NULL
            AND lane_id IS NULL)
    )
) AUTO_INCREMENT=101;
