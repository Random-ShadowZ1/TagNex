# TagNex

TagNex is a Java console application that simulates electronic toll collection. The project follows a vehicle from registration to a toll crossing. An operator registers the owner and vehicle, creates and recharges a prepaid wallet, and links a simulated tag. At a toll plaza, TagNex identifies the vehicle from its tag, looks up the rate for its category, attempts to debit the wallet, and records the outcome.

The project is built in plain Java to demonstrate how object-oriented design, collections, exception handling, and basic multithreading work together. The planned evaluation version runs in the terminal, keeps records in memory, and uses simulated tags and payments.

## Current milestone

The repository currently includes owner and vehicle registration. You can:

- Register an owner by name and see the assigned ID immediately, such as `OWN-1`.
- List registered owners with their IDs and find an owner by ID.
- Register a car, bus, or truck against an existing owner ID.
- List registered vehicles with their category and owner ID.
- Get feedback for unknown owners, duplicate or invalid registration numbers, and unsupported vehicle categories.
- See a message when the owner list is empty.
- Get feedback for blank names and invalid menu choices.

Owner and vehicle records are stored in memory and reset when the application closes. The next step is to add owner contact details, vehicle lookup, and filters by owner and vehicle category.

## Planned features

| Module | Planned functionality |
|---|---|
| Owner and vehicle registration | Validate contact details, add partial owner search, look up vehicles by registration number, and filter vehicles by owner or category. |
| Wallets and tags | Create and recharge wallets, track balances in whole paise, link one tag per vehicle, and allow tags to be blocked or reactivated. The vehicle and its linked wallet must belong to the same owner. |
| Toll plazas, lanes, and rates | Configure plazas and lanes, verify that a lane belongs to its plaza, and set toll rates by plaza and vehicle category. |
| Toll payments and receipts | Validate the tag and passage details, calculate the toll, and record the outcome. Insufficient funds should leave the balance unchanged. Repeating the same passage ID with the same details should return the original result without charging twice. |
| Reports and history | Show wallet history, low-balance wallets, filtered toll history, and successful toll collections by plaza and vehicle category. |
| Concurrent passage simulation | Use two Java threads to demonstrate separate crossings and repeated submissions of the same passage. |

## Team responsibilities

| Member | Planned ownership |
|---|---|
| **Lovish** | Owner and vehicle models, owner registration and search, vehicle registration and filtering, ID generation, and the registration menu. |
| **Member 2** | Wallets, recharges, tag issuance and status, wallet and tag services, money handling, and the wallet/tag menu. |
| **Member 3** | Toll rate selection, passage processing, receipts, duplicate-charge prevention, threading simulations, and the toll operations menu. |
| **Member 4** | Plaza and lane management, shared in-memory storage, the base transaction model, reports, shared console input, demo data, and integration of the four menus. |

The toll operations menu will call the shared plaza service for plaza and lane configuration. The main application will connect all four modules for the full demo.

## How to run

Use JDK 17 or later.

### Option 1: Terminal (Recommended for any editor / CLI)

From the project root directory (`TagNex Main`), compile and run:

```powershell
# Compile to bin directory
javac -d bin -sourcepath src src/app/TagNexApplication.java

# Run the application
java -cp bin app.TagNexApplication
```

### Option 2: VS Code (F5 / Run button)

1. Open `src/app/TagNexApplication.java`.
2. Click the **Run** button above the `main` method, or press `F5` to start debugging.
3. If you use the **Code Runner** extension, add the following to your `.vscode/settings.json` so that package imports and interactive terminal inputs work seamlessly without path issues:
   ```json
   {
     "code-runner.runInTerminal": true,
     "code-runner.executorMap": {
       "java": "cd \"$workspaceRoot\"; javac -d bin -sourcepath src src/app/TagNexApplication.java; java -cp bin app.TagNexApplication"
     }
   }
   ```

| Option | Action |
|---|---|
| `1` | Add an owner and receive an owner ID. |
| `2` | List owners. |
| `3` | Find an owner by ID. |
| `4` | Register a vehicle using an owner ID, registration number, and category. |
| `5` | List vehicles. |
| `0` | Exit. |

## Current source layout

| File | Responsibility |
|---|---|
| `src/app/TagNexApplication.java` | Starts the application, displays the menu, and reads terminal input. |
| `src/model/Owner.java` | Represents a registered owner. |
| `src/model/Vehicle.java` | Defines the registration number, owner ID, and category shared by all vehicle types. |
| `src/model/Car.java`, `Bus.java`, and `Truck.java` | Supply the category for each vehicle type. |
| `src/service/OwnerService.java` | Creates, stores, and lists owners during the session. |
| `src/service/VehicleService.java` | Validates, stores, and lists vehicles during the session. |
