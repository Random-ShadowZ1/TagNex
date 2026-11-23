# TagNex - Electronic Toll Collection Simulator

TagNex is an enterprise-grade Java console application simulating an automated Electronic Toll Collection (ETC) and FASTag management ecosystem. Designed around standard Object-Oriented Programming (OOP) principles, clean layered architecture, and thread-safe data structures, TagNex models the complete lifecycle of vehicle registration, prepaid wallet accounting, digital FASTag issuance, toll plaza rate computation, and concurrent passage processing.

---

## 1. Project Evaluation Phases (Curriculum Mapping)

Inspired by the academic evaluation framework (as seen in the reference Banking Management System), TagNex is structured across two distinct evaluation phases:

### Phase 1: Core Java, Collections, OOP & Concurrency (Current Evaluation - CE-1 & CE-2)
- **Object-Oriented Design:** Inheritance (`Vehicle -> Car, Bus, Truck`), Polymorphism, Encapsulation, and Abstraction (`PaymentProcessor`, `Transaction`).
- **Collections Framework:** Canonical `LinkedHashMap` for predictable order, `HashSet` for uniqueness, `ArrayList` for transactional ledgers, and `Comparable` for vehicle sorting.
- **Robust Exception Handling:** Hierarchy of unchecked custom domain exceptions (`InsufficientBalanceException`, `InvalidInputException`, `RecordNotFoundException`, `TagInactiveException`).
- **High-Precision Finance:** Exact decimal-to-paise conversion (`Money.java`) eliminating IEEE 754 floating-point drift.
- **Wallet & FASTag Operations:** Create and recharge wallets, view balances and wallet history, find wallets by owner or low balance, issue FASTags to vehicles, and manage tag status.
- **Multithreading & Synchronization:** Concurrent lane simulations using `Runnable`, `Thread.start()`, `Thread.join()`, and `synchronized` monitor locks preventing race conditions.
- **In-Memory Storage:** Centralized, thread-safe session store (`InMemoryStore`) managing entities without database overhead.

### Phase 2: Persistence, Streams & Enterprise Tooling (Next Evaluation - CE-3 & CE-4)
- **JDBC & Relational Database:** MySQL persistence layer replacing in-memory maps with DAOs (`OwnerDAO`, `VehicleDAO`, `WalletDAO`, `TransactionDAO`).
- **File I/O & Audit Export:** CSV export for daily transactions, wallet statements, and backup files (`FileHandler`).
- **Modern Java APIs:** Java Stream API and Lambda expressions (`.stream().filter().sorted().collect()`) for analytics and audit reporting.

---

## 2. Architecture & Domain Rules

TagNex enforces real-world FASTag and tolling business constraints:

```
[Owner] 1 ──────── 0..* [Vehicle]
   │                         │ 1
   │ 1                       │
   ▼                         ▼ 1
[Wallet] 1 ──────── 0..*   [Tag] (FASTag)
```

1. **Owner-Vehicle-Wallet Linkage:**
   - Vehicles and wallets are associated with an owner ID; one owner can be associated with multiple Vehicles and Wallets.
   - A FASTag binds a single Vehicle to a specific Wallet.
   - **Ownership Integrity:** A FASTag can *only* be issued if the linked Vehicle and the designated Wallet belong to the **exact same Owner**. Cross-owner funding is strictly rejected.
   - Duplicate FASTag issuance for a vehicle is rejected. Tags can be `ACTIVE` or `BLOCKED`; service methods support lookup by tag ID or vehicle registration.
2. **Exact Paise Financial Accounting:**
   - All internal wallet balances, recharges, and toll amounts are stored as `long` integer paise (1 INR = 100 paise).
   - Decimal inputs (e.g. `150.50`) are parsed via `BigDecimal` into exact paise (`15050`), preventing balance degradation.
   - Successful wallet recharges are recorded in the shared transaction store. Transaction records include the transaction ID, wallet ID, amount, balance after the transaction, status, and timestamp.
3. **Wallet Queries:** Wallets can be listed, filtered by owner ID, and checked against a caller-supplied low-balance threshold. Wallet history returns the stored transactions for that wallet.
4. **Registration & Normalization:**
   - Vehicle registration numbers are validated using strict alphanumeric patterns (`[A-Z0-9-]{5,15}`) and stored in normalized uppercase without internal spaces.
5. **Idempotency & Replay Protection:**
   - Passage IDs uniquely identify toll events. A duplicate passage request with identical details returns the previously recorded receipt without charging the wallet twice. Conflicting requests under an existing passage ID are rejected.

---

## 3. Multithreading in TagNex: Role, Architecture & Concurrency

### Why Multithreading is Essential
In an automated toll plaza, multiple vehicles pass through separate lanes simultaneously. If two vehicles funded by the same wallet cross different lanes at the exact same millisecond, both worker threads attempt to read and deduct from that single wallet concurrently.

### The Race Condition Problem
Consider a shared wallet with an initial balance of **₹100**:
- **Vehicle A** requests **₹80** toll at Lane 1.
- **Vehicle B** requests **₹80** toll at Lane 2 at the exact same moment.

```
Without Synchronization:
Thread 1 (Lane 1): Reads balance = ₹100 ────> Approves debit (100 >= 80) ────> Writes balance = ₹20
Thread 2 (Lane 2): Reads balance = ₹100 ────> Approves debit (100 >= 80) ────> Writes balance = -₹60 (OVERDRAFT BUG!)
```

### The TagNex Solution
TagNex implements strict monitor synchronization:
1. **Worker Threads (`TollTask` implements `Runnable`):** Each passage is dispatched as an independent task that executes within a named Java `Thread`.
2. **Monitor Locking (`synchronized`):**
   - The payment coordinator acquires the `Tag` monitor, verifies its `ACTIVE` state, and then acquires the `Wallet` monitor.
   - **Thread 1** acquires the wallet lock, debits ₹80 (leaving ₹20), and returns `SUCCESS`.
   - **Thread 2** waits for the lock, acquires it, sees the remaining balance is ₹20 (< ₹80), and triggers an `InsufficientBalanceException`. No overdraft occurs; outcome is recorded as `FAILED`.
3. **Thread Join & Visibility:** The simulation coordinator invokes `start()` on both threads and then calls `join()`, ensuring all worker mutations are visible to the main console before printing the final receipt.

---

## 4. Viva Preparation & Code Ownership Breakdown

To ensure equal difficulty, technical depth, and clear ownership during viva examinations, the codebase is segregated across all four team members:

```
┌────────────────────────────────────────────────────────────────────────┐
│                        TAGNEX MODULE OWNERSHIP                         │
├──────────────────┬──────────────────┬─────────────────┬────────────────┤
│     LOVISH       │      AARZOO      │     KHWAISH     │     PIYUSH     │
│  Registration &  │   Wallets, Tags  │   Toll Rates &  │ Infrastructure,│
│   Architecture   │ & Multithreading │  Payment Engine │  Store & Stats │
└──────────────────┴──────────────────┴─────────────────┴────────────────┘
```

### 👤 Lovish - Registration & Architecture Lead
- **Primary Source Files:**
  - `src/model/Owner.java`
  - `src/model/Vehicle.java` (Abstract superclass, `Comparable` implementation)
  - `src/model/Car.java`, `Bus.java`, `Truck.java` (Concrete subtypes)
  - `src/service/OwnerService.java`
  - `src/service/VehicleService.java`
  - `src/util/IdGenerator.java` *(Upcoming: thread-safe synchronized session counter)*
  - `src/app/TagNexApplication.java` *(Main application coordinator)*
- **Key OOP Concepts to Defend in Viva:**
  - Runtime Polymorphism & Dynamic Dispatch: Abstract `Vehicle` reference selecting category overrides.
  - Natural Ordering: `Comparable<Vehicle>` sorting registered vehicles by registration number.
  - Input Validation: Regex-based vehicle registration normalization.

---

### 👤 Aarzoo - Financial Accounting & Concurrency Lead
- **Primary Source Files:**
  - `src/model/Wallet.java` (Thread-safe debit/credit mutations)
  - `src/model/Tag.java` & `src/model/TagStatus.java`
  - `src/model/Money.java` (High-precision integer-paise arithmetic)
  - `src/model/InsufficientBalanceException.java`, `InvalidInputException.java`, `RecordNotFoundException.java`
  - `src/service/WalletService.java`
  - `src/service/TagService.java`
  - `src/model/RechargeTransaction.java` (Recharge entries in the shared transaction store)
  - `src/thread/TollTask.java` & `src/thread/TollSimulation.java` *(Upcoming: Multithreading)*
- **Key OOP Concepts to Defend in Viva:**
  - Wallet & FASTag Services: Recharge history, owner and low-balance wallet queries, ownership validation, duplicate-tag prevention, and status changes.
  - Financial Precision: Integer-paise accounting with `BigDecimal` input conversion.
  - Domain Exception Design: Checked vs unchecked exceptions and financial bounds checking.

---

### 👤 Khwaish - Toll Operations & Business Engine Lead
- **Primary Source Files:**
  - `src/model/TollRequest.java`: Stores passage ID, tag ID, plaza ID and lane ID.
  - `src/model/TollRate.java`: Represents toll rates for vehicle categories.
  - `src/model/TollReceipt.java`: Represents toll payment receipts and supports fresh and replay receipts.
  - `src/model/TollTransaction.java`: Stores toll transaction information.
  - `src/service/PaymentProcessor.java`: Interface defining the payment processing contract.
  - `src/service/TollRateService.java`: Calculates toll charges based on plaza and vehicle category.
  - `src/service/TollPaymentService.java`: Handles toll request processing, validation, duplicate passage detection, wallet deduction and transaction recording.
  - `src/model/TagInactiveException.java`: Handles inactive FASTag-related errors.
  - `src/UI/TollMenu.java`: Provides the toll console menu, normal passage processing, plaza configuration options, and integration of concurrent simulation options.
- **Key OOP Concepts to Defend in Viva:**
  - Interface abstraction: Defines a clear payment processing contract via `PaymentProcessor`.
  - Constructor overloading in TollReceipt: Accommodates both standard passage receipts and replay receipts.
  - Duplicate passage detection and replay protection: Prevents double deductions by recognizing existing passage IDs.
  - Exception handling: Manages inactive tag states and validations with `TagInactiveException`.
  - Synchronized payment processing: Ensures thread safety during balance deductions and transaction logging.
  - Integration of toll operations with the console menu: Wires toll processing, configuration, and simulation into `TollMenu`.

---

### 👤 Piyush - Infrastructure, Storage & Analytics Lead
- **Primary Source Files:**
  - `src/model/TollPlaza.java` & `src/model/TollLane.java`
  - `src/model/Transaction.java` & `src/model/TransactionStatus.java`
  - `src/service/PlazaService.java`
  - `src/storage/InMemoryStore.java` (Thread-safe canonical entity registry)
  - `src/util/InputReader.java` (Shared console input parser)
  - `src/service/ReportService.java` *(Upcoming: Revenue aggregations)*
  - `src/util/DemoData.java` *(Upcoming: Pre-seeded demonstration fixtures)*
- **Key OOP Concepts to Defend in Viva:**
  - Encapsulation & Defensive Copying: `InMemoryStore` publishing structural snapshots to protect internal maps.
  - Collections Strategy: `LinkedHashMap` for insertion preservation vs `TreeMap` for sorted revenue statistics.
  - Robust Console I/O: Handling `Scanner` tokenization, numeric retries, and clean EOF termination.

---

## 5. Execution Gameplan & File Structuring Strategy

### The Structuring Rule: "Logic First, Packaging Second"
Currently, domain exceptions and utility helpers reside inside `src/model/` so that active development branches compile cleanly without breaking teammate imports.

### Execution Milestones:

```
[Step 1: Current State] ──> [Step 2: Core Services] ──> [Step 3: Clean Packaging] ──> [Step 4: Final Viva Rehearsal]
• Owners & Vehicles        • Khwaish: TollPaymentService  • Move exceptions -> exception/  • Run seeded DemoData
• Wallets & Tags           • Aarzoo: TollSimulation       • Move Money/Reader -> util/    • Rehearse thread trace
• Plazas & Lanes           • Piyush: ReportService        • Split UI -> src/ui/           • Verify all rubrics
```

1. **Step 1 (Accomplished):** Initial integration of Owners, Vehicles, Wallets, Tags, and Plazas inside `TagNexApplication.java`.
2. **Step 2 (Active Development):**
   - Khwaish completes `TollRateService` and `TollPaymentService`.
   - Piyush adds `Owner`/`Vehicle` to `InMemoryStore` and creates `ReportService` + `DemoData`.
   - Aarzoo's wallet recharge ledger is integrated; `TollSimulation` (Multithreading) remains planned.
3. **Step 3 (Coordinated Refactoring - Recommended Integration Point):**
   - Once all logic compiles, perform a single 10-minute structural reorganization:
     - Relocate exceptions to `src/exception/`
     - Relocate `Money.java` and `InputReader.java` to `src/util/`
     - Move threads to `src/thread/`
     - Separate console menus into `src/ui/` (`RegistrationMenu`, `WalletTagMenu`, `TollMenu`, `ReportMenu`).
4. **Step 4 (Final Evaluation Rehearsal):**
   - Execute the standard seed scenario (`DemoData`), run concurrent thread simulations, and verify report aggregations.

---

## 6. How to Run the Application

### Requirements
- **JDK 17** or newer.
- Working `java` and `javac` commands on PATH.

### Option 1: Terminal (Command Line)
From the project root (`TagNex Main`), compile and launch:

```powershell
# Compile all source files into bin directory
javac -d bin -sourcepath src src/app/TagNexApplication.java

# Launch the console application
java -cp bin app.TagNexApplication
```

### Option 2: Visual Studio Code (F5 / Run Button)
1. Open `src/app/TagNexApplication.java`.
2. Press `F5` (or click **Run** above the `main` method).
3. If using Code Runner, verify `.vscode/settings.json` has `runInTerminal: true`:
   ```json
   {
     "code-runner.runInTerminal": true,
     "code-runner.executorMap": {
       "java": "cd \"$workspaceRoot\"; javac -d bin -sourcepath src src/app/TagNexApplication.java; java -cp bin app.TagNexApplication"
     }
   }
   ```

---

## 7. Interactive Menu & Current Testing Workflow

```text
=================================
        TagNex Main Menu
=================================
1. Owners & Vehicles
2. Wallets & FASTags
3. Toll Infrastructure (Plazas & Lanes)
0. Exit
```

The **Wallets & FASTags** submenu provides these options:

```text
1. Create wallet for owner
2. Recharge wallet
3. List all wallets
4. Issue FASTag to vehicle
5. List all FASTags
6. Change Tag status (ACTIVE / BLOCKED)
7. View wallet transaction history
8. View wallets by owner
9. View low-balance wallets
0. Back to Main Menu
```

### Complete End-to-End Test Sequence:
1. **Register Owner:** Menu `1` -> `1`, enter `Aarav Sharma`. System assigns ID `OWN-1`.
2. **Register Vehicle:** Menu `1` -> `4`, enter Owner ID `OWN-1`, registration `PB03AB1234`, category `CAR`.
3. **Create Wallet:** Return to Main (`0`), Menu `2` -> `1`, enter Owner ID `OWN-1`. System assigns `WAL-101`.
4. **Recharge Wallet:** Menu `2` -> `2`, enter `WAL-101`, amount `500`. Balance updates to `Rs. 500.00`.
5. **Issue FASTag:** Menu `2` -> `4`, enter registration `PB03AB1234` and Wallet ID `WAL-101`. The system verifies matching ownership and generates `TAG-101`.
6. **Configure Plaza & Lane:** Menu `3` -> `1`, add Plaza `P1` (`Delhi Expressway`). Menu `3` -> `2`, add Lane `L1` under `P1`.
7. **Inspect Hierarchy:** Menu `3` -> `3` to inspect configured plazas and assigned lanes.
8. **View Wallet History:** Menu `2` -> `7`, enter `WAL-101`. Recharge and toll transaction details are shown when present.
9. **View Owner Wallets:** Menu `2` -> `8`, enter `OWN-1` to list that owner's wallets and balances.
10. **Check Low Balances:** Menu `2` -> `9`, enter a threshold (for example, `100`) to list wallets below it.
