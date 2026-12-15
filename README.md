# TagNex — Electronic Toll Collection System

**TagNex** is a modular, database-backed Java console application that simulates a real-world **FASTag Electronic Toll Collection (ETC)** network on **MySQL (JDBC)**. It enforces role-based access control (`ADMIN` vs `OPERATOR`), manages vehicle owners, polymorphic vehicles, paise-exact wallets, and FASTags, processes row-locked toll deductions with duplicate-passage replay protection, imports toll rates via CSV, exports UTF-8 digital receipts, generates revenue reports, and benchmarks concurrent toll traffic using thread pools.

![Java 17+](https://img.shields.io/badge/Java-17%2B-E76F00)
![MySQL 8.0+](https://img.shields.io/badge/MySQL-8.0%2B-00758F?logo=mysql&logoColor=white)
![JDBC Connector/J](https://img.shields.io/badge/JDBC-Connector%2FJ-2962A3)
![Interface Terminal](https://img.shields.io/badge/Interface-Terminal-15836F)
![Phase 2](https://img.shields.io/badge/Phase-2-7356B5)

---

## Table of Contents

- [Key Capabilities](#key-capabilities)
- [Architecture, Domain Model & Request Flow](#architecture-domain-model--request-flow)
- [Java & JDBC Concepts Reference](#java--jdbc-concepts-reference)
- [Technology Stack](#technology-stack)
- [Getting Started](#getting-started)
- [Login & Role-Based Access Control (RBAC)](#login--role-based-access-control-rbac)
- [Complete Menu Map](#complete-menu-map)
- [Core Workflows & Examples](#core-workflows--examples)
- [Database Schema & Transaction Rules](#database-schema--transaction-rules)
- [End-to-End Demo Walkthrough](#end-to-end-demo-walkthrough)
- [Project Structure](#project-structure)
- [File-by-File Module Breakdown](#file-by-file-module-breakdown)
- [Team Contributions](#team-contributions)
  - [Lovish](#lovish) · [Aarzoo](#aarzoo) · [Khwaish](#khwaish) · [Piyush](#piyush)
- [Testing](#testing)
- [Limitations & Upcoming Integration](#limitations--upcoming-integration)

---

## Key Capabilities

| Area | Implemented Behavior |
| --- | --- |
| **Staff & RBAC** | First-time Admin registration (database-enforced single Admin), Admin-managed Operator accounts, role-checked sign-in, and action-level permission checks (`ADMIN` vs `OPERATOR`). |
| **Owners & Vehicles** | Owner onboarding (`OWN-1+`), owner search, and polymorphic vehicle registration (`CAR`, `BUS`, `TRUCK` subclasses of `Vehicle`). |
| **Wallets & FASTags** | Integer-paise wallets (`WAL-101+`), ACID wallet recharges, owner-verified FASTag issuance (`TAG-101+`), `ACTIVE`/`BLOCKED` lifecycle, owner wallet lookup, low-balance filtering, and wallet history. |
| **Plazas, Lanes & Rates** | Unlimited plazas (`P1+`), automatic 3-lane setup per plaza (`L1` CAR, `L2` TRUCK, `L3` BUS), per-plaza rate editing, and all-or-nothing CSV rate imports with `LocalDateTime` tracking. |
| **Toll Processing** | Automatic category-to-lane resolution, row-locked wallet deduction (`SELECT ... FOR UPDATE`), `UUID` passage idempotency, failed-toll audit logging (`Rs. 0.00` deducted), and ID/passage search. |
| **Digital Receipts** | UTF-8 receipt export (`receipts/<transaction-id>.txt`) on payment or re-export by Admin (`5.7`/`5.8`) and Operator (`4.3`) without re-charging the wallet. |
| **Reports & Analytics** | System summary, plaza/category revenue totals (excluding failed tolls and recharges), filtered toll history, wallet history, and low-balance reports. |
| **Traffic Simulation** | `ExecutorService` thread pools running `TollTask` (`Callable<TollReceipt>`), 5-worker synchronized duplicate-passage testing (`CountDownLatch`), and bulk throughput benchmarking. |

---

## Architecture, Domain Model & Request Flow

TagNex follows a strict 4-layer architecture where terminal menus never write SQL and DAOs never enforce business rules:

```text
┌──────────────────────────────────────────────────────────────────────────┐
│ 1. UI Layer (src/UI)                                                     │
│    LoginMenu · RegistrationMenu · WalletTagMenu · PlazaMenu              │
│    TollRateMenu · TollMenu · ReportMenu                                  │
└────────────────────────────────────┬─────────────────────────────────────┘
                                     │ calls services + checks Role enum
                                     ▼
┌──────────────────────────────────────────────────────────────────────────┐
│ 2. Service Layer (src/service)                                           │
│    AuthService · OwnerService · VehicleService · WalletService           │
│    TagService · PlazaService · TollRateService · CSVImportService        │
│    TollPaymentService · ReportService · ReceiptExportService             │
└────────────────────────────────────┬─────────────────────────────────────┘
                                     │ opens fresh Connection per call via
                                     │ DBConnection.getConnection()
                                     ▼
┌──────────────────────────────────────────────────────────────────────────┐
│ 3. DAO & Runtime Cache Layer (src/dao, src/database, src/storage)        │
│    UserDAO · OwnerDAO · VehicleDAO · WalletDAO · TagDAO                  │
│    TollRateDAO · TransactionDAO  (+ InMemoryStore for plaza startup)     │
└────────────────────────────────────┬─────────────────────────────────────┘
                                     │ PreparedStatement / ResultSet / ACID Tx
                                     ▼
┌──────────────────────────────────────────────────────────────────────────┐
│ 4. MySQL Database (tagnex_phase2 — 9 Relational Tables)                  │
└──────────────────────────────────────────────────────────────────────────┘
```

### Domain Relationship Rules

```text
Staff (users)  ──[Login + Role]──► Admin (max 1) / Operator (multiple)
                                      │ operates console menus
                                      ▼
Owner (OWN-1)
  ├──► Vehicles (1-to-Many) : An owner can register multiple Car / Bus / Truck vehicles
  └──► Wallets  (1-to-Many) : An owner can hold one or more wallets (WAL-101+)
                                      ▲
Vehicle (PB65AB1234) ──(1-to-1)──► FASTag (TAG-101) ──(Many-to-1)──► Wallet (WAL-101)
  • Each vehicle can hold at most 1 FASTag (UNIQUE registration_number)
  • FASTag must link to a wallet belonging to the same owner
  • Multiple vehicles of the same owner can share one wallet

TollPlaza (P1, P2, ...)
  ├──► TollLanes (Fixed 3 per plaza): P1-L1 (CAR), P1-L2 (TRUCK), P1-L3 (BUS)
  └──► TollRates (3 per plaza)      : Independent fee per (plaza_id, category)
```

> **Why are lanes fixed at 3 per plaza?** Each plaza automatically creates one lane per supported category (`CAR`, `TRUCK`, `BUS`), enforced in both `PlazaService.addLane()` and MySQL `UNIQUE (plaza_id, category)`. During toll payment (`4.1`), the system automatically selects the matching lane from the vehicle's category and plaza without requiring manual lane entry. Plazas (`P1+`) and rates per plaza remain completely customizable.

### Architectural Design Decisions

- **Per-Operation JDBC Connections:** `DBConnection.getConnection()` opens a fresh connection per operation and closes it via `try-with-resources`. Concurrent workers never share a `Connection`.
- **Constructor Dependency Injection:** [TagNexApplication.java](src/app/TagNexApplication.java) serves as the composition root, wiring all services and menus cleanly at startup.
- **Exact Paise Accounting:** [Money.java](src/model/Money.java) converts decimal rupee input using `BigDecimal` (`movePointRight(2).longValueExact()`) and stores all monetary amounts in integer `long` paise (`Rs. 80.00` = `8000` paise).
- **Custom Domain Exceptions:** Invalid input, missing records, blocked tags, and insufficient balances throw typed `RuntimeException` subclasses instead of generic error codes.

---

## Java & JDBC Concepts Reference

| Concept | Project Location | How It Is Applied |
| --- | --- | --- |
| **Inheritance & Polymorphism** | `Vehicle` (`Car`, `Bus`, `Truck`); `Transaction` (`TollTransaction`, `RechargeTransaction`) | Subclasses define category identity and specialized transaction metadata under shared base types. |
| **Interfaces & Loose Coupling** | `PaymentProcessor` → `TollPaymentService` | Decouples `TollMenu` and `TollSimulation` from concrete payment execution. |
| **Enums with Behavior** | `Role`, `TagStatus`, `TransactionStatus` | `Role` encapsulates RBAC guards (`canOpen`, `canUseRegistration`, `canUseWallet`, `canUseToll`). |
| **Custom Exceptions** | `InvalidInputException`, `RecordNotFoundException`, `TagInactiveException`, `InsufficientBalanceException` | Clearly separates domain rule violations from SQL/I/O failures. |
| **JDBC Core** | `DBConnection`, all classes in `src/dao/` | `DriverManager`, parameterized `PreparedStatement`, `ResultSet` mapping, and `Statement.RETURN_GENERATED_KEYS`. |
| **ACID Transactions & Row Locks** | `WalletService`, `TollPaymentService`, `TollRateService`, `PlazaService` | `setAutoCommit(false)`, `SELECT ... FOR UPDATE`, `commit()`, and `rollback()` ensure atomic multi-table writes. |
| **Idempotency / Replay Protection** | `TollPaymentService`, `transactions.passage_id` (`UNIQUE`) | Prevents double deductions on duplicate passage requests (including concurrent SQL `1062` fallback). |
| **Modern Concurrency** | `TollTask`, `TollSimulation` | `ExecutorService` thread pools, `Callable<TollReceipt>`, `Future.get()`, `CountDownLatch`, and `awaitTermination`. |
| **File Handling & `try-with-resources`** | `CSVImportService` (`BufferedReader`), `ReceiptFileWriter` (`BufferedWriter`) | Reads CSV files line-by-line and writes UTF-8 receipt files with guaranteed stream closure. |
| **Date/Time API** | `Transaction`, `TransactionDAO`, `CSVImportService` | Uses `LocalDateTime`, `Timestamp`, and `DateTimeFormatter` for transaction and CSV import timestamps. |

---

## Technology Stack

| Technology | Role in Project |
| --- | --- |
| **Java 17+** | Core OOP, switch expressions, pattern-matching `instanceof`, `java.nio.file`, `java.time`, `java.util.concurrent` |
| **MySQL 8.0+** | Relational storage, foreign keys, `CHECK` constraints, `UNIQUE` indexes, `AUTO_INCREMENT`, `FOR UPDATE` row locking |
| **JDBC (Connector/J)** | Bundled Type-4 driver ([lib/mysql-connector-j-26.10.0.jar](lib/mysql-connector-j-26.10.0.jar)); no Maven or Gradle required |

---

## Getting Started

Each teammate runs MySQL locally on their own machine. Pulling the repo syncs source code and the MySQL Connector/J driver, while `db.properties` stays gitignored so everyone keeps their own local MySQL credentials.

### Prerequisites

- **JDK 17 or newer** — verify with `java -version` and `javac -version`
- **MySQL Server 8.0+** — running locally on port `3306` (or adjust port in `db.properties`)
- **Git** — for cloning or pulling updates

### Step-by-Step Setup (Every Teammate)

1. **Clone (first time) or pull latest code:**
   ```powershell
   # First time on a new machine:
   git clone https://github.com/Random-ShadowZ1/TagNex.git
   cd TagNex

   # Already cloned? Pull the latest updates:
   git pull origin main
   ```
   *(The JDBC driver `lib/mysql-connector-j-26.10.0.jar` is already included in the repo—no Maven or Gradle setup is required.)*

2. **Initialize the `tagnex_phase2` database:**
   - Open MySQL Workbench (or MySQL CLI), connect to your local server, open [database/schema.sql](database/schema.sql), and execute the **entire script**.
   - It creates the `tagnex_phase2` database and all 9 tables safely (`CREATE TABLE IF NOT EXISTS`). Re-running it keeps existing Phase 2 data intact.
   - *(If you already ran `schema.sql` earlier and pull later code updates from teammates, you do **not** need to recreate the database unless `schema.sql` itself changes.)*

3. **Create your local `db.properties` file:**
   Copy [db.example.properties](db.example.properties) once from the project root:
   ```powershell
   if (!(Test-Path db.properties)) { Copy-Item db.example.properties db.properties }
   ```
   Open `db.properties` and enter your own MySQL username and password:
   ```properties
   db.url=jdbc:mysql://localhost:3306/tagnex_phase2
   db.username=root
   db.password=your_local_mysql_password
   ```
   *(If you already have `db.properties` from an earlier build, just make sure `db.url` ends with `/tagnex_phase2`. In Java `.properties` files, escape any literal backslash as `\\`.)*

4. **Compile and launch (Windows PowerShell / CMD):**
   ```powershell
   .\run.cmd
   ```
   You should see the Start Screen with **1. Admin Login**, **2. Operator Login**, **3. Register Admin**, and **0. Exit**.

<details>
<summary>Compile & Run on macOS / Linux</summary>

Create `db.properties` once with `cp -n db.example.properties db.properties`, update your MySQL credentials, then run:

```sh
javac --release 17 -encoding UTF-8 -cp "lib/*" -d bin -sourcepath src src/app/TagNexApplication.java
java -cp "bin:lib/*" app.TagNexApplication
```

</details>

5. **First-run account setup inside the app:**
   - Choose **`3. Register Admin`** (allowed once per database) and create your Admin username + 8–128 character demo password.
   - Choose **`1. Admin Login`** to enter the Admin Dashboard.
   - *(Optional)* Use **`8 → 1`** (**Employee Management → Register Operator**) to create Operator accounts, then **`7`** to log out and test **`2. Operator Login`**.

### Common Setup Troubleshooting

| Error | Fix |
| --- | --- |
| `Cannot read db.properties` | Run `.\run.cmd` from the project root and verify `db.properties` exists beside `db.example.properties`. |
| `Unknown database 'tagnex_phase2'` | Execute the full [database/schema.sql](database/schema.sql) script in MySQL Workbench first. |
| `Access denied for user` | Check `db.username` and `db.password` in your local `db.properties` and confirm MySQL Server is running. |
| `Missing MySQL Connector/J in lib` | Make sure `lib/mysql-connector-j-26.10.0.jar` is present and you run commands from the repo root. |

> **Upgrading from Phase 1:** The older `tagnex` database stays separate. Start fresh in `tagnex_phase2` so Phase 1 and Phase 2 data never mix.

---

## Login & Role-Based Access Control (RBAC)

> **Classroom Demo Notice:** Staff accounts store passwords in `users.demo_password` (`8–128` characters) in plain text for straightforward classroom JDBC demonstration. Use dummy passwords only—never reuse real or MySQL passwords.

```text
Start Screen (LoginMenu)
├── 1. Admin Login       → Full Dashboard (Menus 1, 2, 3, 4, 5, 6, 7, 8)
├── 2. Operator Login    → Counter Dashboard (Menus 1, 2, 4, 7)
├── 3. Register Admin    → Permitted once when no ADMIN exists in users
└── 0. Exit
```

- **Single-Admin Enforcement:** `users.admin_slot` uses a generated unique column (`1` for `ADMIN`, `NULL` for `OPERATOR`) so MySQL permits at most **1 Admin** and unlimited **Operators**.
- **Action-Level Guarding:** Even if a restricted option number is typed directly, [Role.java](src/model/Role.java) blocks unauthorized access across the dashboard and submenus.

---

## Complete Menu Map

Numbers after a dot indicate submenu options (for example, `3.5` = Dashboard `3` → Submenu `5`).

| Menu | Option | Functionality | Admin | Operator | Owner |
| --- | --- | --- | :---: | :---: | --- |
| **Start / Auth** | `1` / `2` / `3` | Admin Login / Operator Login / Register First Admin | ✅ | ✅ | [Lovish](#lovish) |
| **1 · Owners & Vehicles** | `1.1` | Register Owner (`OWN-<id>`) | ✅ | ✅ | [Lovish](#lovish) |
| | `1.2` | Register Vehicle (`CAR`, `BUS`, `TRUCK`) | ✅ | ✅ | [Lovish](#lovish) |
| | `1.3` | View All Owners | ✅ | ❌ | [Lovish](#lovish) |
| | `1.4` | View All Vehicles | ✅ | ❌ | [Lovish](#lovish) |
| | `1.5` | Find Owner by ID | ✅ | ✅ | [Lovish](#lovish) |
| **2 · Wallets & FASTags** | `2.1` | Create Wallet for Owner (`WAL-101+`) | ✅ | ✅ | [Aarzoo](#aarzoo) |
| | `2.2` | Recharge Wallet (row-locked atomic credit + `RECHARGE` record) | ✅ | ✅ | [Aarzoo](#aarzoo) |
| | `2.3` | List All Wallets | ✅ | ❌ | [Aarzoo](#aarzoo) |
| | `2.4` | Issue FASTag to Vehicle (`TAG-101+`, verifies same owner) | ✅ | ✅ | [Aarzoo](#aarzoo) |
| | `2.5` | List All FASTags | ✅ | ❌ | [Aarzoo](#aarzoo) |
| | `2.6` | Change Tag Status (`ACTIVE` / `BLOCKED`) | ✅ | ❌ | [Aarzoo](#aarzoo) |
| | `2.7` | View Wallet Transaction History | ✅ | ✅ | [Aarzoo](#aarzoo) |
| | `2.8` | View Wallets by Owner | ✅ | ✅ | [Aarzoo](#aarzoo) |
| | `2.9` | View Low-Balance Wallets | ✅ | ❌ | [Aarzoo](#aarzoo) |
| **3 · Toll Infrastructure** | `3.1` | Add Toll Plaza (DB-synced `P<id>` + 3 lanes + default rates) | ✅ | ❌ | [Piyush](#piyush) |
| | `3.2` | List Plazas & Lanes | ✅ | ❌ | [Piyush](#piyush) |
| | `3.3` | View Toll Rates | ✅ | ❌ | [Khwaish](#khwaish) |
| | `3.4` | Update Toll Rate | ✅ | ❌ | [Khwaish](#khwaish) |
| | `3.5` | Import Toll Rates from CSV (atomic batch + timestamp) | ✅ | ❌ | [Khwaish](#khwaish) |
| **4 · Toll Processing** | `4.1` | Make Toll Payment (+ optional `.txt` receipt export) | ✅ | ✅ | [Khwaish](#khwaish) |
| | `4.2` | Search Toll Transaction (by Transaction ID or Passage ID) | ✅ | ✅ | [Khwaish](#khwaish) |
| | `4.3` | Receipt Shortcut (re-export receipt without charging) | ❌ | ✅ | [Khwaish](#khwaish) |
| | `4.4` | View All Configuration (Plazas, Lanes, Rates) | ✅ | ❌ | [Khwaish](#khwaish) |
| | `4.5` | Plaza Detail | ✅ | ❌ | [Khwaish](#khwaish) |
| **5 · Reports** | `5.1` | System Summary (Total, Success, Failed, Revenue) | ✅ | ❌ | [Piyush](#piyush) |
| | `5.2` | Plaza Collections | ✅ | ❌ | [Piyush](#piyush) |
| | `5.3` | Category Collections | ✅ | ❌ | [Piyush](#piyush) |
| | `5.4` | Wallet History | ✅ | ❌ | [Piyush](#piyush) |
| | `5.5` | Toll History (filter by Plaza, Category, Status) | ✅ | ❌ | [Piyush](#piyush) |
| | `5.6` | Low-Balance Wallets | ✅ | ❌ | [Piyush](#piyush) |
| | `5.7` | Search by Transaction ID (+ receipt export) | ✅ | ❌ | [Khwaish](#khwaish) |
| | `5.8` | Search by Passage ID (+ receipt export) | ✅ | ❌ | [Khwaish](#khwaish) |
| **6 · Traffic Simulation** | `6.1` | Concurrent Distinct Passages (`ExecutorService` + `TollTask`) | ✅ | ❌ | [Aarzoo](#aarzoo) |
| | `6.2` | Concurrent Duplicate Passage (5 workers via `CountDownLatch`) | ✅ | ❌ | [Aarzoo](#aarzoo) |
| | `6.3` | Bulk Traffic Simulation (requests, 1–10 workers, revenue, elapsed time) | ✅ | ❌ | [Aarzoo](#aarzoo) |
| **7 · Logout** | `7` | Return to Start Screen | ✅ | ✅ | [Lovish](#lovish) |
| **8 · Employee Management** | `8.1` / `8.2` | Register Operator / View Operators | ✅ | ❌ | [Lovish](#lovish) |

Enter **`0`** inside any submenu to go back, or on the dashboard to exit.

---

## Core Workflows & Examples

### 1. Atomic CSV Rate Import (`3.5`)

Sample file at [imports/rates.csv](imports/rates.csv):

```csv
PlazaID,Category,Amount
P1,CAR,80
P1,BUS,110
P1,TRUCK,140
```

- [CSVImportService.java](src/service/CSVImportService.java) skips blank lines, skips the optional header on the first non-blank line, validates every plaza and rupee amount before touching the database, and rejects empty files.
- [TollRateService.java](src/service/TollRateService.java) (`setAll`) commits all rows inside one JDBC transaction—if any row fails validation or SQL execution, the entire import rolls back with zero partial updates.
- Prints the exact completion timestamp formatted via `LocalDateTime` (`yyyy-MM-dd HH:mm:ss`).

### 2. UTF-8 Receipt Export & Re-Export (`4.1`, `4.3`, `5.7`, `5.8`)

- Only `SUCCESS` toll transactions can be exported ([ReceiptExportService.java](src/service/ReceiptExportService.java) + [ReceiptFileWriter.java](src/util/ReceiptFileWriter.java)).
- Writes formatted receipts to `receipts/<transaction-id>.txt` using `BufferedWriter` and `try-with-resources`.
- Both **Operator Receipt Shortcut (`4.3`)** and **Admin Report Searches (`5.7` / `5.8`)** read existing transactions and re-export without invoking `PaymentProcessor.process()`.

### 3. Concurrent Duplicate Passage Protection (`6.2`)

1. [TollSimulation.java](src/thread/TollSimulation.java) launches 5 [TollTask](src/thread/TollTask.java) (`Callable<TollReceipt>`) workers holding the **same `passageId`**, synchronized at a `CountDownLatch` barrier.
2. Each worker opens an independent JDBC connection and acquires a MySQL row lock via `SELECT ... FOR UPDATE` on the linked wallet.
3. The first worker debits the toll and commits the `TOLL` record (`UNIQUE(passage_id)`).
4. Workers 2–5 detect the committed `passage_id` (or fall back on SQL error `1062` after rollback), verify matching tag/plaza/lane details, and return `TollReceipt(..., replay = true)` with **`Rs. 0.00` deducted**.

---

## Database Schema & Transaction Rules

[database/schema.sql](database/schema.sql) defines **9 tables** in `tagnex_phase2`:

| Table | Purpose & Constraints | App Display Format |
| --- | --- | --- |
| `users` | `user_id` (`AUTO_INCREMENT`), `username` (`UNIQUE`), `demo_password` (`len >= 8`), `role`, `admin_slot` (`UNIQUE`) | `1`, `2` |
| `owners` | `owner_id` (`AUTO_INCREMENT`), non-empty `name` | `OWN-1` |
| `vehicles` | `registration_number` (`PK`), `owner_id` (`FK`), `category` (`CAR`/`BUS`/`TRUCK`) | `PB65AB1234` |
| `wallets` | `wallet_id` (`AUTO_INCREMENT=101`), `owner_id` (`FK`), `balance_paise >= 0` | `WAL-101` |
| `tags` | `tag_id` (`AUTO_INCREMENT=101`), `registration_number` (`UNIQUE FK`), `wallet_id` (`FK`), `status` (`ACTIVE`/`BLOCKED`) | `TAG-101` |
| `toll_plazas` | `plaza_id` (`AUTO_INCREMENT`), `name` | `P1` (`"P" + plaza_id`) |
| `toll_lanes` | `PK (plaza_id, lane_id)`, `UNIQUE (plaza_id, category)`, `FK (plaza_id)` | `P1-L1`, `P1-L2`, `P1-L3` |
| `toll_rates` | `PK (plaza_id, category)`, `amount_paise > 0`, `updated_at` | `Rs. 80.00` |
| `transactions` | `transaction_id` (`AUTO_INCREMENT=101`), `tx_type` (`TOLL`/`RECHARGE`), `passage_id` (`UNIQUE`), strict `TOLL` vs `RECHARGE` `CHECK` | `TOLL-101` / `TXN-101` |

- **Immediate auto-commit:** User, owner, vehicle, wallet, and FASTag registrations persist immediately.
- **Atomic manual transactions:** Recharges, toll payments, plaza + 3-lane setup, and CSV rate imports wrap multiple writes in `setAutoCommit(false)` + `commit()`/`rollback()`.
- **Failed Tolls:** Insufficient wallet balance commits a `FAILED` toll row keeping the attempted toll fee (`amount_paise > 0`), leaves wallet balance unchanged, displays `Rs. 0.00` deducted in reports/terminal, and contributes zero to revenue.

See [docs/JDBC.md](docs/JDBC.md) for Workbench verification queries.

---

## End-to-End Demo Walkthrough

Run this sequence on a fresh `tagnex_phase2` database:

| Step | Menu | Action & Expected Result |
| --- | --- | --- |
| **1** | Start `3` → `1` | Register the first Admin, then sign in via Admin Login. |
| **2** | `1.1` → `1.2` | Register an Owner (`OWN-1`), then register `PB65AB1234` as `CAR`. |
| **3** | `2.1` → `2.2` | Create wallet (`WAL-101`) for `OWN-1` and recharge `500` (`Rs. 500.00`). |
| **4** | `2.4` | Issue FASTag (`TAG-101`) linking `PB65AB1234` to `WAL-101`. |
| **5** | `3.1` → `3.5` | Create plaza (`P1`, auto-creates `L1`–`L3`), then import `imports/rates.csv` (`CAR=80`, `BUS=110`, `TRUCK=140`). |
| **6** | `4.1` | Pay toll for `CAR`, `PB65AB1234`, `P1`. Balance becomes `Rs. 420.00`. Export receipt (`receipts/TOLL-...txt`). |
| **7** | `6.2` | Submit duplicate simulation (`5` workers) for `PB65AB1234` at `P1`. **1** debit (`Rs. 80.00`) + **4** replays (`Rs. 0.00` deducted) → final balance `Rs. 340.00`. |
| **8** | `8.1` → `7` → `2` | (Optional) Create an Operator (`8.1`), log out (`7`), log in as Operator (`2`), verify `3.4`/`5`/`6`/`8` are blocked and `4.3` exports receipts cleanly. |
| **9** | Restart → `5.1` | Restart `.\run.cmd`, sign in as Admin, and verify `Rs. 160.00` toll collection and `Rs. 340.00` wallet balance persist. |

---

## Project Structure

```text
TagNex/
├── database/
│   └── schema.sql                 # MySQL database & 9-table schema
├── db.example.properties          # Template for local gitignored db.properties
├── docs/
│   ├── JDBC.md                    # Project JDBC persistence guide
│   ├── Phase1.md                  # Phase 1 architecture documentation
│   └── diagrams/                  # SVG/PNG architecture & UML diagrams + viewer
├── imports/
│   └── rates.csv                  # Sample CSV toll rates for P1
├── lib/
│   └── mysql-connector-j-26.10.0.jar
├── src/
│   ├── app/                       # TagNexApplication (entry point & dashboard)
│   ├── UI/                        # 7 terminal menu classes
│   ├── service/                   # 11 service classes + PaymentProcessor interface
│   ├── dao/                       # 7 JDBC DAO classes
│   ├── database/                  # DBConnection factory
│   ├── model/                     # Entities, enums, Money, and 4 custom exceptions
│   ├── storage/                   # InMemoryStore (runtime plaza cache during migration)
│   ├── thread/                    # TollTask (Callable) & TollSimulation (ExecutorService)
│   └── util/                      # IdGenerator, InputReader, ReceiptFileWriter, DemoData
├── tests/                         # 7 standalone Java & MySQL test classes
├── .gitignore
└── run.cmd                        # Windows compile & launch script
```

---

## File-by-File Module Breakdown

Every tracked file in the repository, segregated by package and layer:

### 1. Application Entry, Database & Config

| File | Responsibility | Key Details |
| --- | --- | --- |
| [src/app/TagNexApplication.java](src/app/TagNexApplication.java) | Composition root & dashboard router | Instantiates services/menus, loads saved plazas & rates, manages login/logout loop, enforces dashboard `Role` checks. |
| [src/database/DBConnection.java](src/database/DBConnection.java) | JDBC connection factory | Reads local `db.properties`, validates `jdbc:mysql://`, opens a fresh `Connection` per call. |
| [database/schema.sql](database/schema.sql) | Database DDL script | Creates `tagnex_phase2` and all 9 tables with `AUTO_INCREMENT`, foreign keys, `UNIQUE`, and `CHECK` constraints. |
| [db.example.properties](db.example.properties) | Credentials template | Copied locally to gitignored `db.properties` on each developer's machine. |
| [run.cmd](run.cmd) | Windows build & run script | Verifies Connector/J in `lib/`, compiles `--release 17` into `bin/`, launches `app.TagNexApplication`. |
| [lib/mysql-connector-j-26.10.0.jar](lib/mysql-connector-j-26.10.0.jar) | MySQL Type-4 JDBC driver | Bundled directly on classpath so no Maven/Gradle setup is needed. |
| [.gitignore](.gitignore) | Git exclusion rules | Ignores `bin/`, `out/`, `db.properties`, `receipts/`, `output/`, and IDE metadata. |

### 2. Terminal Menus (`src/UI`)

| File | Menu / Options | Responsibility |
| --- | --- | --- |
| [src/UI/LoginMenu.java](src/UI/LoginMenu.java) | Start (`1`–`3`), `8.1`–`8.2` | Handles Admin/Operator login, first-time Admin registration, and Admin-only Operator creation/listing. |
| [src/UI/RegistrationMenu.java](src/UI/RegistrationMenu.java) | Menu `1` (`1.1`–`1.5`) | Owner registration, vehicle registration (`CAR`/`BUS`/`TRUCK`), Admin lists, and owner ID lookup. |
| [src/UI/WalletTagMenu.java](src/UI/WalletTagMenu.java) | Menu `2` (`2.1`–`2.9`) | Wallet creation, recharge, FASTag issuance, `ACTIVE`/`BLOCKED` toggle, wallet history, owner & low-balance queries. |
| [src/UI/PlazaMenu.java](src/UI/PlazaMenu.java) | Menu `3` (`3.1`–`3.5`) | Creates plazas (`3.1`), lists plazas & lanes (`3.2`), and routes `3.3`–`3.5` to `TollRateMenu`. |
| [src/UI/TollRateMenu.java](src/UI/TollRateMenu.java) | Menu `3.3`–`3.5` | Displays rates, updates single category rates, and triggers CSV rate import with timestamp display. |
| [src/UI/TollMenu.java](src/UI/TollMenu.java) | Menu `4` (`4.1`–`4.5`), Menu `6` (`6.1`–`6.3`) | Executes toll payments (+ receipt prompt), Tx/Passage search, Operator receipt shortcut, config views, and concurrent simulations. |
| [src/UI/ReportMenu.java](src/UI/ReportMenu.java) | Menu `5` (`5.1`–`5.8`) | System summary, plaza/category totals, wallet/toll filtered history, low-balance wallets, and Tx/Passage receipt export. |

### 3. Service Layer (`src/service`)

| File | Responsibility | Key Methods |
| --- | --- | --- |
| [src/service/AuthService.java](src/service/AuthService.java) | Staff authentication & authorization | `login`, `adminExists`, `registerAdmin`, `addOperator`, `listOperators` (null-guarded & admin-enforced). |
| [src/service/OwnerService.java](src/service/OwnerService.java) | Owner validation & persistence delegation | `registerOwner`, `findOwnerById`, `getOwners`. |
| [src/service/VehicleService.java](src/service/VehicleService.java) | Vehicle validation & polymorphic creation | `registerVehicle`, `findVehicleByRegistration`, `getVehicles`. |
| [src/service/WalletService.java](src/service/WalletService.java) | Wallet lifecycle & atomic recharge | `create`, `find`, `list`, `byOwner`, `recharge` (`FOR UPDATE` + `TransactionDAO`), `history`, `lowBalance`. |
| [src/service/TagService.java](src/service/TagService.java) | FASTag ownership & lifecycle validation | `issue`, `find`, `byVehicle`, `list`, `setStatus`. |
| [src/service/PlazaService.java](src/service/PlazaService.java) | Plaza, lane & default rate orchestration | `add` (derives `P<databaseId>`), `find`, `findLane`, `findLaneForCategory`, `list`, `lanes`, `lanesAt`. |
| [src/service/TollRateService.java](src/service/TollRateService.java) | Toll fee calculation & atomic batch updates | `set`, `setAll` (single DB transaction), `calculate`, `getRateAmount`, `list`, `requirePlazaExists`. |
| [src/service/CSVImportService.java](src/service/CSVImportService.java) | CSV rate parser & timestamp tracker | `importRates`, `getLastImportTime`, `getFormattedLastImportTime`. |
| [src/service/PaymentProcessor.java](src/service/PaymentProcessor.java) | Payment abstraction contract | `process(TollRequest)`. |
| [src/service/TollPaymentService.java](src/service/TollPaymentService.java) | Core row-locked toll debit & replay engine | `process` (tag/vehicle/lane/category validation, `FOR UPDATE`, replay check, `1062` fallback, `commit`/`rollback`). |
| [src/service/ReportService.java](src/service/ReportService.java) | Reporting aggregation & search queries | `summary`, `collectionsByPlaza`, `collectionsByCategory`, `recentFirst`, `tollHistory`, `findTollByTransactionId`, `findTollByPassageId`. |
| [src/service/ReceiptExportService.java](src/service/ReceiptExportService.java) | Digital receipt formatting & export | `export(TollTransaction, reg, category)` (blocks `null` and non-`SUCCESS` transactions). |

### 4. Data Access Objects (`src/dao`)

| File | Target Table(s) | Key Operations |
| --- | --- | --- |
| [src/dao/UserDAO.java](src/dao/UserDAO.java) | `users` | `adminExists`, `save`, `login` (`CAST(demo_password AS BINARY)`), `findOperators`. |
| [src/dao/OwnerDAO.java](src/dao/OwnerDAO.java) | `owners` | `save` (`RETURN_GENERATED_KEYS` → `OWN-<id>`), `findById`, `findAll`, `databaseId`. |
| [src/dao/VehicleDAO.java](src/dao/VehicleDAO.java) | `vehicles` | `save`, `findByRegistration`, `findAll` (maps `CAR`/`BUS`/`TRUCK` subclasses). |
| [src/dao/WalletDAO.java](src/dao/WalletDAO.java) | `wallets` | `save`, `findById`, `findByIdForUpdate` (`FOR UPDATE`), `updateBalance`, `findByOwnerId`, `findAllByOwnerId`, `findAll`. |
| [src/dao/TagDAO.java](src/dao/TagDAO.java) | `tags` | `save`, `findById`, `findByVehicle`, `findAll`, `updateStatus`. |
| [src/dao/TollRateDAO.java](src/dao/TollRateDAO.java) | `toll_rates`, `toll_lanes` | `findAll`, `findByPlazaId`, `findByPlazaAndCategory`, `saveOrUpdate` (`ON DUPLICATE KEY UPDATE`). |
| [src/dao/TransactionDAO.java](src/dao/TransactionDAO.java) | `transactions` | `insertToll`, `insertRecharge`, `findByWalletId`, `findAllTolls`, `findTollsByPlazaId`, `findTollByPassageId`, `findTollByTransactionId`. |

### 5. Domain Models & Exceptions (`src/model`)

| Group | Files |
| --- | --- |
| **Staff & Auth** | [User.java](src/model/User.java) · [Role.java](src/model/Role.java) |
| **Owners & Vehicles** | [Owner.java](src/model/Owner.java) · [Vehicle.java](src/model/Vehicle.java) · [Car.java](src/model/Car.java) · [Bus.java](src/model/Bus.java) · [Truck.java](src/model/Truck.java) |
| **Wallets & FASTags** | [Wallet.java](src/model/Wallet.java) · [Money.java](src/model/Money.java) · [Tag.java](src/model/Tag.java) · [TagStatus.java](src/model/TagStatus.java) |
| **Infrastructure & Payment DTOs** | [TollPlaza.java](src/model/TollPlaza.java) · [TollLane.java](src/model/TollLane.java) · [TollRate.java](src/model/TollRate.java) · [TollRequest.java](src/model/TollRequest.java) · [TollReceipt.java](src/model/TollReceipt.java) |
| **Transactions** | [Transaction.java](src/model/Transaction.java) · [RechargeTransaction.java](src/model/RechargeTransaction.java) · [TollTransaction.java](src/model/TollTransaction.java) · [TransactionStatus.java](src/model/TransactionStatus.java) |
| **Custom Exceptions** | [InvalidInputException.java](src/model/InvalidInputException.java) · [RecordNotFoundException.java](src/model/RecordNotFoundException.java) · [TagInactiveException.java](src/model/TagInactiveException.java) · [InsufficientBalanceException.java](src/model/InsufficientBalanceException.java) |

### 6. Concurrency, Storage, Utilities & Docs

| File | Category | Responsibility |
| --- | --- | --- |
| [src/thread/TollTask.java](src/thread/TollTask.java) | `thread/` | `Callable<TollReceipt>` worker supporting optional `CountDownLatch` barrier start. |
| [src/thread/TollSimulation.java](src/thread/TollSimulation.java) | `thread/` | Runs distinct passages (6.1), five copies of one passage (6.2) and bulk traffic with up to 10 workers (6.3). |
| [src/storage/InMemoryStore.java](src/storage/InMemoryStore.java) | `storage/` | Thread-safe in-memory cache holding loaded plazas, lanes, and rates until Piyush's DAO extraction completes. |
| [src/util/IdGenerator.java](src/util/IdGenerator.java) | `util/` | Generates a UUID for each new passage. PlazaService uses the MySQL-generated plaza ID, so startup needs no local counter. |
| [src/util/InputReader.java](src/util/InputReader.java) | `util/` | Reads and validates non-blank strings, `int`, and `long` terminal inputs. |
| [src/util/ReceiptFileWriter.java](src/util/ReceiptFileWriter.java) | `util/` | Creates parent directories and writes UTF-8 receipt files using `BufferedWriter`. |
| [src/util/DemoData.java](src/util/DemoData.java) | `util/` | Intentionally empty Phase 1 seeder (app starts with clean DB state). |
| [imports/rates.csv](imports/rates.csv) | `imports/` | Sample CSV file (`P1` CAR/BUS/TRUCK rates) for testing option `3.5`. |
| [docs/JDBC.md](docs/JDBC.md) · [docs/Phase1.md](docs/Phase1.md) · [docs/diagrams/](docs/diagrams/) | `docs/` | JDBC setup, Phase 1 documentation and architecture diagrams. |

### 7. Standalone Tests (`tests/`)

| File | Scope | Requires MySQL |
| --- | --- | --- |
| [tests/RoleTest.java](tests/RoleTest.java) | Validates `ADMIN` and `OPERATOR` permissions across menus `1`–`9`. | No |
| [tests/CSVImportTimestampUnitTest.java](tests/CSVImportTimestampUnitTest.java) | Verifies initial `N/A`, `LocalDateTime` capture, and `TollRateMenu` output. | No |
| [tests/ReceiptExportUnitTest.java](tests/ReceiptExportUnitTest.java) | Verifies null/`FAILED` rejection, UTF-8 export fields, and safe re-export fallback. | No |
| [tests/ConnectionTest.java](tests/ConnectionTest.java) | Confirms `DBConnection` reaches `tagnex_phase2`. | Yes |
| [tests/UserDAOTest.java](tests/UserDAOTest.java) | Verifies single-admin rule, operator creation, credential checks, and rollback. | Yes |
| [tests/OwnerDAOTest.java](tests/OwnerDAOTest.java) | Verifies owner insert, case-insensitive lookup, SQL injection resistance, and rollback. | Yes |
| [tests/VehicleDAOTest.java](tests/VehicleDAOTest.java) | Verifies `Car`/`Bus`/`Truck` round-trip, duplicate rejection (`1062`), and rollback. | Yes |

---

## Team Contributions

[Lovish](#lovish) · [Aarzoo](#aarzoo) · [Khwaish](#khwaish) · [Piyush](#piyush)

### Lovish

JDBC Setup & Configuration · Staff Authentication & RBAC · Employee Management (`Start`, `7`, `8.1`–`8.2`) · Owner & Vehicle Registration (`1.1`–`1.5`)

Designed the 9-table `tagnex_phase2` MySQL schema, per-operation `DBConnection`, Windows `run.cmd` launcher, and `db.example.properties` workflow. Implemented `LoginMenu`, `AuthService`, `UserDAO`, `Role`-based dashboard/menu authorization, single-Admin constraint (`admin_slot`), Operator creation, plus `OwnerDAO`, `VehicleDAO`, `OwnerService`, `VehicleService`, and `RegistrationMenu`.

| Area | Files |
| --- | --- |
| Setup | [schema.sql](database/schema.sql) · [db.example.properties](db.example.properties) · [run.cmd](run.cmd) |
| database | [DBConnection.java](src/database/DBConnection.java) |
| app | [TagNexApplication.java](src/app/TagNexApplication.java) |
| model | [User.java](src/model/User.java) · [Role.java](src/model/Role.java) · [Owner.java](src/model/Owner.java) · [Vehicle.java](src/model/Vehicle.java) · [Car.java](src/model/Car.java) · [Bus.java](src/model/Bus.java) · [Truck.java](src/model/Truck.java) |
| dao | [UserDAO.java](src/dao/UserDAO.java) · [OwnerDAO.java](src/dao/OwnerDAO.java) · [VehicleDAO.java](src/dao/VehicleDAO.java) |
| service | [AuthService.java](src/service/AuthService.java) · [OwnerService.java](src/service/OwnerService.java) · [VehicleService.java](src/service/VehicleService.java) |
| UI | [LoginMenu.java](src/UI/LoginMenu.java) · [RegistrationMenu.java](src/UI/RegistrationMenu.java) |
| util | [IdGenerator.java](src/util/IdGenerator.java) |
| tests | [ConnectionTest.java](tests/ConnectionTest.java) · [UserDAOTest.java](tests/UserDAOTest.java) · [OwnerDAOTest.java](tests/OwnerDAOTest.java) · [VehicleDAOTest.java](tests/VehicleDAOTest.java) · [RoleTest.java](tests/RoleTest.java) |

### Aarzoo

Wallets & FASTags Management (`2.1`–`2.9`) · Wallet Row Locking & ACID Recharges · Multi-threaded Traffic Simulation (`6.1`–`6.3`)

Built `WalletDAO` (`SELECT ... FOR UPDATE` row locking and balance updates) and `TagDAO` (`ACTIVE`/`BLOCKED` management and vehicle-tag uniqueness). Implemented atomic `WalletService.recharge` pairing balance updates with `TransactionDAO` recharge history, fixed wallet history display (`2.7`), and upgraded concurrency using `ExecutorService`, `Callable<TollReceipt>` (`TollTask`), `Future`, and `CountDownLatch` in `TollSimulation`.

| Area | Files |
| --- | --- |
| UI | [WalletTagMenu.java](src/UI/WalletTagMenu.java) |
| dao | [WalletDAO.java](src/dao/WalletDAO.java) · [TagDAO.java](src/dao/TagDAO.java) |
| service | [WalletService.java](src/service/WalletService.java) · [TagService.java](src/service/TagService.java) |
| thread | [TollTask.java](src/thread/TollTask.java) · [TollSimulation.java](src/thread/TollSimulation.java) |
| model | [Wallet.java](src/model/Wallet.java) · [Money.java](src/model/Money.java) · [Tag.java](src/model/Tag.java) · [TagStatus.java](src/model/TagStatus.java) · [RechargeTransaction.java](src/model/RechargeTransaction.java) · [InsufficientBalanceException.java](src/model/InsufficientBalanceException.java) · [InvalidInputException.java](src/model/InvalidInputException.java) · [RecordNotFoundException.java](src/model/RecordNotFoundException.java) · [TagInactiveException.java](src/model/TagInactiveException.java) |

### Khwaish

Toll Rate Management & CSV Import (`3.3`–`3.5`) · Toll Payment Engine & Replay Protection (`4.1`–`4.5`) · Transaction Search & Digital Receipt File Export (`4.3`, `5.7`–`5.8`)

Built `TollRateDAO`, `TransactionDAO` (unified `TOLL` + `RECHARGE` persistence), `TollRateService.setAll` atomic batch updates, and `CSVImportService` (`BufferedReader` + `LocalDateTime`). Implemented row-locked `TollPaymentService` with `passage_id` idempotency and SQL `1062` duplicate fallback, transaction/passage search, Operator receipt shortcut (`4.3`), and UTF-8 receipt export (`ReceiptExportService` + `ReceiptFileWriter`).

| Area | Files |
| --- | --- |
| UI | [TollRateMenu.java](src/UI/TollRateMenu.java) · [TollMenu.java](src/UI/TollMenu.java) |
| dao | [TollRateDAO.java](src/dao/TollRateDAO.java) · [TransactionDAO.java](src/dao/TransactionDAO.java) |
| service | [TollRateService.java](src/service/TollRateService.java) · [CSVImportService.java](src/service/CSVImportService.java) · [PaymentProcessor.java](src/service/PaymentProcessor.java) · [TollPaymentService.java](src/service/TollPaymentService.java) · [ReceiptExportService.java](src/service/ReceiptExportService.java) |
| util | [ReceiptFileWriter.java](src/util/ReceiptFileWriter.java) |
| model | [TollRate.java](src/model/TollRate.java) · [TollRequest.java](src/model/TollRequest.java) · [TollReceipt.java](src/model/TollReceipt.java) · [TollTransaction.java](src/model/TollTransaction.java) |
| Setup | [rates.csv](imports/rates.csv) |
| tests | [CSVImportTimestampUnitTest.java](tests/CSVImportTimestampUnitTest.java) · [ReceiptExportUnitTest.java](tests/ReceiptExportUnitTest.java) |

### Piyush

Toll Plazas & Lanes (`3.1`–`3.2`) · Reports & Revenue Analytics (`5.1`–`5.6`) · Shared Input & Store Migration *(Phase 2 Stream Analytics & Plaza/Report DAOs Pending)*

Maintains `PlazaMenu`, `PlazaService` (DB-synced `P<id>` plaza creation + automatic 3-lane setup), `ReportMenu`, `ReportService`, `InMemoryStore`, and `InputReader`. Upcoming integration extracts `PlazaDAO`, `LaneDAO`, and `ReportDAO`, retires `InMemoryStore`, and adds Stream API rankings (`groupingBy`, `summingLong`, `Comparator`, `limit`) plus SQL date-range reports.

| Area | Files |
| --- | --- |
| UI | [PlazaMenu.java](src/UI/PlazaMenu.java) · [ReportMenu.java](src/UI/ReportMenu.java) |
| service | [PlazaService.java](src/service/PlazaService.java) · [ReportService.java](src/service/ReportService.java) |
| storage | [InMemoryStore.java](src/storage/InMemoryStore.java) |
| util | [InputReader.java](src/util/InputReader.java) · [DemoData.java](src/util/DemoData.java) |
| model | [TollPlaza.java](src/model/TollPlaza.java) · [TollLane.java](src/model/TollLane.java) · [Transaction.java](src/model/Transaction.java) · [TransactionStatus.java](src/model/TransactionStatus.java) |

**Shared team contributions:** End-to-end integration across `TagNexApplication` and `schema.sql`, shared `transactions` table contract connecting `WalletService` (recharges), `TollPaymentService` (tolls), and `ReportService` (analytics), menu routing between `PlazaMenu` ↔ `TollRateMenu` and `TollMenu` ↔ `ReportMenu` ↔ `ReceiptExportService`, cross-laptop JDBC verification, and project documentation.

---

## Testing

Compile all source and test classes, then run standalone unit tests and MySQL integration tests:

```powershell
javac --release 17 -encoding UTF-8 -cp "lib/*" -d bin -sourcepath src (Get-ChildItem src,tests -Recurse -Filter *.java).FullName

# Standalone unit tests (no MySQL required)
java -cp "bin;lib/*" RoleTest
java -cp "bin;lib/*" CSVImportTimestampUnitTest
java -cp "bin;lib/*" ReceiptExportUnitTest

# MySQL integration tests (requires schema.sql + db.properties; auto-rolls back changes)
java -cp "bin;lib/*" ConnectionTest
java -cp "bin;lib/*" UserDAOTest
java -cp "bin;lib/*" OwnerDAOTest
java -cp "bin;lib/*" VehicleDAOTest
```

`ReceiptExportUnitTest` writes to its own temporary folder and removes it after the test. Existing files in `receipts/` stay untouched.

### Quick Manual Checks

- Add a plaza, restart and add another. Each plaza should have a different ID and three lanes.
- Run **6.2** with a funded wallet. The original payment and four replays should show the same transaction ID and timestamp. The wallet pays once. [TransactionDAO](src/dao/TransactionDAO.java) reads MySQL's saved `created_at` for the first receipt, replays and history.
- Run **6.3** and enter 11 workers. The menu should ask again. Choose 1–10 workers to continue.

---

## Limitations & Upcoming Integration

- **Classroom Demo Passwords:** `users.demo_password` stores plain text for academic clarity; add salted hashing (e.g., PBKDF2/BCrypt) before production use. Password reset is not included.
- **Local Database Setup:** Each developer maintains their own local MySQL instance via gitignored `db.properties` unless configured to point to a shared host.
- **Pending Module (Piyush):** Standalone `PlazaDAO`, `LaneDAO`, `ReportDAO`, retirement of `InMemoryStore`, Stream API advanced analytics, and date-range SQL filtering will complete Phase 2 in the next merge.

[Back to top](#tagnex--electronic-toll-collection-system)
