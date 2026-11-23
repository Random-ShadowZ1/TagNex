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

The project is organized into domain models, services, storage, utilities, UI, and application startup components.

```text
TagNex/
│
├── src/
│   │
│   ├── app/
│   │   └── TagNexApplication.java
│   │
│   ├── model/
│   │   ├── Owner.java
│   │   ├── Vehicle.java
│   │   ├── Car.java
│   │   ├── Bus.java
│   │   ├── Truck.java
│   │   ├── Wallet.java
│   │   ├── Tag.java
│   │   ├── TagStatus.java
│   │   ├── Transaction.java
│   │   ├── TollTransaction.java
│   │   ├── TollPlaza.java
│   │   ├── TollLane.java
│   │   ├── TollRate.java
│   │   ├── TollRequest.java
│   │   ├── TollReceipt.java
│   │   └── TransactionStatus.java
│   │
│   ├── service/
│   │   ├── OwnerService.java
│   │   ├── VehicleService.java
│   │   ├── WalletService.java
│   │   ├── TagService.java
│   │   ├── PlazaService.java
│   │   ├── TollRateService.java
│   │   ├── PaymentProcessor.java
│   │   ├── TollPaymentService.java
│   │   └── ReportService.java
│   │
│   ├── storage/
│   │   └── InMemoryStore.java
│   │
│   ├── util/
│   │   ├── InputReader.java
│   │   ├── Money.java
│   │   ├── IdGenerator.java
│   │   └── DemoData.java
│   │
│   ├── UI/
│   │   ├── RegistrationMenu.java
│   │   ├── WalletTagMenu.java
│   │   ├── TollMenu.java
│   │   └── ReportMenu.java
│   │
│   └── thread/
│       ├── TollTask.java
│       └── TollSimulation.java
│
└── README.md
```

> Package/file organization may evolve as the project is refactored; the architecture remains centered around the same model, service, storage, utility, UI, and threading responsibilities.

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

# Team Ownership

TagNex is developed as a four-member team project with separate responsibilities across the application.

| Team Member | Primary Responsibility |
|---|---|
| Lovish | Registration and architecture |
| Aarzoo | Wallets, FASTags and concurrency |
| Khwaish | Toll rates and payment engine |
| Piyush | Infrastructure, storage and reporting |

### Piyush's Module

The infrastructure and analytics portion includes:

```text
TollPlaza
TollLane
Transaction
InMemoryStore
PlazaService
ReportService
InputReader
DemoData
ReportMenu
Application Integration
```

This module provides the shared storage and reporting foundation used by the rest of the application.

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