-- ============================================================================
-- TagNex Phase 2 - Showcase Demo Dataset
-- Run database/schema.sql first, then execute this whole script in Workbench.
-- WARNING: This script permanently clears all eight business tables in
-- tagnex_phase2, including wallet balances and transaction history.
-- Use a disposable demo database. Existing staff accounts are preserved.
-- Close TagNex before loading the data and restart it afterward.
-- ============================================================================

USE tagnex_phase2;

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE transactions;
TRUNCATE TABLE tags;
TRUNCATE TABLE toll_rates;
TRUNCATE TABLE toll_lanes;
TRUNCATE TABLE toll_plazas;
TRUNCATE TABLE wallets;
TRUNCATE TABLE vehicles;
TRUNCATE TABLE owners;
SET FOREIGN_KEY_CHECKS = 1;

-- 1. Staff accounts (3 on a fresh database, existing usernames are kept)
-- If no ADMIN exists yet on a fresh database, inserts a default admin / admin1234.
INSERT INTO users (username, demo_password, role)
SELECT 'admin', 'admin1234', 'ADMIN'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE role = 'ADMIN');

INSERT IGNORE INTO users (username, demo_password, role) VALUES
    ('op_rohit', 'pass1234', 'OPERATOR'),
    ('op_neha',  'pass1234', 'OPERATOR');

-- 2. Owners (5 rows: OWN-1 to OWN-5)
INSERT INTO owners (owner_id, name) VALUES
    (1, 'Aarav Sharma'),
    (2, 'Priya Verma'),
    (3, 'Kabir Logistics'),
    (4, 'Simran Kaur'),
    (5, 'Rohan Mehta');

-- 3. Vehicles (9 rows: 5 CAR, 2 BUS, 2 TRUCK; DL01ZZ9999 intentionally has no tag yet)
INSERT INTO vehicles (registration_number, owner_id, category) VALUES
    ('PB65AB1234', 1, 'CAR'),
    ('PB65CD5678', 1, 'CAR'),
    ('CH01XY4321', 2, 'CAR'),
    ('HR26DK8888', 2, 'TRUCK'),
    ('PB10EF1111', 3, 'BUS'),
    ('PB10GH2222', 3, 'TRUCK'),
    ('PB11JK3333', 4, 'CAR'),
    ('PB12LM4444', 5, 'BUS'),
    ('DL01ZZ9999', 5, 'CAR');

-- 4. Wallets (6 rows: WAL-101 to WAL-106; WAL-103 and WAL-106 are low-balance Rs. 60.00)
INSERT INTO wallets (wallet_id, owner_id, balance_paise) VALUES
    (101, 1, 110000),
    (102, 2, 82500),
    (103, 2, 6000),
    (104, 3, 263000),
    (105, 4, 50000),
    (106, 5, 6000);

-- 5. FASTags (8 rows: TAG-101 to TAG-108; TAG-107 is BLOCKED for tag-status showcase)
INSERT INTO tags (tag_id, registration_number, wallet_id, status) VALUES
    (101, 'PB65AB1234', 101, 'ACTIVE'),
    (102, 'PB65CD5678', 101, 'ACTIVE'),
    (103, 'CH01XY4321', 102, 'ACTIVE'),
    (104, 'HR26DK8888', 103, 'ACTIVE'),
    (105, 'PB10EF1111', 104, 'ACTIVE'),
    (106, 'PB10GH2222', 104, 'ACTIVE'),
    (107, 'PB11JK3333', 105, 'BLOCKED'),
    (108, 'PB12LM4444', 106, 'ACTIVE');

-- 6. Toll Plazas (4 rows: P1 to P4 so Top-3 Analytics visibly excludes rank #4)
INSERT INTO toll_plazas (plaza_id, name) VALUES
    (1, 'Ambala Express Plaza'),
    (2, 'Karnal Highway Plaza'),
    (3, 'Panipat Bypass Plaza'),
    (4, 'Ludhiana Ring Plaza');

-- 7. Toll Lanes (12 rows: 3 per plaza matching CAR / TRUCK / BUS)
INSERT INTO toll_lanes (plaza_id, lane_id, category) VALUES
    (1, 'P1-L1', 'CAR'),
    (1, 'P1-L2', 'TRUCK'),
    (1, 'P1-L3', 'BUS'),
    (2, 'P2-L1', 'CAR'),
    (2, 'P2-L2', 'TRUCK'),
    (2, 'P2-L3', 'BUS'),
    (3, 'P3-L1', 'CAR'),
    (3, 'P3-L2', 'TRUCK'),
    (3, 'P3-L3', 'BUS'),
    (4, 'P4-L1', 'CAR'),
    (4, 'P4-L2', 'TRUCK'),
    (4, 'P4-L3', 'BUS');

-- 8. Toll Rates (12 rows: varied rates per plaza; P1 matches imports/rates.csv)
INSERT INTO toll_rates (plaza_id, category, amount_paise) VALUES
    (1, 'CAR',   8000),
    (1, 'BUS',   11000),
    (1, 'TRUCK', 14000),
    (2, 'CAR',   9000),
    (2, 'BUS',   13000),
    (2, 'TRUCK', 17000),
    (3, 'CAR',   7000),
    (3, 'BUS',   10000),
    (3, 'TRUCK', 13000),
    (4, 'CAR',   8500),
    (4, 'BUS',   12000),
    (4, 'TRUCK', 15000);

-- 9. Transactions (20 rows: 6 RECHARGE TXN-101..106 + 14 TOLL TOLL-107..120)
--    Tolls: 12 SUCCESS + 2 FAILED across Today, Last 7 Days, This Month, and Older dates.
--    Revenue ranking: P1 (Rs. 490) > P2 (Rs. 310) > P3 (Rs. 300) > P4 (Rs. 85).
INSERT INTO transactions
    (transaction_id, tx_type, wallet_id, amount_paise, balance_after_paise, status, created_at, passage_id, tag_id, plaza_id, lane_id, message)
VALUES
    -- Initial Wallet Recharges
    (101, 'RECHARGE', 101, 150000, 150000, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 35 DAY), NULL, NULL, NULL, NULL, 'Wallet recharge successful'),
    (102, 'RECHARGE', 102, 100000, 100000, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 34 DAY), NULL, NULL, NULL, NULL, 'Wallet recharge successful'),
    (103, 'RECHARGE', 103,  20000,  20000, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 33 DAY), NULL, NULL, NULL, NULL, 'Wallet recharge successful'),
    (104, 'RECHARGE', 104, 300000, 300000, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 32 DAY), NULL, NULL, NULL, NULL, 'Wallet recharge successful'),
    (105, 'RECHARGE', 105,  50000,  50000, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 31 DAY), NULL, NULL, NULL, NULL, 'Wallet recharge successful'),
    (106, 'RECHARGE', 106,  16000,  16000, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 30 DAY), NULL, NULL, NULL, NULL, 'Wallet recharge successful'),

    -- Older Tolls (for Custom Date Range & All-Time history)
    (107, 'TOLL', 101,  8000, 142000, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 25 DAY), 'PSG-101', 101, 1, 'P1-L1', 'Toll payment successful'),
    (108, 'TOLL', 102,  9000,  91000, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 22 DAY), 'PSG-102', 103, 2, 'P2-L1', 'Toll payment successful'),

    -- Tolls from 9 to 12 days ago
    (109, 'TOLL', 101,  9000, 133000, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 12 DAY), 'PSG-103', 101, 2, 'P2-L1', 'Toll payment successful'),
    (110, 'TOLL', 103, 14000,   6000, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 10 DAY), 'PSG-104', 104, 1, 'P1-L2', 'Toll payment successful'),
    (111, 'TOLL', 104, 11000, 289000, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 9 DAY),  'PSG-105', 105, 1, 'P1-L3', 'Toll payment successful'),

    -- Last 7 Days Tolls
    (112, 'TOLL', 101,  7000, 126000, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 5 DAY),  'PSG-106', 102, 3, 'P3-L1', 'Toll payment successful'),
    (113, 'TOLL', 104, 13000, 276000, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 4 DAY),  'PSG-107', 105, 2, 'P2-L3', 'Toll payment successful'),
    (114, 'TOLL', 102,  8500,  82500, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 3 DAY),  'PSG-108', 103, 4, 'P4-L1', 'Toll payment successful'),
    (115, 'TOLL', 103, 17000,   6000, 'FAILED',  DATE_SUB(NOW(), INTERVAL 2 DAY),  'PSG-109', 104, 2, 'P2-L2', 'Insufficient wallet balance'),
    (116, 'TOLL', 106, 10000,   6000, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 1 DAY),  'PSG-110', 108, 3, 'P3-L3', 'Toll payment successful'),

    -- Today's Tolls (CURDATE() based so 5.7.1 Today's Collection is always populated)
    (117, 'TOLL', 101,  8000, 118000, 'SUCCESS', DATE_ADD(CURDATE(), INTERVAL 10 SECOND), 'PSG-111', 101, 1, 'P1-L1', 'Toll payment successful'),
    (118, 'TOLL', 104, 13000, 263000, 'SUCCESS', DATE_ADD(CURDATE(), INTERVAL 20 SECOND), 'PSG-112', 106, 3, 'P3-L2', 'Toll payment successful'),
    (119, 'TOLL', 101,  8000, 110000, 'SUCCESS', DATE_ADD(CURDATE(), INTERVAL 30 SECOND), 'PSG-113', 101, 1, 'P1-L1', 'Toll payment successful'),
    (120, 'TOLL', 106, 12000,   6000, 'FAILED',  DATE_ADD(CURDATE(), INTERVAL 40 SECOND), 'PSG-114', 108, 4, 'P4-L3', 'Insufficient wallet balance');

-- Keep next generated IDs aligned after demo seed rows
ALTER TABLE owners AUTO_INCREMENT = 6;
ALTER TABLE wallets AUTO_INCREMENT = 107;
ALTER TABLE tags AUTO_INCREMENT = 109;
ALTER TABLE toll_plazas AUTO_INCREMENT = 5;
ALTER TABLE transactions AUTO_INCREMENT = 121;
