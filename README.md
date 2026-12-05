<div align="center">

# TagNex

**Electronic Toll Collection System** · Phase 2

`Java 17+` &nbsp; `MySQL 8` &nbsp; `JDBC` &nbsp; `Terminal`

[Quick start](#quick-start) · [Menu map](#menu-map) · [Team](#team-contributions) · [Structure](#project-structure) · [Database](#database) · [Tests](#tests)

</div>

TagNex simulates a FASTag toll crossing. Register an owner and a vehicle, fund a wallet, issue a tag and collect a toll at a plaza. Operators handle the crossing and admins review collections.

> **Current build** · Login accounts, owners and vehicles persist in MySQL. Wallets, tags, plazas, rates and transaction history still use memory and reset on exit.

## Quick start

Use JDK 17+ and MySQL 8.0.16+. Connector/J is in `lib/`. Run commands from the project root.

1. Open [schema.sql](database/schema.sql) in MySQL Workbench and run the full file. It creates nine tables in `tagnex` and preserves existing rows.
2. Run `Copy-Item db.example.properties db.properties` once in PowerShell. Set your MySQL URL, username and password in the local copy. Git ignores this file.
3. Run `.\run.cmd --setup` once to create the local `admin` and `operator` accounts. Choose a separate password of at least eight characters for each. Both accounts are created together. Running setup again cannot replace them.
4. Run `.\run.cmd` in Windows Terminal to compile and launch.

On macOS or Linux, compile and run with the following commands.

```sh
javac --release 17 -encoding UTF-8 -cp "lib/*" -d bin -sourcepath src src/app/TagNexApplication.java
java -cp "bin:lib/*" app.TagNexApplication
```

On macOS or Linux, also compile `src/app/SetupUsers.java` with the same javac options and run `java -cp "bin:lib/*" app.SetupUsers` once before launch.

### Local accounts

The application accounts are separate from the MySQL username. [PasswordUtil](src/util/PasswordUtil.java) derives a 32-byte hash with PBKDF2-HMAC-SHA256, 600,000 iterations and a fresh 16-byte random salt for each account. See the [OWASP password storage guide](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html).

### Sign in

Choose **1** at the start screen, then enter the local username and password. Use **7** to log out without losing the current session's wallet and plaza data. Use **0** to exit. For a hidden password prompt, launch in a real terminal.

### Try registration

Open **1 → 1** to register an owner. Copy the generated ID, then use **1 → 2** with a registration such as `PB65AB1234` and category `CAR`, `BUS` or `TRUCK`. Restart and use **1 → 5** to find the owner.

## Menu map

The Phase 2 plan keeps the same numbers for both roles. Restricted actions are hidden.

| Menu | Admin | Operator | Owner |
| --- | --- | --- | --- |
| Start · Login | Yes | Yes | [Lovish](#lovish) |
| 1 · Owners & Vehicles | 1.1–1.5 | 1.1, 1.2, 1.5 | [Lovish](#lovish) |
| 2 · Wallets & FASTags | 2.1–2.9 | 2.1, 2.2, 2.4, 2.7, 2.8 | [Aarzoo](#aarzoo) |
| 3 · Toll Infrastructure | 3.1–3.5 | — | [Piyush](#piyush) · [Khwaish](#khwaish) |
| 4 · Toll Processing | 4.1, 4.2 | 4.1–4.3 | [Khwaish](#khwaish) |
| 5 · Reports & Analytics | 5.1–5.8 | — | [Piyush](#piyush) |
| 6 · Traffic Simulation | 6.1–6.3 | — | [Aarzoo](#aarzoo) |
| 7 · Logout | Yes | Yes | [Lovish](#lovish) |

Use **0** to go back in a submenu or exit from the dashboard.

## Team contributions

These are the agreed Phase 2 responsibilities. Each person owns their menu, DAO queries and tests. The current build note above tracks what is connected.

### Lovish

**JDBC and role-based access** · Start screen, dashboard and menu 1

- Provide Connector/J, schema, connection helper, setup guide and the sample DAO. Implement password hashing, login, logout and role checks.
- **1.1** Register owner · **1.2** Register vehicle · **1.3** List owners · **1.4** List vehicles · **1.5** Find owner by ID. Smart Search (1.6) is optional.
- **Files** · `DBConnection`, `UserDAO`, `OwnerDAO`, `VehicleDAO`, `User`, `Role`, `AuthService`, `LoginMenu`, `RegistrationMenu`, `OwnerService`, `VehicleService`, `IdGenerator`, `TagNexApplication`.
- **Demo** · Register a vehicle, restart and find the owner again. Verify that an operator cannot list all owners.

### Aarzoo

**Multithreading and synchronization** · Menus 2 and 6

- **2.1–2.3** Create, recharge and list wallets · **2.4–2.6** Issue, list and manage FASTags · **2.7–2.9** Wallet history, owner lookup and low balances.
- **6.1–6.3** Simulate distinct, duplicate and bulk passages with thread pools. Keep the wallet balance and recharge history in one transaction.
- **Files** · `WalletDAO`, `TagDAO`, `WalletTagMenu`, `SimulationMenu`, `WalletService`, `TagService`, `TollSimulation`, `TollTask`, `Wallet`, `Tag`, `Money`, `RechargeTransaction`.
- **Demo** · Submit one passage to five workers and verify that only one debit succeeds.

### Khwaish

**File handling, Date/Time API and JDBC transactions** · Menu 3.3–3.5 and menu 4

- **3.3–3.5** View, update and import rates from CSV. Report invalid rows and the import time.
- **4.1–4.3** Make a payment, find a toll transaction and open the operator receipt shortcut. Save receipt text after commit.
- **Files** · `TollRateDAO`, `TransactionDAO`, `TollRateMenu`, `TollMenu`, `CSVImportService`, `ReceiptFileWriter`, `PaymentProcessor`, `TollPaymentService`, `TollRateService`.
- **Demo** · Import `P1,CAR,80`, charge the revised rate and retry the same passage without a second debit.

### Piyush

**Stream API, Collectors and Comparator** · Menu 3.1–3.2 and menu 5

- **3.1–3.2** Create plazas and list lanes · **5.1–5.5** Show summary, plaza and category totals, wallet history and toll history.
- **5.6–5.8** Rank plazas, analyse traffic and success rates, filter by date and format the shared receipt for 5.8 and 4.3.
- **Files** · `PlazaDAO`, `LaneDAO`, `ReportDAO`, `PlazaMenu`, `ReportMenu`, `AnalyticsMenu`, `PlazaService`, `ReportService`, `AnalyticsService`, `ReceiptService`.
- **Demo** · Group successful tolls by plaza, sum revenue and display the top three.

## Project structure

```text
TagNex/
├── database/schema.sql       MySQL tables and constraints
├── db.example.properties     Template for each developer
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

## Tests

Run these from PowerShell after database setup. The DAO tests roll back their sample rows. MySQL may still skip generated IDs.

```powershell
javac --release 17 -encoding UTF-8 -cp "lib/*" -d bin -sourcepath src tests/ConnectionTest.java tests/OwnerDAOTest.java tests/VehicleDAOTest.java tests/PasswordTest.java
java -cp "bin;lib/*" ConnectionTest
java -cp "bin;lib/*" OwnerDAOTest
java -cp "bin;lib/*" VehicleDAOTest
java -cp "bin;lib/*" PasswordTest
```

The tests check connectivity, owner names containing quotes, invalid IDs, rollback, duplicate registrations and the mapping of cars, buses and trucks.

[Phase 1 reference](docs/Phase1.md) · [Original diagrams](docs/diagrams/) · [Back to top](#tagnex)
