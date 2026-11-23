# TagNex - Electronic Toll Collection Simulator

TagNex is an enterprise-grade Java console application simulating an automated Electronic Toll Collection (ETC) and FASTag management ecosystem. Designed around standard Object-Oriented Programming (OOP) principles, clean architecture, and thread-safe in-memory data structures, TagNex models the complete lifecycle of vehicle registration, prepaid wallet accounting, digital FASTag issuance, toll plaza rate computation, and passage processing.

---

## Architecture & Core Business Rules

TagNex models real-world FASTag and tolling business rules to ensure strict data consistency without external database dependencies:

```
[Owner] 1 ──────── 0..* [Vehicle]
   │                         │ 1
   │ 1                       │
   ▼                         ▼ 1
[Wallet] 1 ──────── 0..*   [Tag] (FASTag)
```

1. **Owner-Vehicle-Wallet Linkage:**
   - An Owner can register multiple Vehicles and create multiple Wallets.
   - A FASTag binds a single Vehicle to a specific Wallet.
   - **Ownership Integrity:** A FASTag can *only* be issued if the linked Vehicle and the designated Wallet belong to the **exact same Owner**. Mismatches are strictly rejected.
2. **Exact Paise Financial Accounting:**
   - All internal wallet balances, recharges, and toll amounts are stored as `long` integer paise (1 INR = 100 paise) to prevent IEEE 754 floating-point rounding errors.
   - Decimal string inputs (e.g., `500.50`) are parsed and scaled precisely, prohibiting negative or zero debits.
3. **Registration & ID Normalization:**
   - Vehicle registration numbers are validated using strict alphanumeric formats (`[A-Z0-9-]{5,15}`) and stored in normalized uppercase without internal spaces.
   - Generated session identifiers follow consistent domain prefixes (`OWN-X`, `WAL-X`, `TAG-X`).
4. **Tag State Control:**
   - Tags maintain explicit states (`ACTIVE` or `BLOCKED`). Only active tags are eligible for toll passage deductions.

---

## Current Functional Milestone

The system currently provides a fully interactive 2-level console interface managing the first three core modules:

### 1. Owners & Vehicles Module
- **Owner Registration:** Register owners by name, automatically generating sequential IDs (e.g., `OWN-1`, `OWN-2`).
- **Owner Lookup:** Search and display owner details by unique identifier.
- **Polymorphic Vehicles:** Register concrete vehicle types (`Car`, `Bus`, `Truck`) linked to valid owner IDs.
- **Format & Uniqueness Checks:** Rejects duplicate vehicle registration numbers, unregistered owner IDs, and invalid vehicle categories.

### 2. Wallets & FASTag Module
- **Wallet Lifecycle:** Create independent prepaid wallets for registered owners with zero initial balance.
- **Exact Recharge:** Top up wallets using standard rupee inputs, converted internally into whole paise (`500` -> `Rs. 500.00`).
- **FASTag Issuance:** Issues unique FASTags linked to registered vehicles and wallets, verifying that both share the same owner.
- **Duplicate Prevention:** Rejects issuing a second tag to a vehicle that already holds an active tag.
- **Tag State Toggle:** Real-time activation and blocking (`ACTIVE` ↔ `BLOCKED`) for security and administrative holds.

### 3. Toll Infrastructure Module
- **Toll Plaza Configuration:** Register distinct toll plazas by ID and geographical name (e.g., `P1 - Delhi-Agra Expressway`).
- **Lane Assignment:** Attach multiple entry/exit lanes (e.g., `L1`, `L2`) to designated plazas.
- **Infrastructure Lookup:** Query configured plazas and verify lane-plaza hierarchical relationships.

---

## Interactive Menu Structure

The console operates via a clean, nested menu system where `0` returns to the parent menu or exits safely:

```text
=================================
        TagNex Main Menu
=================================
1. Owners & Vehicles
2. Wallets & FASTags
3. Toll Infrastructure (Plazas & Lanes)
0. Exit
```

### Sub-menu Capabilities:

- **1. Owners & Vehicles Menu:**
  - `1. Add owner` - Registers an owner and prints their assigned ID.
  - `2. List owners` - Displays all owners registered in the current session.
  - `3. Find owner by ID` - Fetches specific owner profile details.
  - `4. Register vehicle` - Validates and adds a `CAR`, `BUS`, or `TRUCK` to an owner.
  - `5. List vehicles` - Displays registered vehicles, categories, and owning IDs.
  - `0. Back to Main Menu`

- **2. Wallets & FASTags Menu:**
  - `1. Create wallet for owner` - Creates a dedicated prepaid wallet.
  - `2. Recharge wallet` - Credits funds into a wallet using exact paise conversion.
  - `3. List all wallets` - Lists wallet IDs, owner associations, and current balances.
  - `4. Issue FASTag to vehicle` - Links vehicle, wallet, and verifies common ownership.
  - `5. List all FASTags` - Shows all issued tags, linked vehicles, wallets, and statuses.
  - `6. Change Tag status` - Toggles tag state between `ACTIVE` and `BLOCKED`.
  - `0. Back to Main Menu`

- **3. Toll Infrastructure Menu:**
  - `1. Add Toll Plaza` - Creates a plaza node with a unique ID and name.
  - `2. Add Lane to Plaza` - Configures specific lanes under an existing plaza.
  - `3. List Plazas & Lanes` - Displays the hierarchical tree of plazas and their lanes.
  - `0. Back to Main Menu`

---

## Team Ownership & Implementation Roadmap

The project development is distributed across four functional ownership domains:

| Member | Assigned Domain | Features Implemented & Delivered | Future Scope & Pending Work |
|---|---|---|---|
| **Lovish** | Owner & Vehicle Domain | • `Owner`, `Vehicle`, `Car`, `Bus`, `Truck` models<br>• `OwnerService` (registration, auto-ID assignment, lookup)<br>• `VehicleService` (duplicate rejection, regex normalization, owner linkage)<br>• Interactive console user workflows | • Migrate `Owner` and `Vehicle` storage into unified `InMemoryStore`<br>• Isolate UI into standalone `src/ui/RegistrationMenu.java`<br>• Implement thread-safe `IdGenerator` |
| **Aarzoo** | Wallet & FASTag Domain | • `Wallet`, `Tag`, `TagStatus`, `TransactionStatus` models<br>• `Money` utility (paise conversion, formatting)<br>• Custom exceptions (`InsufficientBalance`, `InvalidInput`, `RecordNotFound`)<br>• `WalletService` (wallet creation, balance credit/debit, queries)<br>• `TagService` (tag issuance, ownership matching, status management) | • Implement `RechargeTransaction` for ledger recording<br>• Isolate UI into standalone `src/ui/WalletTagMenu.java`<br>• Refactor exceptions and utility classes to dedicated packages |
| **Khwaish** | Toll Operations, Payments & Concurrency | • `TollRate`, `TollRequest`, `TollReceipt`, `TollTransaction` models | • `TollRateService` (category-based pricing per plaza)<br>• `TollPaymentService` (passage evaluation, wallet debit, replay deduplication)<br>• `PaymentProcessor` interface<br>• `TagInactiveException`<br>• Multithreaded passage simulation (`TollSimulation`, `TollTask`)<br>• Dedicated `TollMenu.java` |
| **Piyush** | Infrastructure, Storage, Reports & Main Orchestration | • `TollPlaza`, `TollLane`, `Transaction` base models<br>• `PlazaService` (plaza and lane hierarchy management)<br>• `InMemoryStore` (centralized in-memory canonical maps)<br>• `InputReader` (shared console scanning and validation) | • Extend `InMemoryStore` to hold canonical owner and vehicle collections<br>• `ReportService` (revenue by plaza, category totals, wallet audit history)<br>• `DemoData` (startup seed data for testing)<br>• Standalone `ReportMenu.java` |

---

## How to Run

### Requirements
- **JDK 17** or newer installed.
- Valid `java` and `javac` commands available on your system path.

### Option 1: Terminal (Command Line)

From the project root directory (`TagNex Main`), compile and run:

```powershell
# Compile all source files into bin directory
javac -d bin -sourcepath src src/app/TagNexApplication.java

# Run the console application
java -cp bin app.TagNexApplication
```

### Option 2: Visual Studio Code (F5 / Run Button)

1. Open `src/app/TagNexApplication.java`.
2. Click the **Run** button above the `main` method, or press `F5` to start debugging.
3. If using the **Code Runner** extension, ensure your `.vscode/settings.json` has `runInTerminal: true` and targets the workspace root:
   ```json
   {
     "code-runner.runInTerminal": true,
     "code-runner.executorMap": {
       "java": "cd \"$workspaceRoot\"; javac -d bin -sourcepath src src/app/TagNexApplication.java; java -cp bin app.TagNexApplication"
     }
   }
   ```

---

## Step-by-Step Test Scenario

To verify the integrated flow end-to-end, execute the following sequence:

1. **Register Owner:** Select `1` -> `1`, enter `Aarav Sharma`. System generates `OWN-1`.
2. **Register Vehicle:** Select `1` -> `4`, enter Owner ID `OWN-1`, registration `PB03AB1234`, category `CAR`.
3. **Create Wallet:** Return to Main Menu (`0`), select `2` -> `1`, enter Owner ID `OWN-1`. System generates `WAL-101`.
4. **Recharge Wallet:** Select `2` -> `2`, enter Wallet ID `WAL-101`, amount `500`. Balance updates to `Rs. 500.00`.
5. **Issue FASTag:** Select `2` -> `4`, enter registration `PB03AB1234` and Wallet ID `WAL-101`. System validates matching ownership and issues `TAG-101`.
6. **Configure Plaza & Lane:** Select `3` -> `1`, create Plaza `P1` (`Delhi Plaza`). Select `3` -> `2`, add Lane `L1` under `P1`.
7. **View Structure:** Select `3` -> `3` to view the configured plaza and lane hierarchy.

---

## Current Source Layout

| Package | File | Responsibility |
|---|---|---|
| `app` | `TagNexApplication.java` | Main application entry point, service coordinator, and interactive 2-level console navigation. |
| `model` | `Owner.java` | Represents an immutable vehicle owner record with name and contact ID. |
| `model` | `Vehicle.java`, `Car.java`, `Bus.java`, `Truck.java` | Abstract vehicle definition and polymorphic category implementations. |
| `model` | `Wallet.java` | Thread-safe prepaid wallet with exact paise arithmetic, credit, and debit methods. |
| `model` | `Tag.java`, `TagStatus.java` | FASTag entity linking a vehicle to a wallet, supporting `ACTIVE` and `BLOCKED` states. |
| `model` | `TollPlaza.java`, `TollLane.java` | Toll plaza and lane entities representing physical road infrastructure. |
| `model` | `TollRate.java`, `TollRequest.java`, `TollReceipt.java` | Data transfer models for passage inputs, rates, and detailed customer receipts. |
| `model` | `Transaction.java`, `TollTransaction.java`, `TransactionStatus.java` | Abstract transaction record and concrete toll audit log entry. |
| `model` | `Money.java` | High-precision currency parser and display formatter avoiding floating-point drift. |
| `model` | `InsufficientBalanceException.java`, `InvalidInputException.java`, `RecordNotFoundException.java` | Domain-specific runtime exceptions for business rule enforcement. |
| `service` | `OwnerService.java` | Manages owner registration, sequential ID generation, and lookup. |
| `service` | `VehicleService.java` | Enforces vehicle registration uniqueness, format validation, and owner association. |
| `service` | `WalletService.java` | Handles wallet creation, balance recharge, and threshold queries. |
| `service` | `TagService.java` | Enforces vehicle-wallet ownership matching, tag issuance, and state control. |
| `service` | `PlazaService.java` | Coordinates plazas, assigns lanes, and validates lane membership. |
| `storage` | `InMemoryStore.java` | Thread-safe, centralized in-memory storage holding canonical entity maps. |
| `util` | `InputReader.java` | Reusable console input utility for robust scanning and parsing. |
