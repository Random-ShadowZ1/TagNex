# JDBC guide for TagNex

Follow [the setup steps](../README.md#getting-started) on each laptop. Run [schema.sql](../database/schema.sql) in Workbench before the connection test. Use `tagnex_phase2` in `db.properties`. The earlier `tagnex` database stays separate. Re-running the script keeps Phase 2 data. For Java properties, escape a literal backslash as `\\`. Use a local database account with access to TagNex.

## Local demo accounts

Run `.\run.cmd` and choose **3** once per database. Log in with **1** and open **8 → 1** to add operators. Use **7** to log out and **2** to sign in as an operator. Use dummy passwords only. The local demo stores app passwords as plain text. Keep MySQL credentials in the ignored `db.properties` file.

## From the terminal to MySQL

1. Windows runs [run.cmd](../run.cmd). The batch script compiles the app with `javac` and starts [TagNexApplication.main](../src/app/TagNexApplication.java) with `java`.
2. [PlazaService](../src/service/PlazaService.java) loads saved plazas, lanes and rates before the login screen. If startup fails, check MySQL and the URL first.
3. [LoginMenu](../src/UI/LoginMenu.java) takes input. [AuthService](../src/service/AuthService.java) opens a JDBC connection. [UserDAO](../src/dao/UserDAO.java) checks the selected role and credentials. The dashboard uses [Role](../src/model/Role.java) to decide which menus can open.
4. Try **1 → 1**. [RegistrationMenu](../src/UI/RegistrationMenu.java) reads a name, [OwnerService](../src/service/OwnerService.java) validates it and [OwnerDAO](../src/dao/OwnerDAO.java) inserts it. MySQL generates the number shown as `OWN-1`, for example.

## When does the data save?

| Action | When another connection can see it |
| --- | --- |
| Register an account, owner or vehicle, create a wallet or issue a tag | JDBC auto-commit saves each successful insert. |
| Recharge a wallet or pay a toll | The service commits the balance and history together. An insufficient balance records a failed toll without deducting money. |
| Add a plaza or import CSV rates | The service commits all related rows together. A database error rolls the operation back. |
| Export a receipt | Java writes a text file under `receipts/`. Exporting again does not charge the vehicle. |

Leave TagNex open. Run these queries in a separate Workbench connection with auto-commit on. Register an owner or recharge a wallet, then run the queries again. The result grid shows the rows as of the last query. No logout or exit is needed.

```sql
USE tagnex_phase2;
SELECT user_id, username, role FROM users;
SELECT owner_id, name FROM owners ORDER BY owner_id DESC;
SELECT wallet_id, balance_paise FROM wallets;
SELECT transaction_id, tx_type, amount_paise, status FROM transactions ORDER BY transaction_id DESC;
```

## One operation per connection

[OwnerDAO](../src/dao/OwnerDAO.java) shows the pattern. A service owns the connection. A DAO closes the statements and results it creates.

```java
try (Connection connection = DBConnection.getConnection()) {
    OwnerDAO owners = new OwnerDAO();
    Owner owner = owners.findById(connection, "OWN-12");
    // A missing owner returns null. Database errors throw SQLException.
}
```

Bind input with `PreparedStatement`. Call `executeQuery()` for reads and check the row count from `executeUpdate()` for writes. Read generated IDs with `getGeneratedKeys()`. Store numeric IDs and format them for display in Java, for example `OWN-12`, `WAL-101`, `TAG-101`, `P1` and `TXN-101`. Use `OwnerDAO.databaseId("OWN-12")` to get 12. Invalid IDs give 0. Vehicle registration is the vehicle key. A lane such as `P1-L1` belongs to a plaza.

## Shared rules

- **Aarzoo** owns wallets and tags. Verify owner and vehicle ownership. Use long paise. Give every worker a fresh connection.
- **Khwaish** owns rates and transactions. Recharges and tolls share `transactions`. For a payment or recharge, turn off auto-commit, lock the wallet with `SELECT ... FOR UPDATE`, then update the balance and write history on the same connection. Commit both changes together. Roll back on exceptions.
- Each new toll passage gets one UUID. Reuse it on retries. After a duplicate, roll back and compare tag, plaza and lane before returning the original result. Recharge rows leave passage, tag, plaza and lane null.
- **Piyush** owns plazas, lanes and report queries. Only successful tolls contribute to revenue. Failed tolls keep the attempted fee and deduct zero. Use inclusive start and exclusive end timestamps for date filters.
- **Lovish** owns the schema, connection, accounts, access checks and registration. Keep the dashboard numbers stable. Admin has menus 1–6 and 8. Operator has 1, 2 and 4. Check restricted choices even when hidden.

Before merging, run the connection check on another laptop and restart the app to verify saved records. Test menu 8 with an admin and verify that an operator cannot open it.
