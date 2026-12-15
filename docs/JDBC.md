# TagNex database checks

Follow [Getting started](../README.md#getting-started) to configure MySQL. [DBConnection](../src/database/DBConnection.java) reads `db.properties` from the working directory. Opening the login screen alone does not test the connection.

Use a separate MySQL Workbench tab with auto-commit enabled. All queries below are read-only.

## Confirm the database and tables

```sql
USE tagnex_phase2;
SELECT DATABASE() AS active_database;
SHOW TABLES;
```

[The schema](../database/schema.sql) defines nine tables.

| Tables | What to check |
| --- | --- |
| `users` | One admin and any registered operators |
| `owners`, `vehicles` | Each registration belongs to one owner |
| `wallets`, `tags` | A vehicle can have one tag. Several tags can share a wallet. |
| `toll_plazas`, `toll_lanes`, `toll_rates` | Each new plaza gets one lane and one rate per category |
| `transactions` | Recharges and tolls share a history. Only tolls have a passage ID. |

## Check a wallet after a payment

For `WAL-101`, query the numeric key `101`. Change the number in both queries for a different wallet.

```sql
SELECT wallet_id, owner_id, balance_paise / 100 AS balance_rupees
FROM wallets
WHERE wallet_id = 101;

SELECT transaction_id, tx_type, status, passage_id,
       amount_paise / 100 AS amount_rupees,
       balance_after_paise / 100 AS balance_after_rupees, created_at
FROM transactions
WHERE wallet_id = 101
ORDER BY created_at DESC, transaction_id DESC;
```

After a successful recharge or toll, the latest balance in history should match the wallet. A failed toll records the attempted fee and leaves the balance unchanged. A matching retry returns the original transaction without adding a row.

## Verify the collection report

```sql
SELECT COUNT(*) AS tolls,
       COUNT(CASE WHEN status = 'SUCCESS' THEN 1 END) AS successful,
       COUNT(CASE WHEN status = 'FAILED' THEN 1 END) AS failed,
       COALESCE(SUM(CASE WHEN status = 'SUCCESS' THEN amount_paise END), 0) / 100 AS revenue_rupees
FROM transactions
WHERE tx_type = 'TOLL';

SELECT CONCAT('P', plaza_id) AS plaza, SUM(amount_paise) / 100 AS revenue_rupees
FROM transactions
WHERE tx_type = 'TOLL' AND status = 'SUCCESS'
GROUP BY plaza_id
ORDER BY revenue_rupees DESC;
```

Compare these results with menus `5.1` and `5.2`. The untouched [demo dataset](../README.md#demo-data) has 14 tolls and ₹1,185 in revenue. Loading that dataset clears existing business records. These checks work on your current data without a reset.

## Check a duplicate passage

Run `6.2` with an active tag and a funded wallet. Substitute the passage ID shown in the terminal.

```sql
SELECT transaction_id, passage_id, tag_id, plaza_id, lane_id, status, created_at
FROM transactions
WHERE passage_id = 'PSG-115';
```

Expect one row for the five workers. [TollPaymentService](../src/service/TollPaymentService.java) holds a shared lock on the tag and an update lock on the wallet while processing the passage. Each worker uses its own connection. The sequential ID counter is local to the Java process, so use a single running copy of the app per database.
