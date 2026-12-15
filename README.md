# TagNex — Electronic Toll Collection System

TagNex is a Java console application for a FASTag toll plaza. Staff register vehicles, link tags to wallets and process tolls. MySQL stores the balance and transaction history together so an operator can look up a crossing after restarting the app.

**Java 17+** · **MySQL 8** · **JDBC** · **Phase 2 classroom project**

[Getting started](#getting-started) · [Demo data](#demo-data) · [First payment](#first-payment) · [Menus and permissions](#menus-and-permissions) · [How payments work](#how-payments-work) · [Verification](#verification) · [Team contributions](#team-contributions)

> [!IMPORTANT]
> Run one copy of TagNex per database for the demo. Separate terminals can generate the same passage ID. The built-in concurrent simulations run inside one application.
>
> Use dummy staff passwords only. The classroom version stores them in plain text. Keep your MySQL credentials in the local `db.properties` file.

## Getting started

Install a JDK with `java` and `javac` on your path, and start MySQL Server. The [Connector/J driver](lib/mysql-connector-j-26.10.0.jar) is included. Run terminal commands from the project root.

### 1. Get the project

```powershell
git clone https://github.com/Random-ShadowZ1/TagNex.git
cd TagNex
java -version
javac -version
```

### 2. Set up MySQL

Open [database/schema.sql](database/schema.sql) in MySQL Workbench and run the entire script. It creates `tagnex_phase2` and nine tables. Running it again keeps existing records and leaves existing table definitions unchanged.

Use PowerShell to create a local settings file if you do not already have one.

```powershell
if (!(Test-Path db.properties)) { Copy-Item db.example.properties db.properties }
```

Enter your MySQL account details in `db.properties`. Use the port configured on your machine. Escape a literal backslash as `\\`.

```properties
db.url=jdbc:mysql://localhost:3306/tagnex_phase2
db.username=your_mysql_username
db.password=your_mysql_password
```

### 3. Choose your starting data

| Goal | What to do |
| --- | --- |
| Keep existing records | Skip the demo script and sign in with an existing staff account. |
| Start with an empty database | Launch the app, select **3. Register Admin**, then **1. Admin Login**. Follow [First payment](#first-payment). |
| Use the sample vehicles and reports | Read the [demo reset warning](#demo-data) first. Load the sample data before launching the app. |

### 4. Run TagNex

On Windows, [run.cmd](run.cmd) compiles the application into `bin/` and opens the login menu.

```powershell
.\run.cmd
```

<details>
<summary>macOS and Linux commands</summary>

Create the settings file with `cp -n db.example.properties db.properties`, fill in your credentials and complete the MySQL setup above.

```sh
javac --release 17 -encoding UTF-8 -cp "lib/*" -d bin -sourcepath src src/app/TagNexApplication.java
java -cp "bin:lib/*" app.TagNexApplication
```

</details>

The login screen opens before the first database connection. If login or registration fails, check the MySQL service, the selected database and the credentials. The [JDBC checks](docs/JDBC.md) include queries for inspecting saved records.

## Demo data

> [!WARNING]
> [database/demo_data.sql](database/demo_data.sql) **permanently clears eight business tables** in `tagnex_phase2`, including wallet balances and transaction history. It keeps staff accounts. Use it only on a disposable demo database. Loading the script again discards changes made during the demo.

Close TagNex, run the schema script, then run the full demo script in Workbench. Start TagNex again. To use your own admin, register it before loading the sample data and exit the app first.

| Login option | Username | Password |
| --- | --- | --- |
| 1. Admin Login | `admin` | `admin1234` if no admin existed when the script ran |
| 2. Operator Login | `op_rohit` or `op_neha` | `pass1234` for newly created operators |

Existing accounts keep their passwords. A fresh demo contains 5 owners, 9 vehicles, 6 wallets, 8 FASTags, 4 plazas, 12 lanes and 12 rates. The 20 transactions include 6 recharges and 14 tolls.

### Check the sample results

Sign in as admin and check these values **before** running new payments or simulations. A path such as `5.6.1` means select **5**, then **6**, then **1**.

| Menu | Expected result |
| --- | --- |
| `5.1` System summary | 12 successful tolls, 2 failed tolls and **₹1,185.00** collected |
| `5.2` Plaza collections | P1 ₹490, P2 ₹310, P3 ₹300 and P4 ₹85 |
| `5.6.1` Top three plazas | P1, P2 and P3 in that order |
| `5.6.4` Highest successful toll | `TOLL-110` for ₹140. The ₹170 attempt `TOLL-115` failed. |
| `5.8.1` Generate receipt | Enter `TOLL-107` to save `receipts/TOLL-107.txt`. Open it again with `5.8.3`. |
| `5.9` Low balances | Enter `100` to find `WAL-103` and `WAL-106` with ₹60 each. |

For a live payment, use `4.1` with `CAR`, `PB65AB1234` and `P1`. The first successful payment on the freshly loaded data deducts ₹80 from `WAL-101`, leaving ₹1,020. To demonstrate a blocked tag, use `CAR` and `PB11JK3333`. To demonstrate insufficient funds, use `TRUCK`, `HR26DK8888` and `P1`.

## First payment

Use this walkthrough on a fresh database **without** the demo script. Sign in as admin. Follow the IDs printed by your app, since MySQL may skip numbers after a rollback.

| Step | Menu | Action and result |
| --- | --- | --- |
| 1 | `1.1`, `1.2` | Register an owner. Use the new owner ID to register `PB65AB1234` as a `CAR`. |
| 2 | `2.1`, `2.2` | Create a wallet for that owner and recharge it with `500` rupees. |
| 3 | `2.4` | Enter the registration number and wallet ID to issue a FASTag. |
| 4 | `3.1` | Add a plaza. It gets three lanes and default rates for cars, trucks and buses. |
| 5 | `4.1` | Enter `CAR`, `PB65AB1234` and the plaza ID. The ₹80 toll leaves **₹420**. Choose `1` to export the receipt. |
| 6 | `6.2` | Use the same vehicle and plaza. Five workers submit one new passage. Expect one debit and four replays. |
| 7 | `5.1`, `2.7` | Verify **₹160** in collections and **₹340** in the wallet. Restart and check that both values persist. |

## Menus and permissions

The start screen offers admin login (`1`), operator login (`2`) and first admin registration (`3`). MySQL allows one admin per database. The admin can add operators from `8.1`. [Role.java](src/model/Role.java) also checks manually entered choices.

| Dashboard | Both roles | Admin only |
| --- | --- | --- |
| `1` Owners and vehicles | Register owner `1.1`, register vehicle `1.2`, find owner `1.5` | List owners `1.3` and vehicles `1.4` |
| `2` Wallets and FASTags | Create `2.1`, recharge `2.2`, issue tag `2.4`, history `2.7`, wallets by owner `2.8` | List wallets `2.3`, list tags `2.5`, change status `2.6`, low balances `2.9` |
| `3` Toll infrastructure | — | Add plaza `3.1`, list lanes `3.2`, view rates `3.3`, update rate `3.4`, import CSV `3.5` |
| `4` Toll processing | Pay `4.1`, search by transaction or passage `4.2` | View configuration `4.4` and plaza details `4.5` |
| `5` Reports | — | Collections, histories, analytics, receipts and searches |
| `6` Traffic simulation | — | Distinct passages `6.1`, duplicate passage `6.2`, bulk traffic with 1–10 workers `6.3` |
| `7` Logout | Return to the login screen | — |
| `8` Employee management | — | Register operator `8.1`, list operators `8.2` |

**Operator shortcut** `4.3` opens the same receipt screen that admins use at `5.8`. Choose `0` to go back from a submenu or exit from the dashboard.

### Reports and receipts

- `5.1`–`5.3` show the system summary and collections by plaza or category. `5.4` shows a wallet's history. `5.5` filters tolls by plaza, category and status.
- `5.6` shows the top plazas, most frequent vehicle, average fee, highest successful toll, success and failure percentages, and most used vehicle category. Choose `5.6.7` to refresh the data.
- `5.7` covers today, the last seven days, the current month to date and custom ranges. Both selected dates count.
- `5.8` finds a receipt by transaction or passage ID, or opens a saved file by transaction ID. `5.9` lists wallets below a threshold. `5.10` and `5.11` search by transaction ID and passage ID respectively.

Reports appear in the terminal. Only successful tolls can generate a receipt. [ReceiptFileWriter](src/util/ReceiptFileWriter.java) creates `receipts/` on the first export and writes a UTF-8 text file. Opening or exporting it again leaves the balance unchanged. No `reports/` directory is required.

## How payments work

1. A vehicle has at most one FASTag. Several vehicles can share a wallet if they belong to the same owner. The plaza selects a lane by vehicle category.
2. [TollPaymentService](src/service/TollPaymentService.java) opens a JDBC transaction, locks the tag for reading and locks the wallet for update. It checks the passage ID before authorizing a new debit.
3. For a new passage, the service validates the tag, vehicle, wallet, plaza and lane. A successful charge updates the balance and records the toll together. Insufficient funds create a failed toll with the attempted fee and zero deducted. A blocked tag is rejected before a new toll is recorded.
4. A matching retry returns the saved result. Reusing a passage ID with a different tag, plaza or lane raises an error. Only successful tolls count toward revenue.

[Money](src/model/Money.java) converts rupees to whole paise. For example, ₹80.50 is stored as `8050`. A wallet recharge has a `TXN-` ID, a toll has a `TOLL-` ID, and a crossing has a separate `PSG-` ID.

[IdGenerator](src/util/IdGenerator.java) reads the highest numeric passage ID on first use and increments a counter inside the running Java process. With a working database, a new installation starts at `PSG-101` and a freshly seeded demo starts at `PSG-115`. Two running copies can pick the same number. If the initial lookup fails, the counter falls back to `100`. Restart after restoring connectivity.

### Rates and CSV import

A new plaza gets `L1` for cars at ₹80, `L2` for trucks at ₹100 and `L3` for buses at ₹100. The demo data has its own rates. Menu `3.5` imports a UTF-8 CSV for existing plazas. The bundled [imports/rates.csv](imports/rates.csv) updates `P1`.

```csv
PlazaID,Category,Amount
P1,CAR,80
P1,BUS,110
P1,TRUCK,140
```

Amounts are in rupees. Blank lines and the optional header are skipped. An invalid row rejects the batch. A successful import displays its completion time.

## Project structure

| Path | Responsibility |
| --- | --- |
| [src/app](src/app) and [src/UI](src/UI) | Application entry point, login, dashboard and console menus |
| [src/service](src/service) | Registration, authorization, wallets, tags, plazas, payments, imports, reports and receipts |
| [src/dao](src/dao) and [src/database](src/database) | Prepared SQL statements, row mapping and JDBC connections |
| [src/model](src/model) | Domain objects, vehicle and transaction subclasses, enums and money conversion |
| [src/thread](src/thread) and [src/util](src/util) | Simulation workers, passage IDs, terminal input and file output |
| [database](database) | Schema and optional demo reset script |
| [tests](tests) | Standalone Java checks and MySQL integration tests |

For database tables, transaction checks and read-only queries, see [docs/JDBC.md](docs/JDBC.md).

## Verification

Run these commands in PowerShell from the project root. The first four tests run without MySQL.

```powershell
$files = (Get-ChildItem src,tests -Recurse -Filter *.java).FullName
javac --release 17 -encoding UTF-8 -Xlint:all -cp "lib/*" -d bin/check -sourcepath src $files
if ($LASTEXITCODE) { throw "Compilation failed" }

foreach ($test in 'RoleTest','MoneyTest','CSVImportTimestampUnitTest','ReceiptExportUnitTest') {
    java -cp "bin/check;lib/*" $test
    if ($LASTEXITCODE) { throw "$test failed" }
}
```

For the remaining six tests, configure `db.properties` and run the schema first. The DAO tests roll back their writes, although MySQL may advance ID counters. The last two tests require permission to create and drop `tagnex_search_test` and `tagnex_test`. They stop if the corresponding test database already exists.

```powershell
foreach ($test in 'ConnectionTest','UserDAOTest','OwnerDAOTest','VehicleDAOTest','SearchFunctionalityTest','TollPaymentIsolatedTest') {
    java -cp "bin/check;lib/*" $test
    if ($LASTEXITCODE) { throw "$test failed" }
}
```

## Team contributions

| Member | Features | Main implementation |
| --- | --- | --- |
| **Lovish** | Database setup, demo data, login, permissions, registration and employee management | [Application](src/app/TagNexApplication.java), [AuthService](src/service/AuthService.java), [RegistrationMenu](src/UI/RegistrationMenu.java), [IdGenerator](src/util/IdGenerator.java) |
| **Aarzoo** | Wallets, FASTags, recharges, money conversion and concurrent simulations | [WalletService](src/service/WalletService.java), [TagService](src/service/TagService.java), [TollSimulation](src/thread/TollSimulation.java) |
| **Khwaish** | Toll rates, CSV imports, payments, duplicate handling, transaction search and receipt export | [TollRateService](src/service/TollRateService.java), [CSVImportService](src/service/CSVImportService.java), [TollPaymentService](src/service/TollPaymentService.java), [ReceiptExportService](src/service/ReceiptExportService.java) |
| **Piyush** | Plazas, lanes, collection reports, date filters, analytics and the shared receipt screen | [PlazaService](src/service/PlazaService.java), [ReportService](src/service/ReportService.java), [AnalyticsService](src/service/AnalyticsService.java), [ReceiptService](src/service/ReceiptService.java) |
