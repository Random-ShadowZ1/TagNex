# TagNex — Electronic Toll Collection Simulator

TagNex is a Java console application that simulates an automated **Electronic Toll Collection (ETC)** and **FASTag management system**.

The project models the complete lifecycle of:

- Owner and vehicle registration
- Prepaid wallet creation and recharge
- FASTag issuance and status management
- Toll plaza and lane configuration
- Category-based toll rate calculation
- Toll payment processing
- Transaction recording
- Replay/idempotency protection
- Concurrent toll passage processing
- Revenue and transaction reporting

TagNex is built using standard **Java, Object-Oriented Programming, Collections, Exception Handling, Layered Architecture, and Multithreading** without requiring an external framework.

---

## Features

### Owner Management

- Register vehicle owners
- Generate unique owner IDs
- Store owner information
- Find owners by ID
- List registered owners
- Associate multiple vehicles and wallets with an owner

### Vehicle Management

TagNex supports multiple vehicle categories:

- `CAR`
- `BUS`
- `TRUCK`

Features include:

- Vehicle registration
- Duplicate registration prevention
- Owner-vehicle association
- Vehicle lookup
- Vehicle listing
- Category-based identification
- Registration number normalization

Vehicle registration numbers are validated using a defined alphanumeric format and stored in normalized uppercase form.

---

## Wallet Management

Each owner can have one or more prepaid wallets.

Wallet functionality includes:

- Create wallet
- Recharge wallet
- Check balance
- List wallets
- Find wallets by owner
- Find low-balance wallets
- View wallet transaction history

All wallet balances are maintained using integer **paise** rather than floating-point values.

For example:

```text
₹150.50
↓
15050 paise
```

This prevents floating-point precision problems during financial calculations.

---

## FASTag Management

A FASTag connects a vehicle to a wallet.

The system supports:

- FASTag issuance
- FASTag lookup
- Vehicle-to-tag association
- Wallet-to-tag association
- Active/blocked status
- Duplicate tag prevention
- Ownership validation

A FASTag can only be issued when the vehicle and wallet belong to the **same owner**.

### Tag States

```text
ACTIVE
BLOCKED
```

A blocked FASTag cannot be used for a new toll payment.

---

## Toll Infrastructure

TagNex models a toll-plaza infrastructure consisting of:

```text
Toll Plaza
    │
    ├── Toll Lane
    ├── Toll Lane
    └── Toll Lane
```

The system supports:

- Adding toll plazas
- Adding lanes
- Listing plazas
- Listing lanes
- Finding plazas
- Finding lanes
- Verifying lane membership
- Configuring toll rates

Example:

```text
P1 - Delhi Expressway
 ├── L1
 └── L2

P2 - Chandigarh Highway
 ├── L3
 └── L4
```

---

## Toll Rate Management

Toll charges are calculated according to:

```text
Plaza + Vehicle Category
```

Example:

| Plaza | CAR | BUS | TRUCK |
|---|---:|---:|---:|
| P1 | ₹80 | ₹160 | ₹240 |
| P2 | ₹100 | ₹200 | ₹300 |

The system stores rates using a plaza/category combination and retrieves the appropriate rate during toll processing.

---

## Toll Payment Processing

A toll request contains information such as:

- Passage ID
- FASTag ID
- Plaza ID
- Lane ID

The payment workflow is:

```text
Toll Request
      │
      ▼
Validate Passage
      │
      ▼
Find FASTag
      │
      ▼
Check Tag Status
      │
      ▼
Find Vehicle
      │
      ▼
Find Wallet
      │
      ▼
Validate Plaza & Lane
      │
      ▼
Calculate Toll
      │
      ▼
Debit Wallet
      │
      ▼
Record Transaction
      │
      ▼
Generate Receipt
```

A successful payment produces a detailed toll receipt containing the relevant passage, wallet, plaza, lane, amount, status, and resulting balance information.

---

# Replay Protection & Idempotency

Each toll passage is identified by a unique **passage/transaction ID**.

TagNex prevents accidental duplicate charging.

### First Request

```text
Passage ID: TXN-101
Amount: ₹80

Wallet:
₹500 → ₹420

Result:
SUCCESS
```

### Identical Replay

If the same passage request is submitted again:

```text
Passage ID: TXN-101
Same details
```

The previously recorded result is returned.

The wallet is **not charged again**.

### Conflicting Replay

If the same passage ID is reused with different request details, the system rejects the conflicting request rather than silently processing it as a new transaction.

This provides protection against duplicate toll deductions.

---

# Multithreading & Concurrency

Toll plazas naturally support concurrent activity because multiple lanes can process vehicles simultaneously.

TagNex demonstrates this using Java threads.

## Example Race Condition

Suppose a wallet contains:

```text
₹100
```

Two vehicles simultaneously attempt to pay:

```text
Vehicle A → ₹80
Vehicle B → ₹80
```

Without synchronization, both threads could potentially read the same original balance and approve both deductions.

This could produce an invalid negative balance.

---

## TagNex Synchronization

TagNex uses Java's `synchronized` mechanism to protect critical operations.

Conceptually:

```text
Thread 1
   │
   ├── Lock Wallet
   ├── Check Balance
   ├── Debit ₹80
   └── Balance = ₹20
              │
              ▼
         Release Lock

Thread 2
   │
   ├── Wait for Wallet Lock
   ├── Acquire Lock
   ├── Check Balance
   ├── ₹20 < ₹80
   └── Payment FAILED
```

Therefore:

```text
Initial Balance = ₹100
Successful Payment = ₹80
Failed Payment = ₹80
Final Balance = ₹20
```

No overdraft occurs.

---

## Thread Execution

Concurrent toll processing uses Java's standard threading model:

```java
Runnable
   ↓
Thread
   ↓
start()
   ↓
Concurrent execution
   ↓
join()
   ↓
Wait for workers
```

Worker threads perform the payment operation while the main console thread remains responsible for user interaction.

This separation prevents worker threads from competing for console input.

---

# In-Memory Storage

TagNex uses a centralized `InMemoryStore` as the application's session-level data store.

The store maintains entities such as:

```text
Owners
Vehicles
Wallets
Tags
Toll Plazas
Toll Lanes
Toll Rates
Transactions
Processed Toll Passages
```

The store uses Java Collections internally.

### Main Collection Types

| Collection | Purpose |
|---|---|
| `LinkedHashMap` | Entity storage with predictable insertion order |
| `HashMap` | Fast lookup and passage indexing |
| `HashSet` | Unique tagged-vehicle tracking |
| `ArrayList` | Transaction ledger |
| `TreeMap` | Sorted report aggregation |

The store exposes collection snapshots instead of exposing its internal collection objects directly.

For example:

```java
return new ArrayList<>(owners.values());
```

This prevents callers from directly modifying the store's internal collection structure.

---

# Transaction Ledger

All financial activity is represented through the transaction hierarchy.

The base abstraction is:

```text
Transaction
    │
    ├── RechargeTransaction
    │
    └── TollTransaction
```

A transaction stores information such as:

- Transaction ID
- Wallet ID
- Amount
- Balance after transaction
- Status
- Timestamp

This provides a common structure for wallet and toll financial records.

---

# Reporting & Analytics

TagNex includes reporting functionality based on the transaction ledger.

Available reports include:

### System Summary

Provides information such as:

- Total transactions
- Successful tolls
- Failed tolls
- Total toll collection

### Plaza Collections

Calculates successful toll revenue grouped by plaza.

Example:

```text
P1 → ₹8,000
P2 → ₹5,400
```

### Category Collections

Calculates successful toll revenue based on vehicle category.

Example:

```text
CAR   → ₹3,500
BUS   → ₹4,800
TRUCK → ₹5,100
```

### Wallet History

Displays transactions belonging to a specific wallet in reverse chronological order.

### Toll History

Supports filtering by:

- Plaza
- FASTag
- Status

Blank filters can be used to represent "all".

### Low-Balance Wallets

Wallets can be filtered using a caller-provided threshold.

For example:

```text
Threshold: ₹100
```

Only wallets with balances strictly below the threshold are returned.

---

# Reporting Rules

TagNex follows several important reporting rules.

### Recharge Is Not Toll Collection

A wallet recharge is a credit to the wallet.

It does not represent revenue collected by a toll plaza.

```text
Recharge
   ↓
Wallet Credit

Toll Payment
   ↓
Plaza Collection
```

### Only Successful Tolls Count

Failed toll transactions are recorded but do not contribute to toll revenue.

```text
SUCCESS → Included in collection
FAILED  → Not included
```

### Replays Do Not Create Duplicate Ledger Entries

A replayed passage returns the previously recorded result instead of creating another charge or transaction entry.

### Category Is Resolved Through the FASTag

For toll reports, the vehicle category is determined through:

```text
TollTransaction
      │
      ▼
FASTag
      │
      ▼
Vehicle
      │
      ▼
Category
```

---

# Exact Financial Representation

TagNex avoids using floating-point numbers for money.

Instead:

```text
₹1 = 100 paise
```

For example:

```text
₹500.00
↓
50000 paise
```

and:

```text
₹150.50
↓
15050 paise
```

Amounts are represented using `long` values internally.

Decimal input can be converted using exact decimal arithmetic rather than relying on binary floating-point representation.

This ensures consistent:

- Wallet balances
- Recharge amounts
- Toll amounts
- Transaction records
- Revenue calculations

---

# Object-Oriented Design

TagNex demonstrates several core OOP principles.

## Encapsulation

Domain classes keep their state private and expose controlled methods.

Example:

```java
private final String transactionId;
private final long amount;
```

Access is provided through getter methods.

---

## Inheritance

Vehicle types share a common parent:

```text
Vehicle
 ├── Car
 ├── Bus
 └── Truck
```

This allows common vehicle behavior to be represented once while allowing individual categories to provide their own characteristics.

---

## Polymorphism

A `Vehicle` reference can represent different concrete vehicle types:

```java
Vehicle vehicle;
```

The actual subclass determines the appropriate behavior at runtime.

---

## Abstraction

The payment system uses an abstraction for payment processing:

```text
PaymentProcessor
       │
       ▼
TollPaymentService
```

This separates the payment contract from the implementation.

---

# Layered Architecture

TagNex follows a layered design.

```text
                TagNexApplication
                       │
                       ▼
                    UI Menus
                       │
                       ▼
                  Service Layer
                       │
                       ▼
                  Domain Models
                       │
                       ▼
                InMemoryStore
```

### UI Layer

Responsible for:

- Displaying menus
- Reading user input
- Calling services
- Displaying results

### Service Layer

Responsible for:

- Business rules
- Validation
- Entity coordination
- Toll calculations
- Wallet operations
- Reporting

### Model Layer

Responsible for:

- Domain entities
- Entity state
- Local domain behavior

### Storage Layer

Responsible for:

- Centralized in-memory storage
- Entity lookup
- Transaction storage
- Passage tracking
- Thread-safe access

---

# Project Structure

The project is structured into clean, decoupled packages representing domain models, business services, storage repositories, concurrent worker threads, user interfaces, and utilities. Exactly **41 Java source files** comprise the system:

```text
TagNex/
│
├── src/
│   │
│   ├── app/                                 (1 file)
│   │   └── TagNexApplication.java           (Composition root, dependency wiring & top-level coordinator)
│   │
│   ├── model/                               (22 files)
│   │   ├── Owner.java                       (Vehicle owner domain entity)
│   │   ├── Vehicle.java                     (Abstract base vehicle with category & registration logic)
│   │   ├── Car.java                         (Polymorphic CAR specialization)
│   │   ├── Bus.java                         (Polymorphic BUS specialization)
│   │   ├── Truck.java                       (Polymorphic TRUCK specialization)
│   │   ├── Wallet.java                      (Prepaid balance entity with synchronized debit/credit locks)
│   │   ├── Money.java                       (Integer paise parsing, arithmetic & currency formatting)
│   │   ├── Tag.java                         (FASTag RFID entity binding vehicle registration to wallet)
│   │   ├── TagStatus.java                   (Enum: ACTIVE, BLOCKED lifecycle states)
│   │   ├── TollPlaza.java                   (Physical toll plaza facility entity)
│   │   ├── TollLane.java                    (Physical lane under a designated toll plaza)
│   │   ├── TollRate.java                    (Configured toll rate per plaza and vehicle category)
│   │   ├── TollRequest.java                 (Passage authorization request DTO)
│   │   ├── TollReceipt.java                 (Passage settlement receipt DTO with replay flag)
│   │   ├── Transaction.java                 (Abstract base financial ledger record)
│   │   ├── TollTransaction.java             (Specialized toll debit transaction with passage metadata)
│   │   ├── RechargeTransaction.java         (Specialized wallet top-up transaction)
│   │   ├── TransactionStatus.java           (Enum: SUCCESS, FAILED ledger states)
│   │   ├── InsufficientBalanceException.java(Custom runtime exception for low wallet balance)
│   │   ├── InvalidInputException.java       (Custom runtime exception for business rule violations)
│   │   ├── RecordNotFoundException.java     (Custom runtime exception for missing entities)
│   │   └── TagInactiveException.java        (Custom runtime exception for blocked FASTags)
│   │
│   ├── service/                             (9 files)
│   │   ├── OwnerService.java                (Owner onboarding and lookup business logic)
│   │   ├── VehicleService.java              (Vehicle validation and category factory)
│   │   ├── WalletService.java               (Wallet lifecycle, credit/debit, and threshold queries)
│   │   ├── TagService.java                  (FASTag issuance, vehicle linking & status updates)
│   │   ├── PlazaService.java                (Plaza and lane configuration management)
│   │   ├── TollRateService.java             (Toll matrix lookup and rate maintenance)
│   │   ├── PaymentProcessor.java            (Public interface for toll settlement engines)
│   │   ├── TollPaymentService.java          (Core payment processor with replay deduplication)
│   │   └── ReportService.java               (Analytics aggregator for collections & audits)
│   │
│   ├── storage/                             (1 file)
│   │   └── InMemoryStore.java               (Centralized thread-safe in-memory entity repository)
│   │
│   ├── thread/                              (2 files)
│   │   ├── TollTask.java                    (Runnable worker executing concurrent lane passages)
│   │   └── TollSimulation.java              (Thread lifecycle coordinator: start & join)
│   │
│   ├── UI/                                  (3 files)
│   │   ├── RegistrationMenu.java            (Owner and vehicle management console interface)
│   │   ├── TollMenu.java                    (Passage processing and simulation console interface)
│   │   └── ReportMenu.java                  (Revenue analytics and audit reporting console interface)
│   │
│   └── util/                                (3 files)
│       ├── IdGenerator.java                 (Thread-safe synchronized sequential ID generator)
│       ├── InputReader.java                 (Robust console scanner with retry and type parsing)
│       └── DemoData.java                    (Initial seed fixtures for immediate testing)
│
├── docs/
│   └── diagrams/                            (Official system diagrams & visual HTML viewer)
│       ├── 01_use_cases.svg                 (Actor and functional boundary use case model)
│       ├── 02_architecture.svg              (4-Tier layered system architecture)
│       ├── 03_unified_class_diagram.svg     (Complete production class model with associations)
│       ├── 04_collections.svg               (In-memory collection structures & data flow)
│       ├── 05_payment_activity.svg          (Payment decision & gate actuation activity flow)
│       ├── 06_payment_sequence.svg          (Runtime message sequence across lifelines)
│       ├── 07_exception_hierarchy.svg       (Custom exception tree & error recovery boundaries)
│       ├── 08_thread_interaction.svg        (Concurrent passage simulation & monitor lock)
│       └── view_all_diagrams.html           (Interactive browser gallery of all 8 diagrams)
│
├── .gitignore                               (Git exclusion rules for IDE and bin artifacts)
└── README.md                                (Comprehensive architectural and technical documentation)
```

---

# Core Components

## `TagNexApplication`

The application entry point and composition root.

Its responsibilities include:

- Creating the shared `InMemoryStore`
- Creating services
- Creating menus
- Connecting services to menus
- Loading demonstration data
- Managing top-level navigation
- Starting the application

The application does not duplicate business logic that already belongs to services.

---

## `InMemoryStore`

The central in-memory data registry.

It stores:

```text
Owners
Vehicles
Wallets
Tags
Plazas
Lanes
Rates
Transactions
Passage Index
Tagged Vehicles
```

Store operations are synchronized to support safe concurrent access.

---

## `PlazaService`

Handles toll infrastructure.

Responsibilities include:

- Add plaza
- Find plaza
- Add lane
- Find lane
- List plazas
- List lanes
- Find lanes belonging to a plaza

---

## `ReportService`

Reads recorded transaction data and generates reports.

It does not modify wallet balances or transaction records.

Responsibilities include:

- Plaza collection aggregation
- Category collection aggregation
- Wallet history
- Toll history filtering
- System summary

---

## `InputReader`

Provides centralized console input handling.

It supports:

- String input
- Required input
- Integer input
- Long input
- Invalid numeric input recovery

All menus use a shared input reader so that console access remains centralized.

---

## `DemoData`

Provides fictional seed data for quickly demonstrating the application.

Example seeded entities include:

```text
Aarav Sharma
Riya Mehta
Kabir Singh
```

Example vehicles:

```text
PB03AB1234 → CAR
PB10XY5678 → BUS
HR26TR9012 → TRUCK
```

Example toll infrastructure:

```text
P1 → Delhi Expressway
P2 → Chandigarh Highway
```

Demo rates are also configured for the supported vehicle categories.

---

# Application Workflow

The overall user journey is:

```text
Register Owner
      │
      ▼
Register Vehicle
      │
      ▼
Create Wallet
      │
      ▼
Recharge Wallet
      │
      ▼
Issue FASTag
      │
      ▼
Configure Toll Plaza
      │
      ▼
Configure Lane
      │
      ▼
Configure Toll Rate
      │
      ▼
Create Toll Request
      │
      ▼
Validate FASTag
      │
      ▼
Identify Vehicle
      │
      ▼
Identify Wallet
      │
      ▼
Calculate Toll
      │
      ▼
Debit Wallet
      │
      ▼
Record Transaction
      │
      ▼
Generate Receipt
      │
      ▼
Generate Reports
```

---

# Exception Handling

TagNex uses domain-specific exceptions to represent invalid business operations.

Examples include:

### `InsufficientBalanceException`

Thrown when a wallet does not have enough balance to pay a toll.

### `InvalidInputException`

Used for invalid or conflicting user input.

### `RecordNotFoundException`

Used when a required entity cannot be found.

### `TagInactiveException`

Thrown when a blocked/inactive FASTag is used for a toll transaction.

This allows business errors to be represented explicitly instead of relying only on generic Java exceptions.

---

# Thread Safety

Thread safety is handled at multiple levels.

The shared store synchronizes operations that modify or access its internal collections.

Payment processing protects critical wallet operations using synchronization.

This is particularly important because multiple toll requests can potentially target the same wallet concurrently.

The system therefore preserves the following invariant:

```text
Wallet balance must never become negative
because of a race condition.
```

---

# Collections Used

TagNex demonstrates several Java Collections.

### `LinkedHashMap`

Used for canonical entity registries where insertion order is useful.

```java
Map<String, Owner>
Map<String, Vehicle>
Map<String, Wallet>
```

### `HashMap`

Used for fast lookup structures such as processed passage indexing.

### `HashSet`

Used for uniqueness checks such as tagged vehicles.

### `ArrayList`

Used for ordered transaction history.

### `TreeMap`

Used for sorted reporting results such as plaza and category collections.

This combination provides a balance between lookup efficiency, uniqueness, ordering, and reporting requirements.

---

# Application Testing

A typical end-to-end test follows this sequence:

### 1. Register Owner

Create an owner such as:

```text
Aarav Sharma
```

---

### 2. Register Vehicle

Associate a vehicle:

```text
Registration: PB03AB1234
Category: CAR
```

---

### 3. Create Wallet

Create a wallet for the same owner.

Example:

```text
Wallet ID: WAL-101
```

---

### 4. Recharge Wallet

Recharge the wallet:

```text
₹500
```

Result:

```text
Balance = ₹500.00
```

---

### 5. Issue FASTag

Link:

```text
Vehicle → FASTag → Wallet
```

The system validates that the vehicle and wallet belong to the same owner.

---

### 6. Configure Plaza

Example:

```text
P1
Delhi Expressway
```

---

### 7. Configure Lane

Example:

```text
L1
under P1
```

---

### 8. Configure Rate

Example:

```text
P1 + CAR = ₹80
```

---

### 9. Process Toll

A toll request is submitted using the FASTag and configured plaza/lane.

The system:

```text
Identifies vehicle
      ↓
Finds wallet
      ↓
Calculates ₹80 toll
      ↓
Checks balance
      ↓
Debits wallet
      ↓
Records transaction
      ↓
Returns receipt
```

---

### 10. Verify Balance

If the initial balance was:

```text
₹500
```

After a successful ₹80 toll:

```text
₹500 - ₹80 = ₹420
```

---

### 11. Verify History

The transaction ledger should contain the recharge and toll transaction.

---

### 12. Verify Reports

Successful toll collection should include the ₹80 toll while the ₹500 recharge should not be counted as plaza revenue.

---

# Concurrent Toll Simulation

TagNex also supports concurrent toll-processing demonstrations.

A simulation can create multiple worker threads:

```text
Main Thread
     │
     ├── TollTask → Thread 1
     │
     └── TollTask → Thread 2
```

Each worker processes a toll request through the same payment-processing contract.

After starting the workers:

```java
thread1.start();
thread2.start();

thread1.join();
thread2.join();
```

The `join()` calls ensure the main thread waits for the worker operations to finish before displaying the final results.

The simulation can demonstrate:

- Independent toll requests
- Shared wallet contention
- Synchronization
- Successful payment
- Insufficient balance
- Replay handling

---

# Data Flow

The major data relationships can be summarized as:

```text
Owner
 │
 ├──────────────► Vehicle
 │                  │
 │                  ▼
 │                FASTag
 │                  │
 ▼                  ▼
Wallet ◄───────────┘
 │
 ▼
TollTransaction
 │
 ├── Plaza
 ├── Lane
 ├── Amount
 └── Status
```

The transaction ledger then becomes the source for reporting:

```text
Transactions
      │
      ├── Wallet History
      │
      ├── Plaza Collections
      │
      ├── Category Collections
      │
      ├── Toll History
      │
      └── System Summary
```

---

# Design Principles

TagNex follows several important software design principles:

### Single Responsibility

Different components have focused responsibilities.

```text
Model      → Domain state
Service    → Business logic
Store      → Data storage
UI         → User interaction
Utility    → Shared helpers
Thread     → Concurrent execution
```

### Separation of Concerns

Console menus do not directly manipulate storage collections or perform low-level payment logic.

### Dependency Injection

Menus and services receive the dependencies they need instead of creating independent copies of shared application state.

### Centralized State

The application uses one shared `InMemoryStore` during normal execution.

This prevents different services from accidentally maintaining inconsistent copies of the same data.

### Defensive Collection Exposure

The store returns collection snapshots rather than exposing its internal collection structures directly.

---

# Architectural Decisions (Design FAQ)


### 1. Why is there no "Delete Owner" or "Delete Vehicle" feature?
> **Principle: Financial Immutability, Referential Integrity & Non-Repudiation**
- **The Problem with Hard Deletion:** In a financial Electronic Toll Collection (ETC) system, vehicles and owners are tied to historical transactions (`TollTransaction`, `RechargeTransaction`). If an owner or vehicle were deleted from the database or memory, past ledger entries would reference nonexistent identifiers (orphan records / dangling pointers). This corrupts audit reports, distorts plaza revenue reconciliation, and violates legal compliance.
- **The TagNex Solution (Status Lifecycle):** Instead of deleting entities, TagNex implements a real-world **FASTag Lifecycle Model**:
  ```text
  [ACTIVE] ──(Deactivation / Violation)──> [BLOCKED]
  ```
  When a vehicle is sold, deregistered, or flagged for toll evasion, its FASTag status is changed to `TagStatus.BLOCKED`. The toll payment engine strictly rejects blocked tags (`TagInactiveException`), the gate remains closed, yet the entire financial audit history, owner identity, and historical ledger remain 100% intact.

---

### 2. Why are monetary values stored as `long` paise instead of `double` or `float`?
> **Principle: IEEE 754 Floating-Point Precision & Rounding Immunity**
- **The Binary Fraction Problem:** Standard binary floating-point numbers (`float` and `double`) cannot accurately represent fractions whose denominators are not powers of two. For example:
  ```java
  0.1 + 0.2 == 0.30000000000000004 // true in IEEE 754!
  ```
  In high-throughput toll networks processing hundreds of thousands of transactions daily, accumulating micro-rounding errors leads to "phantom money" discrepancies during daily plaza ledger reconciliation.
- **The TagNex Solution:** All balances, rates, and debits are strictly stored as `long` integers representing the smallest currency denomination: **paise** (`1 INR = 100 paise`).
  - User inputs (e.g., `150.50`) are parsed via `BigDecimal` in `Money.parse()` and converted to exact integer paise (`15050L`).
  - Currency conversion back to standard rupees (`Rs 150.50`) occurs exclusively at the presentation layer via `Money.format()`.

---

### 3. How does Idempotency and Replay Protection work?
> **Principle: At-Least-Once Messaging & Double-Billing Immunity**
- **The Hardware Failure Scenario:** At highway speeds, an RFID lane scanner or network gateway may transmit duplicate passage events for the same vehicle due to packet retries or optical sensor bounces. Processing each transmission independently would double-debit the motorist.
- **The TagNex Solution:** Every passage request carries a unique `passageId` (e.g., `PASS-001`).
  1. `TollPaymentService` queries `InMemoryStore.passage(passageId)`.
  2. If the passage ID already exists:
     - It checks whether the `tagId` and `plazaId` match the original transaction.
     - If matched, it immediately returns the previously cached `TollReceipt` marked `isReplay = true`.
     - **No wallet debit occurs, no new ledger record is written, and no physical barrier is triggered.**
  3. If the passage ID already exists but with conflicting metadata (e.g., different tag or plaza), it rejects the request with `InvalidInputException` to prevent fraud.

---

### 4. Why is Multithreading necessary, and how are Race Conditions prevented?
> **Principle: Concurrency Safety on Shared Financial Assets**
- **The Concurrent Overdraft Vulnerability:** Consider a commercial fleet or family account where multiple vehicles share a single corporate wallet containing `Rs 200`. Vehicle 1 and Vehicle 2 arrive at different toll lanes simultaneously, each incurring a `Rs 150` toll:
  ```text
  Thread A (Lane 1): Reads balance (Rs 200) -> Balance >= Rs 150 (OK)
  Thread B (Lane 2): Reads balance (Rs 200) -> Balance >= Rs 150 (OK)
  Thread A: Debits Rs 150 -> Balance becomes Rs 50
  Thread B: Debits Rs 150 -> Balance becomes -Rs 100 (ILLEGAL OVERDRAFT!)
  ```
- **The TagNex Solution:**
  - `Wallet.debit()` and `Wallet.credit()` methods acquire the intrinsic monitor lock of that specific `Wallet` instance (`synchronized`).
  - While Thread A is executing inside `debit()`, Thread B is placed in the `BLOCKED` state.
  - When Thread B eventually acquires the lock, it re-evaluates the updated balance (`Rs 50`), discovers that `50 < 150`, and safely throws an `InsufficientBalanceException`.
  - Concurrency is orchestrated via `TollTask` (`Runnable`) and `TollSimulation`, which launches worker threads via `Thread.start()` and blocks for total completion using `Thread.join()`.

---

### 5. Why does `InMemoryStore` use Defensive Copying?
> **Principle: Encapsulation & Thread-Safe State Isolation**
- If `InMemoryStore.getWallets()` returned the raw reference to `this.wallets.values()`, external classes could call `.clear()` or add items directly without acquiring the synchronized monitor lock of `InMemoryStore`.
- By returning `new ArrayList<>(wallets.values())`, the store exposes an isolated, immutable point-in-time snapshot. External code can iterate safely without throwing `ConcurrentModificationException` while background threads update the store.

---

### 6. Why use the `PaymentProcessor` interface instead of calling `TollPaymentService` directly?
> **Principle: Dependency Inversion & Extensibility (SOLID)**
- `TollMenu` and `TollSimulation` depend on the high-level `PaymentProcessor` interface rather than the concrete `TollPaymentService` implementation:
  ```java
  public interface PaymentProcessor {
      TollReceipt process(TollRequest request);
  }
  ```
- This decouples the presentation and threading layers from the core financial business logic. In Phase 2 or enterprise deployment, the underlying implementation can be swapped for an external bank payment gateway or a mock testing harness without altering UI or threading code.

---

### 7. Why are Custom Exceptions unchecked (`RuntimeException`)?
> **Principle: Clean Code & Fail-Fast Business Semantics**
- Exceptions like `InsufficientBalanceException`, `InvalidInputException`, and `TagInactiveException` represent business domain validation rejections rather than unrecoverable platform failures.
- Extending `RuntimeException` eliminates boilerplate `throws` declarations across service method signatures while allowing console menus to catch domain rejections cleanly in a single `try-catch` block:
  ```java
  try {
      payments.process(request);
  } catch (RuntimeException e) {
      System.out.println("Error: " + e.getMessage());
  }
  ```

---

# Academic Evaluation & Java Syllabus Mapping

TagNex is engineered to demonstrate mastery across the entire undergraduate Java Object-Oriented Programming and Concurrency curriculum:

| Syllabus Module | Java Feature Employed | TagNex Implementation in Code |
|---|---|---|
| **Encapsulation & Data Hiding** | `private` instance variables, public getters/setters, final immutability | `Owner`, `Vehicle`, `Wallet`, `Tag`, `TollPlaza`, `TollRate` |
| **Inheritance** | Class hierarchy via `extends` | Abstract `Vehicle` extended by `Car`, `Bus`, `Truck`; Abstract `Transaction` extended by `TollTransaction`, `RechargeTransaction` |
| **Polymorphism** | Dynamic method dispatch & override | `vehicle.getCategory()` overridden in `Car` ("CAR"), `Bus` ("BUS"), `Truck` ("TRUCK") |
| **Abstraction** | Abstract classes & Interfaces | `PaymentProcessor` interface implemented by `TollPaymentService`; `abstract class Vehicle`, `abstract class Transaction` |
| **Collections Framework** | `LinkedHashMap`, `HashMap`, `ArrayList`, `HashSet`, `TreeMap` | Predictable FIFO order (`LinkedHashMap`), O(1) replay lookups (`HashMap`), ledger history (`ArrayList`), tag uniqueness (`HashSet`), sorted analytics (`TreeMap`) |
| **Exception Handling** | Custom exceptions, `try-catch-finally`, `serialVersionUID` | `InsufficientBalanceException`, `InvalidInputException`, `RecordNotFoundException`, `TagInactiveException` |
| **Multithreading** | `Runnable`, `Thread`, `synchronized`, `join()` | `TollTask` implements `Runnable`; `TollSimulation` manages thread lifecycles and parallel lane passage execution |
| **Concurrency Synchronization** | Intrinsic object monitors & lock mutual exclusion | `synchronized` methods in `Wallet` (`debit`/`credit`) and `InMemoryStore` preventing race-condition overdrafts |
| **Financial Arithmetic** | Precision arithmetic via `BigDecimal` & `long` | `Money` class handling integer paise conversions, zero float drift |
| **Layered Architecture** | Modularity & Dependency Injection | Clean 4-tier separation: UI (`RegistrationMenu`, `TollMenu`, `ReportMenu`), Service (`OwnerService`, etc.), Model, Storage (`InMemoryStore`) |

---

# Technologies

| Technology | Usage |
|---|---|
| Java | Core application language |
| OOP | Domain modelling and architecture |
| Java Collections | In-memory data management |
| `BigDecimal` | Exact decimal-to-paise conversion |
| `long` | Internal financial representation |
| `synchronized` | Thread safety |
| `Runnable` | Worker task abstraction |
| `Thread` | Concurrent toll processing |
| `Scanner` | Console input |
| Git | Version control |

---

# How to Run

## Requirements

Install:

- JDK 17 or newer
- `java`
- `javac`
- Git

Verify Java:

```bash
java -version
javac -version
```

---

## Compile

From the project root:

```bash
rm -rf out
mkdir -p out

javac -d out $(find src -name "*.java")
```

This compiles all Java source files into the `out` directory.

---

## Run

```bash
java -cp out app.TagNexApplication
```

The application then starts in the console.

---

## Using the Application

The application provides separate areas for:

```text
Registration
Wallet & FASTag
Toll Management
Reports
```

Select the required option from the main menu and follow the prompts.

Selecting:

```text
0
```

inside a submenu returns to the main menu.

Selecting:

```text
0
```

from the main menu exits the application.

---

# Project Status

TagNex currently provides a complete in-memory ETC simulation covering:

- Owner registration
- Vehicle registration
- Wallet management
- FASTag management
- Toll plaza management
- Toll lane management
- Toll rate configuration
- Toll payment processing
- Transaction recording
- Replay protection
- Financial precision
- Reporting
- Concurrent toll simulation
- Thread-safe shared storage

The application is designed as a foundation that can later be extended with persistent storage, external integrations, and additional reporting capabilities.

---

# Future Extensions

Potential future improvements include:

- MySQL/JDBC persistence
- DAO-based database architecture
- CSV transaction export
- File-based audit logs
- Java Stream API-based analytics
- Lambda-based filtering and reporting
- REST API integration
- Web or desktop frontend
- Real FASTag/payment gateway integration
- Persistent transaction history

These extensions can be added without fundamentally changing the separation between the domain model, services, storage, and UI layers.

---

# Team Ownership & Module Segregation

TagNex is developed as a modular four-person team project with clear segregation of responsibilities, data boundaries, and technical complexity (totaling exactly **41 source files**):

| Team Member | Primary Responsibility | File Count | Key Files Owned |
|---|---|---|---|
| **Lovish** | Registration, Vehicle Polymorphism & App Orchestration | 10 files | `Owner`, `Vehicle`, `Car`, `Bus`, `Truck`, `OwnerService`, `VehicleService`, `IdGenerator`, `RegistrationMenu`, `TagNexApplication` |
| **Aarzoo** | Wallets, FASTags, Money Accounting & Concurrency | 12 files | `Wallet`, `Tag`, `TagStatus`, `Money`, `WalletService`, `TagService`, `TollTask`, `TollSimulation`, `RechargeTransaction`, 3 Exceptions |
| **Khwaish** | Toll Rates, Payment Engine & Idempotency | 9 files | `TollRate`, `TollRequest`, `TollReceipt`, `TollTransaction`, `TollRateService`, `TollPaymentService`, `PaymentProcessor`, `TagInactiveException`, `TollMenu` |
| **Piyush** | Infrastructure, Storage, Input & Analytics Reporting | 10 files | `TollPlaza`, `TollLane`, `Transaction`, `TransactionStatus`, `PlazaService`, `ReportService`, `InMemoryStore`, `InputReader`, `DemoData`, `ReportMenu` |

---

### 1. Lovish's Module (Registration & Application Orchestration — 10 Files)
The registration module manages the onboarding of vehicle owners, polymorphic vehicle definitions, and the top-level application workflow:
- **Files Owned:**
  - Models: `src/model/Owner.java`, `src/model/Vehicle.java`, `src/model/Car.java`, `src/model/Bus.java`, `src/model/Truck.java`
  - Services: `src/service/OwnerService.java`, `src/service/VehicleService.java`
  - Utilities: `src/util/IdGenerator.java` (Thread-safe synchronized sequential ID generator)
  - UI: `src/UI/RegistrationMenu.java`
  - Main Coordinator: `src/app/TagNexApplication.java`
- **Core Concepts Demonstrated:**
  - Object-Oriented Inheritance & Polymorphism (Vehicle abstraction with category overrides).
  - Alphanumeric string normalization and duplicate registration rejection.
  - Direct integration with centralized `InMemoryStore` for unified entity tracking.

---

### 2. Aarzoo's Module (Wallets, FASTags & Concurrency — 12 Files)
This module owns financial accounting, tag lifecycle, and multithreaded passage execution:
- **Files Owned:**
  - Models: `src/model/Wallet.java`, `src/model/Tag.java`, `src/model/TagStatus.java`, `src/model/Money.java`, `src/model/RechargeTransaction.java`
  - Services: `src/service/WalletService.java`, `src/service/TagService.java`
  - Exceptions: `src/model/InsufficientBalanceException.java`, `src/model/InvalidInputException.java`, `src/model/RecordNotFoundException.java`
  - Concurrency / Threads: `src/thread/TollTask.java` (`Runnable`), `src/thread/TollSimulation.java` (`Thread.start()` & `join()`)
- **Core Concepts Demonstrated:**
  - Thread synchronization (`synchronized` debit and credit locks on individual wallet instances).
  - Exact integer paise arithmetic preventing floating-point rounding errors.
  - Ownership validation: Strictly preventing a vehicle from being linked to a wallet owned by a different person.
  - Multithreaded race-condition simulation handling concurrent passage demands on a shared wallet.

---

### 3. Khwaish's Module (Toll Rates & Payment Processing Engine — 9 Files)
The toll engine handles dynamic pricing, passage validation, balance deduction, and replay deduplication:
- **Files Owned:**
  - Models: `src/model/TollRate.java`, `src/model/TollRequest.java`, `src/model/TollReceipt.java`, `src/model/TollTransaction.java`
  - Services: `src/service/TollRateService.java`, `src/service/TollPaymentService.java`
  - Interfaces: `src/service/PaymentProcessor.java`
  - Exceptions: `src/model/TagInactiveException.java`
  - UI: `src/UI/TollMenu.java`
- **Core Concepts Demonstrated:**
  - Synchronized payment processing coordinator ensuring atomicity across tag, rate, and wallet lookups.
  - Idempotency & Replay Protection: Returning cached receipts for duplicate passage IDs without double-charging.
  - Constructor overloading in `TollReceipt` to differentiate between fresh passages and replayed cached results.

---

### 4. Piyush's Module (Infrastructure, In-Memory Storage & Analytics Reporting — 10 Files)
The infrastructure and reporting module provides shared storage, physical toll configuration, and audit summaries:
- **Files Owned:**
  - Infrastructure Models: `src/model/TollPlaza.java`, `src/model/TollLane.java`
  - Transaction Audit Models: `src/model/Transaction.java`, `src/model/TransactionStatus.java`
  - Storage: `src/storage/InMemoryStore.java`
  - Services: `src/service/PlazaService.java`, `src/service/ReportService.java`
  - Utilities: `src/util/InputReader.java`, `src/util/DemoData.java`
  - UI: `src/UI/ReportMenu.java`
- **Core Concepts Demonstrated:**
  - Encapsulated in-memory storage publishing defensive copy snapshots of maps and lists.
  - Revenue aggregation: Calculating plaza-wise collections, vehicle category breakdowns, and low-balance queries.
  - Shared console tokenization, numeric validation loops, and startup fixture seeding (`DemoData`).

---

# Project Goal

The goal of TagNex is to demonstrate how a real-world Electronic Toll Collection system can be modelled using standard Java programming concepts.

The project combines:

```text
Object-Oriented Design
        +
Collections
        +
Exception Handling
        +
Financial Accounting
        +
Layered Architecture
        +
Concurrency
        +
Transaction Processing
        +
Reporting
```

into a single working console application.

TagNex therefore serves as both an ETC simulation and a practical demonstration of building a modular Java application around shared domain models, services, storage, and concurrent operations.