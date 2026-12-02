# TagNex — Electronic Toll Collection System

## Phase 2 | MySQL and JDBC

Use JDK 17+ and MySQL 8.0.16+. The Connector/J driver is in `lib/`. Run commands from the project root. Each teammate uses a local database.

1. Run [database/schema.sql](database/schema.sql) in MySQL Workbench. It creates `tagnex` and nine tables. Existing rows are preserved.
2. In PowerShell run `Copy-Item db.example.properties db.properties` once. Set your URL, username and password in the ignored local copy. Keep credentials out of Git.
3. Check the connection and run the owner test.

```powershell
javac --release 17 -encoding UTF-8 -cp "lib/*" -d bin -sourcepath src tests/ConnectionTest.java tests/OwnerDAOTest.java
java -cp "bin;lib/*" ConnectionTest
java -cp "bin;lib/*" OwnerDAOTest
```

Expect `Connected to tagnex` and `OwnerDAO passed.` The [owner DAO](src/dao/OwnerDAO.java) saves names, finds owners by ID and lists them. The test rolls back its insert. MySQL can still skip a generated ID.

Use `.\run.cmd` to compile and start the Windows terminal app.

### Team setup

See the [JDBC guide](docs/JDBC.md) for DAO examples, generated IDs, transaction rules and module ownership. Use `bin:lib/*` for the runtime classpath on macOS and Linux. If the driver is missing, check that the Connector/J JAR is in `lib/` and that the launch command includes it.

---

## Phase 1 reference

The original design, diagrams and commands below describe the in-memory version.

TagNex is a Java-based **Electronic Toll Collection (ETC) simulation system** designed to model the core workflow of a FASTag-enabled toll network.

The system demonstrates:

- Object-Oriented Programming
- Inheritance and polymorphism
- Encapsulation
- Interfaces and abstraction
- Java Collections
- Exception handling
- Financial transaction processing
- Thread synchronization
- Concurrent toll processing
- Replay/idempotency protection
- In-memory storage
- Toll collection analytics
- Layered architecture

The application is implemented as a **console-based Java application** with a centralized in-memory data store.

---

# Project Structure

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
│   │   ├── Money.java
│   │   ├── Tag.java
│   │   ├── TagStatus.java
│   │   ├── TollPlaza.java
│   │   ├── TollLane.java
│   │   ├── TollRate.java
│   │   ├── TollRequest.java
│   │   ├── TollReceipt.java
│   │   ├── Transaction.java
│   │   ├── TollTransaction.java
│   │   ├── RechargeTransaction.java
│   │   ├── TransactionStatus.java
│   │   ├── InsufficientBalanceException.java
│   │   ├── InvalidInputException.java
│   │   ├── RecordNotFoundException.java
│   │   └── TagInactiveException.java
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
│   ├── thread/
│   │   ├── TollTask.java
│   │   └── TollSimulation.java
│   │
│   ├── UI/
│   │   ├── RegistrationMenu.java
│   │   ├── TollMenu.java
│   │   └── ReportMenu.java
│   │
│   └── util/
│       ├── IdGenerator.java
│       ├── InputReader.java
│       └── DemoData.java
│
├── docs/
│   └── diagrams/
│       ├── 01_use_cases.svg
│       ├── 02_architecture.svg
│       ├── 03_unified_class_diagram.svg
│       ├── 04_collections.svg
│       ├── 05_payment_activity.svg
│       ├── 06_payment_sequence.svg
│       ├── 07_exception_hierarchy.svg
│       ├── 08_thread_interaction.svg
│       └── view_all_diagrams.html
│
├── .gitignore
└── README.md
```

---

# Core Components

## `TagNexApplication`

The main application entry point and composition root.

Its responsibilities include:

- Creating the shared `InMemoryStore`
- Creating the required services
- Creating the console menus
- Connecting services to menus
- Managing top-level navigation
- Starting the application

The application coordinates the different modules while keeping business logic inside the appropriate service classes.

---

# `InMemoryStore`

`InMemoryStore` acts as the central in-memory repository for the application.

It maintains the application's shared state, including:

```text
Owners
Vehicles
Wallets
Tags
Toll Plazas
Toll Lanes
Toll Rates
Transactions
Passage Index
```

The store is shared between services so that every service works with the same application state.

Store operations are synchronized where required to support concurrent toll processing safely.

---

# Model Layer

The model layer represents the core entities of the TagNex system.

## Owner

Represents a vehicle owner.

An owner can have:

- Vehicles
- Wallets
- FASTags

---

## Vehicle

`Vehicle` is an abstract base class representing a registered vehicle.

It is extended by:

```text
Vehicle
 ├── Car
 ├── Bus
 └── Truck
```

Each subclass provides its corresponding vehicle category.

This demonstrates:

- Inheritance
- Abstraction
- Polymorphism

---

## Wallet

Represents the financial wallet used to pay tolls.

A wallet supports:

- Credit/recharge
- Debit
- Balance checking
- Transaction association
- Low-balance checking

Wallet debit and credit operations are synchronized to protect the balance during concurrent access.

---

# Money Handling

## `Money`

TagNex uses integer paise internally for financial calculations.

```text
₹1 = 100 paise
```

For example:

```text
₹150.50
```

is internally represented as:

```text
15050 paise
```

This avoids floating-point rounding problems.

User-facing amounts are converted back to rupee notation when displayed.

Example:

```text
Amount: ₹80.00
Balance: ₹420.00
```

This means the application can retain exact financial arithmetic internally while presenting normal Indian currency formatting to the user.

---

# FASTag

## `Tag`

Represents a FASTag associated with:

```text
Vehicle
   ↓
FASTag
   ↓
Wallet
```

The FASTag stores the vehicle registration and wallet association.

---

## `TagStatus`

FASTags have lifecycle states:

```text
ACTIVE
BLOCKED
```

An active FASTag can be used for toll payments.

A blocked FASTag cannot be used for successful toll processing.

---

# Toll Infrastructure

Toll infrastructure is managed separately from toll payment processing.

This separation keeps infrastructure configuration and financial processing independent.

## `TollPlaza`

Represents a physical toll plaza.

A plaza contains multiple toll lanes.

---

## `TollLane`

Represents an individual toll lane belonging to a toll plaza.

Each lane is associated with:

- Lane ID
- Plaza ID
- Vehicle category
- Toll rate

---

## Automatic Lane Creation

When a new toll plaza is created, TagNex automatically creates the standard three lanes for that plaza.

The default configuration is:

| Lane | Vehicle Category | Toll Rate |
|---|---|---:|
| Lane 1 | CAR | ₹80.00 |
| Lane 2 | TRUCK | ₹100.00 |
| Lane 3 | BUS | ₹100.00 |

Therefore, the normal configuration flow is:

```text
Create Plaza
     │
     ▼
Plaza ID Generated
     │
     ▼
Automatically Create 3 Lanes
     │
     ├── CAR   → ₹80.00
     ├── TRUCK → ₹100.00
     └── BUS   → ₹100.00
```

Users do not need to manually create these standard lanes after creating a plaza.

---

# Toll Rate

## `TollRate`

Represents the configured toll amount for a vehicle category at a toll location.

Rates are internally stored using exact financial representation and displayed in rupees.

Example:

```text
CAR   → ₹80.00
TRUCK → ₹100.00
BUS   → ₹100.00
```

---

# Service Layer

The service layer contains the application's business logic.

---

## `OwnerService`

Handles:

- Owner registration
- Owner lookup
- Owner validation

---

## `VehicleService`

Handles:

- Vehicle registration
- Registration-number validation
- Vehicle lookup
- Vehicle category creation

---

## `WalletService`

Handles:

- Wallet creation
- Wallet lookup
- Recharge
- Debit
- Balance validation
- Low-balance queries
- Wallet transaction history

---

## `TagService`

Handles FASTag operations.

Responsibilities include:

- Issue FASTag
- Find FASTag
- Find FASTag by vehicle
- List FASTags
- Change FASTag status

The current status method is:

```java
tagService.setStatus(tagId, newStatus);
```

Supported statuses are:

```text
ACTIVE
BLOCKED
```

---

# `PlazaService`

`PlazaService` manages toll infrastructure.

Responsibilities include:

- Create toll plaza
- Generate plaza IDs
- Find plazas
- List plazas
- Create/configure lanes
- Find lanes
- List lanes belonging to a plaza

New plazas automatically receive the standard lane configuration.

---

# `TollRateService`

Handles toll-rate lookup and rate configuration.

The payment engine uses the configured toll rate to determine how much should be deducted from the wallet.

---

# `PaymentProcessor`

`PaymentProcessor` is the abstraction used by the toll-processing layer.

It allows the UI and concurrency components to depend on a payment-processing contract rather than directly depending on the concrete implementation.

Example:

```java
public interface PaymentProcessor {
    TollReceipt process(TollRequest request);
}
```

The concrete implementation is:

```text
TollPaymentService
```

---

# `TollPaymentService`

This is the core financial processing engine.

A toll payment follows the general flow:

```text
Vehicle Registration
        │
        ▼
Find FASTag
        │
        ▼
Validate FASTag Status
        │
        ▼
Find Vehicle
        │
        ▼
Find Wallet
        │
        ▼
Find Toll Lane / Rate
        │
        ▼
Calculate Toll
        │
        ▼
Check Wallet Balance
        │
        ▼
Debit Wallet
        │
        ▼
Create Transaction
        │
        ▼
Generate Receipt
```

The payment service also handles duplicate passage protection.

---

# Toll Processing

Toll Processing is focused on **making toll payments**.

The toll-payment operation is named:

```text
Make Toll Payment
```

The user provides the vehicle information required by the current application flow, such as:

```text
Vehicle Category
Registration Number
```

The system then identifies the corresponding FASTag, wallet, plaza/lane rate and generates the passage automatically.

The user does **not** manually enter a passage ID.

---

# Automatic Passage ID

A passage ID is generated automatically when a toll payment is processed.

For example:

```text
PASS-001
PASS-002
PASS-003
```

The passage ID becomes part of the toll transaction and receipt.

This allows the system to identify individual toll passages and support replay protection.

---

# Toll Payment Result

For a successful payment, the system displays information such as:

```text
Vehicle Registration
Vehicle Category
Passage ID
Amount Deducted
Previous Balance
Remaining Balance
Payment Status
```

Example:

```text
Registration : PB03AB1234
Category     : CAR
Passage ID   : PASS-001
Amount       : ₹80.00
Old Balance  : ₹500.00
New Balance  : ₹420.00
Status       : SUCCESS
```

---

# Failed Payment

If the wallet does not have enough balance, the payment must not be completed.

For example:

```text
Wallet Balance : ₹50.00
Toll Amount    : ₹80.00
```

The result is:

```text
Payment Status : FAILED
Reason         : Insufficient balance
```

The wallet must not become negative.

A failed payment is not counted as successful toll collection.

---

# Replay Protection

TagNex protects against duplicate toll passages.

A passage has a unique:

```text
passageId
```

If the same passage is submitted again, the payment engine checks the previously processed passage.

For a valid replay:

```text
No second wallet debit
No duplicate financial transaction
Previous receipt returned
Replay flag = true
```

This prevents double billing.

---

# Duplicate Passage Flow

```text
First Request
     │
     ▼
PASS-001
     │
     ▼
Validate
     │
     ▼
Debit ₹80
     │
     ▼
Record Transaction
     │
     ▼
Return Receipt
```

If the same passage is submitted again:

```text
PASS-001
     │
     ▼
Already Exists?
     │
     ▼
YES
     │
     ▼
Return Previous Receipt
     │
     ▼
No Second Debit
```

---

# Reports

`ReportService` reads the transaction ledger and generates analytics.

Reports include:

- System Summary
- Plaza Collection
- Category Collection
- Wallet History
- Toll History
- Low Balance Wallets

---

# System Summary

The system summary provides an overall view of toll activity.

It can include:

```text
Successful Transactions
Failed Transactions
Total Toll Collection
```

Only successful toll transactions contribute to toll collection.

Recharge amounts are wallet funding and therefore should not be counted as toll-plaza revenue.

---

# Plaza Collection

Plaza collection groups successful toll transactions by plaza.

Example:

```text
Delhi Expressway    ₹160.00
Chandigarh Highway  ₹100.00
```

Only successful toll deductions contribute to collection totals.

---

# Category Collection

Category collection groups successful toll transactions by vehicle type.

Example:

```text
CAR    ₹160.00
TRUCK  ₹100.00
BUS    ₹100.00
```

---

# Wallet History

Wallet history shows financial activity associated with a wallet.

Information can include:

```text
Date / Time
Vehicle Registration
Vehicle Category
Transaction Type
Amount
Balance
Status
Passage ID
```

Toll deductions are displayed in rupees with decimals.

---

# Toll History

Toll history provides a view of processed toll passages.

A toll record can contain:

```text
Passage ID
Vehicle Registration
Vehicle Category
Plaza
Lane
Amount
Status
Date / Time
```

The history can be used to verify that successful toll transactions match the collection reports.

---

# Low Balance Wallets

The reporting module can identify wallets whose balances fall below the configured threshold.

This is useful for monitoring wallets that may require recharge.

---

# Application Workflow

The complete system workflow is:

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
Create Toll Plaza
      │
      ▼
Automatic Lane Creation
      │
      ├── CAR   → ₹80.00
      ├── TRUCK → ₹100.00
      └── BUS   → ₹100.00
      │
      ▼
Make Toll Payment
      │
      ▼
Enter Vehicle Category
      │
      ▼
Enter Registration Number
      │
      ▼
Generate Passage ID
      │
      ▼
Find FASTag
      │
      ▼
Validate FASTag
      │
      ▼
Find Wallet
      │
      ▼
Find Applicable Rate
      │
      ▼
Check Balance
      │
      ├── Insufficient
      │       ↓
      │    FAILED
      │
      └── Sufficient
              ↓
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

# Important Separation of Responsibilities

TagNex separates infrastructure management from toll processing.

## Toll Infrastructure

Responsible for:

```text
Add Plaza
Automatic Lane Creation
Lane Configuration
Toll Rate Configuration
View Infrastructure
```

## Toll Processing

Responsible for:

```text
Make Toll Payment
Generate Passage ID
Calculate Toll
Debit Wallet
Record Transaction
Generate Receipt
```

This prevents infrastructure configuration operations from being mixed with financial toll processing.

---

# Exception Handling

TagNex uses custom exceptions to represent business-level errors.

## `InsufficientBalanceException`

Thrown when a wallet does not have enough balance to pay a toll.

---

## `InvalidInputException`

Used for invalid or conflicting user input.

Examples include:

- Duplicate vehicle registration
- Invalid wallet ownership
- Conflicting passage information
- Invalid business operation

---

## `RecordNotFoundException`

Used when an expected entity does not exist.

Examples:

```text
Owner not found
Vehicle not found
Wallet not found
Tag not found
Plaza not found
Lane not found
```

---

## `TagInactiveException`

Thrown when a blocked FASTag is used for toll payment.

---

# Thread Safety

TagNex supports concurrent toll-processing demonstrations.

This is important because multiple toll lanes may process vehicles at approximately the same time.

The system protects shared financial state using synchronization.

For example, wallet operations are synchronized so that two concurrent toll requests cannot incorrectly spend the same balance.

The intended invariant is:

```text
Wallet balance must never become negative
because of a race condition.
```

---

# Concurrent Toll Simulation

The project contains:

```text
TollTask
TollSimulation
```

`TollTask` implements:

```java
Runnable
```

and represents a worker that executes a toll passage.

`TollSimulation` manages the worker threads.

Typical execution:

```java
thread1.start();
thread2.start();

thread1.join();
thread2.join();
```

`start()` begins concurrent execution.

`join()` makes the main thread wait until the worker finishes.

---

# Concurrent Payment Example

Suppose:

```text
Wallet Balance = ₹200
```

Two simultaneous tolls each cost:

```text
₹150
```

Without synchronization:

```text
Thread A reads ₹200 → enough
Thread B reads ₹200 → enough

Thread A → ₹50
Thread B → -₹100
```

This is an invalid financial result.

With synchronization:

```text
Thread A
   ↓
Debit ₹150
   ↓
Balance = ₹50
   ↓
Thread B gets lock
   ↓
Checks ₹50 < ₹150
   ↓
InsufficientBalanceException
```

Therefore the wallet remains valid.

---

# Collections Used

TagNex demonstrates multiple Java Collections.

## `LinkedHashMap`

Used where predictable insertion order and key-based lookup are useful.

Examples include entity registries.

---

## `HashMap`

Used for fast lookup structures such as passage indexing.

---

## `HashSet`

Used where uniqueness is required.

---

## `ArrayList`

Used for ordered transaction/history collections.

---

## `TreeMap`

Used where sorted reporting results are useful.

---

# Data Flow

The major entity relationships are:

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
Toll Payment
 │
 ▼
TollTransaction
 │
 ├── Plaza
 ├── Lane
 ├── Vehicle Category
 ├── Amount
 ├── Passage ID
 └── Status
```

The transaction ledger then becomes the source for reporting:

```text
Transactions
      │
      ├── Wallet History
      │
      ├── Plaza Collection
      │
      ├── Category Collection
      │
      ├── Toll History
      │
      └── System Summary
```

---

# Financial Architecture

TagNex separates financial storage from financial presentation.

Internally:

```text
₹80.00
   ↓
8000 paise
```

The application performs arithmetic using integer paise.

At the presentation layer:

```text
8000 paise
   ↓
₹80.00
```

This provides exact arithmetic while keeping the console output user-friendly.

---

# Why Use `long` Paise?

Using `double` for financial calculations can introduce floating-point precision errors.

For example:

```text
0.1 + 0.2
```

cannot always be represented exactly using binary floating-point arithmetic.

For a tolling system, even small rounding errors can accumulate across many transactions.

Therefore:

```text
1 rupee = 100 paise
```

and monetary amounts are represented internally using `long`.

---

# Why Use `BigDecimal` for Input?

User input may contain decimal values:

```text
150.50
```

`BigDecimal` provides exact decimal handling when converting the entered rupee amount into paise.

The general flow is:

```text
User enters ₹150.50
        ↓
BigDecimal parsing
        ↓
Convert to paise
        ↓
15050L
        ↓
Store / calculate
        ↓
Format back to ₹150.50
```

---

# Design Principles

## Single Responsibility

Each layer has a focused responsibility:

```text
Model
  ↓
Domain state

Service
  ↓
Business logic

Storage
  ↓
Data management

UI
  ↓
User interaction

Utility
  ↓
Shared helpers

Thread
  ↓
Concurrent execution
```

---

## Separation of Concerns

The UI does not directly manipulate storage collections or implement the core toll-payment algorithm.

Instead:

```text
UI
 ↓
Service
 ↓
Store
```

This makes the application easier to maintain and test.

---

## Dependency Injection

Menus and services receive their required dependencies rather than creating separate copies of shared state.

This allows multiple components to operate on the same `InMemoryStore`.

---

## Centralized State

The application uses one shared `InMemoryStore` during normal execution.

This ensures that:

```text
OwnerService
VehicleService
WalletService
TagService
PlazaService
TollRateService
TollPaymentService
ReportService
```

all operate on consistent application state.

---

# Idempotency and Replay Protection

TagNex uses passage IDs to prevent duplicate financial processing.

The important rule is:

```text
Same valid passage
      ↓
Same financial result
      ↓
No second debit
```

This is important in real-world toll systems because communication retries can cause the same passage event to arrive more than once.

---

# Why No Hard Delete?

Owners, vehicles, wallets and transactions can be interconnected.

Hard deletion could break references required for historical transaction records.

For FASTags, TagNex instead supports a lifecycle:

```text
ACTIVE
  │
  │ Block / Deactivate
  ▼
BLOCKED
```

A blocked FASTag can be rejected by the toll-payment engine while historical transaction information remains available for reporting.

---

# Why Use `PaymentProcessor`?

The UI and threading components depend on the:

```java
PaymentProcessor
```

interface instead of directly depending on the implementation.

This demonstrates dependency inversion.

The implementation can be:

```text
PaymentProcessor
       │
       ▼
TollPaymentService
```

A future implementation could use a different payment mechanism without requiring major changes to the UI.

---

# Why Use Custom Runtime Exceptions?

Business validation failures are represented using custom runtime exceptions.

Examples:

```text
InsufficientBalanceException
InvalidInputException
RecordNotFoundException
TagInactiveException
```

This allows service methods to communicate domain failures clearly.

The UI can catch these exceptions and display an appropriate message to the user.

---

# Application Testing

A clean end-to-end test can follow this sequence.

## 1. Compile

```bash
rm -rf out
mkdir -p out

javac -d out $(find src -name "*.java")
```

---

## 2. Start Application

```bash
java -cp out app.TagNexApplication
```

---

## 3. Register Owner

Create an owner.

Example:

```text
Name: Aarav Sharma
```

---

## 4. Register Vehicle

Associate a vehicle:

```text
Registration: PB03AB1234
Category: CAR
```

---

## 5. Create Wallet

Create a wallet for the owner.

Example:

```text
Wallet ID: WAL-101
```

---

## 6. Recharge Wallet

Recharge:

```text
₹500.00
```

Expected balance:

```text
₹500.00
```

---

## 7. Issue FASTag

Link:

```text
Vehicle
   ↓
FASTag
   ↓
Wallet
```

The system validates that the vehicle and wallet belong to the same owner.

---

# Toll Infrastructure Testing

## 8. Create Plaza

Create a new toll plaza.

Example:

```text
Delhi Expressway
```

The system generates the plaza ID automatically.

---

## 9. Verify Automatic Lanes

The newly created plaza should automatically contain:

```text
Lane 1 → CAR   → ₹80.00
Lane 2 → TRUCK → ₹100.00
Lane 3 → BUS   → ₹100.00
```

No manual lane creation should be required for the standard configuration.

---

## 10. View Configuration

Verify:

```text
Plaza ID
Plaza Name
Lane ID
Vehicle Category
Toll Rate
```

Money should be displayed in rupees:

```text
₹80.00
₹100.00
```

rather than raw paise:

```text
8000
10000
```

---

# Toll Payment Testing

## 11. Make Toll Payment

Select:

```text
Make Toll Payment
```

Provide:

```text
Vehicle Category: CAR
Registration Number: PB03AB1234
```

The application generates the passage ID automatically.

Example:

```text
PASS-001
```

---

## 12. Verify Deduction

If the wallet initially contains:

```text
₹500.00
```

and the CAR toll is:

```text
₹80.00
```

then:

```text
₹500.00 - ₹80.00 = ₹420.00
```

The payment result should clearly show:

```text
Registration : PB03AB1234
Category     : CAR
Passage ID   : PASS-001
Amount       : ₹80.00
Old Balance  : ₹500.00
New Balance  : ₹420.00
Status       : SUCCESS
```

---

# 13. Verify Wallet History

The wallet history should contain the toll transaction with:

```text
Vehicle Registration
Vehicle Category
Amount Deducted
Remaining Balance
Status
Passage ID
Date / Time
```

---

# 14. Test Truck Payment

Use a registered truck.

The expected default rate is:

```text
₹100.00
```

---

# 15. Test Bus Payment

Use a registered bus.

The expected default rate is:

```text
₹100.00
```

---

# 16. Verify Reports

Check:

```text
System Summary
Plaza Collection
Category Collection
Wallet History
Toll History
Low Balance Wallets
```

All successful toll collections should agree with the corresponding transaction records.

---

# 17. Test Insufficient Balance

Create or use a wallet with:

```text
₹50.00
```

Attempt a:

```text
₹80.00
```

CAR toll.

Expected result:

```text
Payment Status : FAILED
Reason         : Insufficient balance
```

The wallet must remain:

```text
₹50.00
```

The failed payment must not be counted as successful toll revenue.

---

# 18. Test Duplicate Passage

Submit the same passage again where applicable.

Expected behaviour:

```text
No second debit
No duplicate successful financial transaction
Replay detected
Previous receipt returned
```

---

# 19. Test Concurrent Passages

Use the concurrent toll simulation to demonstrate multiple toll requests executing concurrently.

Verify:

```text
Independent passages
Shared wallet protection
No negative wallet balance
Correct transaction recording
Replay handling
```

---

# 20. Verify Report Consistency

The following should agree:

```text
Successful Toll Transactions
        =
System Summary Collection
        =
Plaza Collection Total
        =
Category Collection Total
```

Failed transactions should not be included in successful toll collection.

---

# Threading Demonstration

The concurrency architecture is:

```text
Main Thread
     │
     ├── TollTask
     │      └── Worker Thread 1
     │
     └── TollTask
            └── Worker Thread 2
```

Each worker processes a toll request using the shared payment processor.

The main thread uses:

```java
join()
```

to wait for worker completion before displaying final results.

---

# Academic Evaluation & Java Syllabus Mapping

| Syllabus Module | Java Feature | TagNex Implementation |
|---|---|---|
| Encapsulation | Private fields, getters/setters | Owner, Vehicle, Wallet, Tag, TollPlaza, TollLane |
| Inheritance | `extends` | Car, Bus, Truck extend Vehicle; TollTransaction and RechargeTransaction extend Transaction |
| Polymorphism | Dynamic dispatch | Vehicle category implementations |
| Abstraction | Abstract classes/interfaces | Vehicle, Transaction, PaymentProcessor |
| Collections | Map/List/Set implementations | InMemoryStore and reporting |
| Exception Handling | Custom exceptions and try/catch | Domain-specific exceptions |
| Multithreading | Runnable, Thread | TollTask and TollSimulation |
| Synchronization | `synchronized` | Wallet and shared store operations |
| Financial Arithmetic | BigDecimal + long | Money |
| Layered Architecture | Service/UI/Storage separation | Complete TagNex architecture |
| Dependency Injection | Constructor injection | Application service wiring |
| Idempotency | Passage indexing | TollPaymentService |
| Data Aggregation | Collection processing | ReportService |

---

# Technologies

| Technology | Usage |
|---|---|
| Java | Core application language |
| OOP | Domain modelling and architecture |
| Java Collections | In-memory data management |
| BigDecimal | Exact decimal-to-paise conversion |
| long | Internal financial representation |
| synchronized | Thread safety |
| Runnable | Worker abstraction |
| Thread | Concurrent toll processing |
| Scanner/InputReader | Console input |
| Git | Version control |

---

# How to Run

## Requirements

Install:

- JDK 17 or newer
- `java`
- `javac`
- Git

Verify:

```bash
java -version
javac -version
git --version
```

---

# Compile

From the TagNex project root:

```bash
rm -rf out
mkdir -p out

javac -d out $(find src -name "*.java")
```

This compiles all Java source files into:

```text
out/
```

---

# Run

```bash
java -cp out app.TagNexApplication
```

The console application then starts.

---

# Console Navigation

The application provides separate functional areas for:

```text
Registration
Wallet & FASTag
Toll Infrastructure
Toll Processing
Reports
```

The responsibilities are intentionally separated.

## Registration

Used for:

```text
Owner registration
Vehicle registration
```

## Wallet & FASTag

Used for:

```text
Wallet creation
Wallet recharge
FASTag issuance
FASTag status
```

## Toll Infrastructure

Used for:

```text
Plaza creation
Automatic lane creation
Toll configuration
Infrastructure viewing
```

## Toll Processing

Used for:

```text
Make Toll Payment
```

## Reports

Used for:

```text
System Summary
Plaza Collection
Category Collection
Wallet History
Toll History
Low Balance Wallets
```

Selecting:

```text
0
```

inside a submenu returns to the previous/main menu as supported by the current menu flow.

---

# Project Status

TagNex currently provides an in-memory ETC simulation covering:

- Owner registration
- Vehicle registration
- Vehicle polymorphism
- Wallet creation
- Wallet recharge
- FASTag issuance
- FASTag status management
- Toll plaza management
- Automatic toll lane creation
- Toll rate configuration
- Toll payment processing
- Automatic passage ID generation
- Rupee-based financial presentation
- Exact paise-based internal accounting
- Wallet balance deduction
- Failed payment handling
- Transaction recording
- Replay protection
- Toll history
- Wallet history
- Plaza collection reporting
- Category collection reporting
- System summaries
- Low-balance reporting
- Concurrent toll simulation
- Thread-safe shared financial state

---

# Important Current Toll Configuration

Every newly created plaza receives the standard configuration:

```text
CAR
₹80.00

TRUCK
₹100.00

BUS
₹100.00
```

Therefore:

```text
Create Plaza
     ↓
Plaza ID generated
     ↓
3 standard lanes created automatically
     ↓
Ready for toll processing
```

---

# Current Payment Example

Suppose:

```text
Wallet Balance = ₹500.00
Vehicle         = PB03AB1234
Category        = CAR
Toll Rate       = ₹80.00
```

After payment:

```text
Previous Balance = ₹500.00
Deduction        = ₹80.00
Remaining        = ₹420.00
Status           = SUCCESS
```

Passage ID is generated automatically.

Example:

```text
PASS-001
```

---

# Architectural Decisions

## 1. Why is there no manual Add Lane operation during Toll Processing?

Toll infrastructure configuration and payment processing are separate responsibilities.

A plaza is created under Toll Infrastructure, and the standard lanes are automatically created for it.

Toll Processing then uses the already configured infrastructure to process payments.

This prevents the payment workflow from becoming responsible for physical toll infrastructure configuration.

---

## 2. Why are money values stored as paise?

Because integer arithmetic avoids floating-point precision problems.

Internally:

```text
₹80.00 → 8000 paise
₹100.00 → 10000 paise
```

The user interface converts these values back to:

```text
₹80.00
₹100.00
```

---

## 3. Why is the passage ID generated automatically?

A passage ID represents an actual toll-passage event.

Generating it automatically prevents users from accidentally reusing identifiers and allows the payment engine to maintain replay protection.

---

## 4. Why is replay protection necessary?

A real toll system may receive duplicate messages because of communication retries.

Without replay protection:

```text
Same vehicle
Same passage
     ↓
₹80 deducted
     ↓
Duplicate request
     ↓
Another ₹80 deducted
```

With replay protection:

```text
Same passage ID
     ↓
Already processed
     ↓
Previous result returned
     ↓
No second deduction
```

---

## 5. Why is synchronization necessary?

Multiple toll lanes can process payments at the same time.

If two requests use the same wallet, both operations must see a consistent balance.

Synchronization prevents race-condition overdrafts.

---

## 6. Why use `PaymentProcessor`?

The interface separates the payment contract from its implementation.

```text
PaymentProcessor
       │
       ▼
TollPaymentService
```

This follows dependency inversion and makes the payment engine easier to replace or test.

---

## 7. Why use custom exceptions?

Custom exceptions communicate domain failures clearly.

Examples:

```text
InsufficientBalanceException
InvalidInputException
RecordNotFoundException
TagInactiveException
```

This is clearer than using generic exceptions for every business rule violation.

---

## 8. Why use defensive copies?

The central store should not expose its internal collections directly.

Returning snapshots prevents external code from accidentally modifying the store's internal state.

This improves encapsulation and makes concurrent access safer.

---

# Team Ownership & Module Segregation

TagNex is developed as a modular four-person team project with separation of responsibilities.

| Team Member | Primary Responsibility | Key Files |
|---|---|---|
| **Lovish** | Registration, Vehicle Polymorphism & Application Orchestration | `Owner`, `Vehicle`, `Car`, `Bus`, `Truck`, `OwnerService`, `VehicleService`, `IdGenerator`, `RegistrationMenu`, `TagNexApplication` |
| **Aarzoo** | Wallets, FASTags, Money Accounting & Concurrency | `Wallet`, `Tag`, `TagStatus`, `Money`, `WalletService`, `TagService`, `RechargeTransaction`, Exceptions, Thread classes |
| **Khwaish** | Toll Rates, Payment Engine & Idempotency | `TollRate`, `TollRequest`, `TollReceipt`, `TollTransaction`, `TollRateService`, `TollPaymentService`, `PaymentProcessor`, `TollMenu` |
| **Piyush** | Infrastructure, Storage, Input & Analytics Reporting | `TollPlaza`, `TollLane`, `Transaction`, `TransactionStatus`, `PlazaService`, `ReportService`, `InMemoryStore`, `InputReader`, `DemoData`, `ReportMenu` |

---

# Module 1 — Registration & Application Orchestration

This module manages:

- Owner onboarding
- Vehicle registration
- Vehicle polymorphism
- Application startup
- Top-level coordination

Core concepts:

```text
Inheritance
Polymorphism
Encapsulation
Dependency Injection
```

---

# Module 2 — Wallets, FASTags & Concurrency

This module manages:

- Wallet lifecycle
- Financial accounting
- FASTag lifecycle
- Money representation
- Concurrent wallet operations

Core concepts:

```text
synchronized
long
BigDecimal
Runtime Exceptions
Runnable
Thread
join()
```

---

# Module 3 — Toll Rates & Payment Processing

This module manages:

- Toll rates
- Toll requests
- Toll receipts
- Toll transactions
- Payment processing
- Replay protection

Core concepts:

```text
Interface
Dependency Inversion
Idempotency
Financial Transaction Processing
```

---

# Module 4 — Infrastructure, Storage & Reporting

This module manages:

- Toll plazas
- Toll lanes
- Shared storage
- Input handling
- Reporting
- Collection aggregation

Core concepts:

```text
Collections
Defensive Copying
Aggregation
Filtering
In-Memory Storage
```

---

# Project Goal

The goal of TagNex is to demonstrate how a real-world Electronic Toll Collection system can be modelled using standard Java programming concepts.

The project combines:

```text
Object-Oriented Design
        +
Inheritance & Polymorphism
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
Replay Protection
        +
Reporting
```

into a single working console application.

TagNex therefore serves as both an ETC simulation and a practical demonstration of designing a modular Java application around shared domain models, services, storage, financial processing, and concurrent operations.

---

# Future Extensions

Potential future improvements include:

- MySQL/JDBC persistence
- DAO-based database architecture
- CSV transaction export
- File-based audit logs
- Java Stream API analytics
- Lambda-based filtering
- REST API integration
- Web frontend
- Desktop frontend
- External FASTag/payment gateway integration
- Persistent transaction history
- Authentication and role-based access
- Real-time toll-lane monitoring

The existing layered architecture provides a foundation for adding these capabilities without fundamentally changing the separation between the domain model, service layer, storage layer, and UI.