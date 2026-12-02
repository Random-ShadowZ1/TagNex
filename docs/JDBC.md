# JDBC guide for TagNex

Follow [the setup steps](../README.md#phase-2--mysql-and-jdbc) on each laptop. Run [schema.sql](../database/schema.sql) in Workbench before the connection test. Rerunning the script keeps data but cannot migrate an old table definition. For Java properties, escape a literal backslash as `\\`. Use a local database account with access to TagNex.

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

## Shared rules for the migration

- **Aarzoo** owns wallets and tags. Verify owner and vehicle ownership. Use long paise. Give every worker a fresh connection.
- **Khwaish** owns rates and transactions. Recharges and tolls share `transactions`. For a payment or recharge, turn off auto-commit, lock the wallet with `SELECT ... FOR UPDATE`, then update the balance and write history on the same connection. Commit both changes together. Roll back on exceptions.
- Each new toll passage gets one UUID. Reuse it on retries. After a duplicate, roll back and compare tag, plaza and lane before returning the original result. Recharge rows leave passage, tag, plaza and lane null.
- **Piyush** owns plazas, lanes and report queries. Only successful tolls contribute to revenue. Failed tolls keep the attempted fee and deduct zero. Use inclusive start and exclusive end timestamps for date filters.
- **Lovish** owns the schema, connection, accounts, access checks and registration. Keep the dashboard numbers stable. Admin has menus 1–6. Operator has 1, 2 and 4. Check restricted choices even when hidden.

Before merging, run the connection check on another laptop and restart the app to verify saved records. Each module switches to JDBC as its DAO is integrated.
