<div align="center">

# TagNex

**Electronic Toll Collection System** · Phase 2

`Java 17+` &nbsp; `MySQL 8` &nbsp; `JDBC` &nbsp; `Terminal`

[Quick start](#quick-start) · [Menu map](#menu-map) · [Team and files](#team-contributions) · [Structure](#project-structure) · [Database](#database) · [Tests](#tests)

</div>

TagNex simulates a FASTag toll crossing. Register an owner and a vehicle, fund a wallet, issue a tag and collect a toll at a plaza. Operators handle the crossing and admins review collections.

> **Current build** · Admin and Operator menus are active. Login accounts, owners and vehicles persist in MySQL. Wallets, tags, plazas, rates and transaction history still use memory and reset on exit.

> **Phase 2 update** · Wallets, FASTags, plaza configuration and transaction history now use MySQL persistence. Plaza, lane and rate configuration reloads on startup, and transaction records retain their database timestamps.

## Quick start

Use JDK 17+ and MySQL 8.0.16+. Connector/J is in `lib/`. Run commands from the project root.

1. Open [schema.sql](database/schema.sql) in MySQL Workbench and run the full file. It creates nine tables in `tagnex` and preserves existing rows.
2. Run `Copy-Item db.example.properties db.properties` once in PowerShell. Set your MySQL URL, username and password in the local copy. Git ignores this file.
3. Run `.\run.cmd --setup` once to create the local `admin` and `operator` accounts. Choose a separate password of at least eight characters for each. Both accounts are created together. Running setup again cannot replace them.
4. Run `.\run.cmd` in Windows Terminal to compile and launch.

On macOS or Linux, create the local config with `cp db.example.properties db.properties` and enter your MySQL credentials. Run setup once.

```sh
javac --release 17 -encoding UTF-8 -cp "lib/*" -d bin -sourcepath src src/app/TagNexApplication.java src/app/SetupUsers.java
java -cp "bin:lib/*" app.SetupUsers
java -cp "bin:lib/*" app.TagNexApplication
```

### Local accounts

The application accounts are separate from the MySQL username. [PasswordUtil](src/util/PasswordUtil.java) derives a 32-byte hash with PBKDF2-HMAC-SHA256, 600,000 iterations and a fresh 16-byte random salt for each account. See the [OWASP password storage guide](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html).

### Sign in

Choose **1** at the start screen, then enter the local username and password. Use **7** to log out without losing the current session's wallet and plaza data. Use **0** to exit. For a hidden password prompt, launch in a real terminal.

### Try registration

After login, open **1 → 1** to register an owner. Copy the generated ID, then use **1 → 2** with a registration such as `PB65AB1234` and category `CAR`, `BUS` or `TRUCK`. Restart and use **1 → 5** to find the owner.

## Menu map

**Available now** · The dashboard checks permissions before opening a menu. Typing a hidden option also triggers an access check.

| Menu | Admin | Operator | Owner |
| --- | --- | --- | --- |
| Start · Login | Yes | Yes | [Lovish](#lovish) |
| 1 · Owners & Vehicles | 1.1–1.5 | 1.1, 1.2, 1.5 | [Lovish](#lovish) |
| 2 · Wallets & FASTags | 2.1–2.9 | 2.1, 2.2, 2.4, 2.7, 2.8 | [Aarzoo](#aarzoo) |
| 3 · Toll Infrastructure | 3.1, 3.2 | — | [Piyush](#piyush) · [Khwaish](#khwaish) |
| 4 · Toll Processing | 4.1–4.3 | 4.1 | [Khwaish](#khwaish) |
| 5 · Reports | 5.1–5.6 | — | [Piyush](#piyush) |
| 6 · Traffic Simulation | 6.1, 6.2 | — | [Aarzoo](#aarzoo) |
| 7 · Logout | Yes | Yes | [Lovish](#lovish) |

Use **0** to go back in a submenu or exit from the dashboard.

**What changes next** · Today, 4.2 and 4.3 show configuration and plaza details for admins in `TollMenu`. Toll rate management (3.3 -> `TollRateMenu`), Transaction ID and Passage ID search (5.7–5.8 in `ReportMenu`), and receipt export (`output/receipts/`) are now implemented; analytics options remain planned.

> **Implementation status** · Concurrent distinct, duplicate and bulk traffic simulation, along with the persistence and reporting integrations below, are implemented. The roadmap above remains the original team plan for the other listed work.

## Team contributions

These are the agreed Phase 2 responsibilities. Each person owns their menu, DAO queries and tests. The file tables link to current code. The last column lists files still to be added.

### Lovish

**JDBC and role-based access** · Start screen, dashboard and menu 1

- Provide Connector/J, schema, connection helper, setup guide and the sample DAO. Implement password hashing, login, logout and role checks.
- **1.1** Register owner · **1.2** Register vehicle · **1.3** List owners · **1.4** List vehicles · **1.5** Find owner by ID. Smart Search (1.6) is optional.

| Feature | Source files | Planned files |
| --- | --- | --- |
| JDBC setup | [DBConnection.java](src/database/DBConnection.java) · [schema.sql](database/schema.sql) · [db.example.properties](db.example.properties) · [run.cmd](run.cmd) | — |
| Sign in and permissions | [SetupUsers.java](src/app/SetupUsers.java) · [LoginMenu.java](src/UI/LoginMenu.java) · [AuthService.java](src/service/AuthService.java) · [UserDAO.java](src/dao/UserDAO.java) · [PasswordUtil.java](src/util/PasswordUtil.java) · [User.java](src/model/User.java) · [Role.java](src/model/Role.java) · [TagNexApplication.java](src/app/TagNexApplication.java) | — |
| Register and find owners | [RegistrationMenu.java](src/UI/RegistrationMenu.java) · [OwnerService.java](src/service/OwnerService.java) · [OwnerDAO.java](src/dao/OwnerDAO.java) · [Owner.java](src/model/Owner.java) | — |
| Register and list vehicles | [VehicleService.java](src/service/VehicleService.java) · [VehicleDAO.java](src/dao/VehicleDAO.java) · [Vehicle.java](src/model/Vehicle.java) · [Car.java](src/model/Car.java) · [Bus.java](src/model/Bus.java) · [Truck.java](src/model/Truck.java) · [IdGenerator.java](src/util/IdGenerator.java) | — |

- **Demo** · Register a vehicle, restart and find the owner again. Verify that an operator cannot list all owners.

### Aarzoo

**Multithreading and synchronization** · Menus 2 and 6

- **2.1–2.3** Create, recharge and list wallets · **2.4–2.6** Issue, list and manage FASTags · **2.7–2.9** Wallet history, owner lookup and low balances.
- **6.1–6.3** Simulate distinct, duplicate and bulk passages with thread pools. Keep the wallet balance and recharge history in one transaction.

| Feature | Source files | Planned files |
| --- | --- | --- |
| Wallet and recharge | [WalletTagMenu.java](src/UI/WalletTagMenu.java) · [WalletService.java](src/service/WalletService.java) · [Wallet.java](src/model/Wallet.java) · [Money.java](src/model/Money.java) · [RechargeTransaction.java](src/model/RechargeTransaction.java) | `WalletDAO.java` |
| Issue and manage FASTags | [TagService.java](src/service/TagService.java) · [Tag.java](src/model/Tag.java) · [TagStatus.java](src/model/TagStatus.java) | `TagDAO.java` |
| Traffic simulation | [TollMenu.java](src/UI/TollMenu.java) · [TollTask.java](src/thread/TollTask.java) · [TollSimulation.java](src/thread/TollSimulation.java) | `SimulationMenu.java` |
| Validation | [InvalidInputException.java](src/model/InvalidInputException.java) · [TagInactiveException.java](src/model/TagInactiveException.java) · [InsufficientBalanceException.java](src/model/InsufficientBalanceException.java) · [RecordNotFoundException.java](src/model/RecordNotFoundException.java) | — |

- **Demo** · Submit one passage to five workers and verify that only one debit succeeds.

#### Implemented Phase 2 behavior

- **Wallet management** · Create wallets for existing owners, recharge balances, list wallets, find wallets by owner, filter low balances and view persisted recharge and toll history ([WalletService](src/service/WalletService.java), [WalletDAO](src/dao/WalletDAO.java)).
- **FASTag management** · Issue and list tags, activate or block a tag, validate that its vehicle and wallet have the same owner, and reject a second tag for the same vehicle ([TagService](src/service/TagService.java), [TagDAO](src/dao/TagDAO.java)).
- **Concurrent distinct passages** · Process different toll requests with a fixed thread pool, `Callable` tasks and `Future` results ([TollSimulation](src/thread/TollSimulation.java)).
- **Concurrent duplicate passage** · Submit the same passage from five workers. The unique `transactions.passage_id` constraint and replay handling ensure that a funded wallet is charged at most once for that passage ([TollSimulation](src/thread/TollSimulation.java), [TollPaymentService](src/service/TollPaymentService.java)).
- **Bulk traffic simulation** · Admins choose the request and worker counts. Each request receives a unique passage ID and runs concurrently; the summary reports successes, failures, replays, revenue and execution time ([TollMenu](src/UI/TollMenu.java), [TollSimulation](src/thread/TollSimulation.java)).

### Khwaish

**File handling, Date/Time API and JDBC transactions** · Menu 3.3 (`TollRateMenu`), menu 4 (`TollMenu`) and menu 5.7–5.8 (`ReportMenu`)

- **Toll rate management & CSV import (`TollRateMenu`)** · View, update and atomically import rates (`PlazaID,Category,Amount`) from CSV (`imports/rates.csv`). Tracks import timestamp via Java `LocalDateTime` and reports invalid rows.
- **Toll payment & search** · Process toll payments (`4.1`) with `FOR UPDATE` locking and duplicate passage protection; search toll transactions by Transaction ID (`5.7`) or Passage ID (`5.8`).
- **Receipt export & re-export** · Export UTF-8 receipts for `SUCCESS` transactions via `BufferedWriter` (`ReceiptFileWriter`) to `output/receipts/`, and re-export from `ReportMenu` without charging again.

| Feature | Source files | Planned files |
| --- | --- | --- |
| Toll rates and CSV import | [TollRateService.java](src/service/TollRateService.java) · [TollRate.java](src/model/TollRate.java) · [TollRateDAO.java](src/dao/TollRateDAO.java) · [TollRateMenu.java](src/UI/TollRateMenu.java) · [CSVImportService.java](src/service/CSVImportService.java) · [rates.csv](imports/rates.csv) | — |
| Toll payment and lookup | [TollMenu.java](src/UI/TollMenu.java) · [PaymentProcessor.java](src/service/PaymentProcessor.java) · [TollPaymentService.java](src/service/TollPaymentService.java) · [TollRequest.java](src/model/TollRequest.java) · [TollTransaction.java](src/model/TollTransaction.java) · [TransactionDAO.java](src/dao/TransactionDAO.java) | — |
| Receipt export | [TollReceipt.java](src/model/TollReceipt.java) · [ReceiptExportService.java](src/service/ReceiptExportService.java) · [ReceiptFileWriter.java](src/util/ReceiptFileWriter.java) | — |

- **Demo** · Import `P1,CAR,80`, charge the revised rate and retry the same passage without a second debit.

### Piyush

**Stream API, Collectors and Comparator** · Menu 3.1–3.2 and menu 5

- **3.1–3.2** Create plazas and list lanes · **5.1–5.5** Show summary, plaza and category totals, wallet history and toll history.
- **5.6–5.8** Rank plazas, analyse traffic and success rates, filter by date and format the shared receipt for 5.8 and 4.3.

| Feature | Source files | Planned files |
| --- | --- | --- |
| Plazas and lanes | [PlazaMenu.java](src/UI/PlazaMenu.java) · [PlazaService.java](src/service/PlazaService.java) · [TollPlaza.java](src/model/TollPlaza.java) · [TollLane.java](src/model/TollLane.java) | `PlazaDAO.java` · `LaneDAO.java` |
| Reports and receipts | [ReportMenu.java](src/UI/ReportMenu.java) · [ReportService.java](src/service/ReportService.java) · [Transaction.java](src/model/Transaction.java) · [TransactionStatus.java](src/model/TransactionStatus.java) | `ReportDAO.java` · `ReceiptService.java` |
| Analytics and date filters | — | `AnalyticsMenu.java` · `AnalyticsService.java` |
| Phase 1 storage and input | [InMemoryStore.java](src/storage/InMemoryStore.java) · [InputReader.java](src/util/InputReader.java) · [DemoData.java](src/util/DemoData.java) | — |

- **Demo** · Group successful tolls by plaza, sum revenue and display the top three.

## Project structure

```text
TagNex/
├── database/schema.sql       MySQL tables and constraints
├── db.example.properties     Template for each developer
├── imports/rates.csv         Sample toll rates CSV for import
├── lib/                      MySQL Connector/J
├── src/
│   ├── app/                  Entry point and dashboard
│   ├── UI/                   Terminal menus
│   ├── service/              Business rules
│   ├── dao/                  SQL and object mapping
│   ├── database/             Connection helper
│   ├── model/                Entities, money and exceptions
│   ├── storage/              Phase 1 in-memory data
│   ├── thread/               Concurrent toll simulation
│   └── util/                 Input and ID helpers
├── tests/                    Standalone Java checks
├── docs/                     JDBC guide and Phase 1 reference
└── run.cmd                   Windows launcher
```

## Database

| Tables | Responsibility |
| --- | --- |
| `users`, `owners`, `vehicles` | Account roles, owner identity and unique registrations |
| `wallets`, `tags` | Balances in paise and vehicle-to-wallet links |
| `toll_plazas`, `toll_lanes`, `toll_rates` | Lane categories and fees per plaza |
| `transactions` | Recharge and toll history, including a unique ID per toll passage |

[Read the JDBC guide](docs/JDBC.md) for connection ownership, ID formatting, rollback and retry rules.

Phase 2 wallet, tag and transaction operations use JDBC DAOs and MySQL as the source of truth ([WalletDAO](src/dao/WalletDAO.java), [TagDAO](src/dao/TagDAO.java), [TransactionDAO](src/dao/TransactionDAO.java)). Wallet recharge and toll payment lock the wallet row with `SELECT ... FOR UPDATE`; balance updates and their recharge or toll records use the same connection and transaction, with commit on success and rollback on failure. The transaction DAO reads the stored `created_at` value for recharge and toll history.

[PlazaService](src/service/PlazaService.java) stores plaza, lane and rate configuration in MySQL and reloads it when the application starts. It restores display IDs such as `P1` and their numeric database ID mapping. Reports ([ReportService](src/service/ReportService.java), [ReportMenu](src/UI/ReportMenu.java)) read wallet and toll transactions from MySQL, retain category filters and group plaza collections by display ID; toll history filters accept either the display ID or numeric database ID.

## Tests

Run these from PowerShell after database setup. [Connection](tests/ConnectionTest.java), [owner](tests/OwnerDAOTest.java), [vehicle](tests/VehicleDAOTest.java), [password](tests/PasswordTest.java) and [permission](tests/RoleTest.java) checks use plain Java. The DAO tests roll back their sample rows. MySQL may still skip generated IDs.

```powershell
javac --release 17 -encoding UTF-8 -cp "lib/*" -d bin -sourcepath src tests/ConnectionTest.java tests/OwnerDAOTest.java tests/VehicleDAOTest.java tests/PasswordTest.java tests/RoleTest.java
java -cp "bin;lib/*" ConnectionTest
java -cp "bin;lib/*" OwnerDAOTest
java -cp "bin;lib/*" VehicleDAOTest
java -cp "bin;lib/*" PasswordTest
java -cp "bin;lib/*" RoleTest
```

The tests check passwords, role permissions, connectivity, owner names containing quotes, invalid IDs, rollback, duplicate registrations and the mapping of cars, buses and trucks.

### Phase 2 integration checks

The following were manually exercised against the configured MySQL database; they are integration checks, not additional automated test classes in `tests/`:

- Wallet creation, recharge, listing, owner lookup, low-balance filtering and persisted transaction history.
- FASTag issue, listing, status changes, duplicate rejection and vehicle-wallet ownership validation.
- Concurrent distinct passages, five-worker duplicate passages and multi-request bulk simulation, including wallet balances and toll transaction totals.
- Plaza, lane and rate reload after creating a fresh service, database-backed reports after restart, display and numeric plaza filters, category collections and original transaction timestamps.
- Admin-only traffic simulation access and Phase 1 owner and vehicle lookups.

[Phase 1 reference](docs/Phase1.md) · [Original diagrams](docs/diagrams/) · [Back to top](#tagnex)
