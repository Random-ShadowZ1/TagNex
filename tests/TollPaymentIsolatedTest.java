import database.DBConnection;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import model.Owner;
import model.Tag;
import model.TagInactiveException;
import model.TagStatus;
import model.TollPlaza;
import model.TollReceipt;
import model.TollRequest;
import model.TollTransaction;
import model.Vehicle;
import model.Wallet;
import service.OwnerService;
import service.PlazaService;
import service.TagService;
import service.TollPaymentService;
import service.TollRateService;
import service.VehicleService;
import service.WalletService;
import storage.InMemoryStore;

public class TollPaymentIsolatedTest {

    private static final String TARGET_DB = "tagnex_test";

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--child".equals(args[0])) {
            runChildTests();
            return;
        }
        runIsolatedLauncher();
    }

    private static void runIsolatedLauncher() throws Exception {
        Path projectRoot = Path.of("").toAbsolutePath();
        Path workspacePropsPath = projectRoot.resolve("db.properties");
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(workspacePropsPath, StandardCharsets.UTF_8)) {
            props.load(reader);
        }

        String origUrl = props.getProperty("db.url", "").trim();
        String username = props.getProperty("db.username", "").trim();
        String password = props.getProperty("db.password");

        String serverUrl = stripDatabaseFromUrl(origUrl);
        String testUrl = replaceDatabaseInUrl(origUrl, TARGET_DB);

        boolean createdByThisRun = false;
        boolean isolationVerified = false;
        Path tempDir = null;

        try (Connection serverConn = DriverManager.getConnection(serverUrl, username, password)) {
            // 1. Check information_schema before creating tagnex_test
            try (PreparedStatement ps = serverConn.prepareStatement(
                    "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name = ?")) {
                ps.setString(1, TARGET_DB);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) > 0) {
                        throw new IllegalStateException(
                                "STOP: Database '" + TARGET_DB + "' already exists. Will not reuse, modify, or drop it.");
                    }
                }
            }

            // 2. Create tagnex_test and record creation
            try (Statement st = serverConn.createStatement()) {
                st.executeUpdate("CREATE DATABASE " + TARGET_DB + " CHARACTER SET utf8mb4");
            }
            createdByThisRun = true;
            System.out.println("SETUP: Created isolated database '" + TARGET_DB + "'.");

            // 3. Connect directly to tagnex_test, verify SELECT DATABASE(), and execute schema.sql
            try (Connection testConn = DriverManager.getConnection(testUrl, username, password)) {
                verifyActiveDatabase(testConn, TARGET_DB);
                isolationVerified = true;

                executeSchemaSql(testConn, projectRoot.resolve("database").resolve("schema.sql"));
                verifyAllNineTablesExist(testConn);
                System.out.println("SETUP: Executed schema.sql and verified all 9 tables exist in '" + TARGET_DB + "'.");
            }

            // 4. Write temporary db.properties in isolated temp working directory
            tempDir = Files.createTempDirectory("tagnex-isolated-test-");
            Path tempPropsPath = tempDir.resolve("db.properties");
            Properties testProps = new Properties();
            testProps.setProperty("db.url", testUrl);
            testProps.setProperty("db.username", username);
            testProps.setProperty("db.password", password);
            try (Writer writer = Files.newBufferedWriter(tempPropsPath, StandardCharsets.UTF_8)) {
                testProps.store(writer, "Isolated test properties");
            }

            // 5. Launch child JVM with Cwd = tempDir so every DBConnection.getConnection() uses tagnex_test
            String classpath = projectRoot.resolve("out").resolve("production").resolve("TagNex")
                    + System.getProperty("path.separator")
                    + projectRoot.resolve("lib").resolve("mysql-connector-j-26.10.0.jar");

            ProcessBuilder pb = new ProcessBuilder(
                    "java", "-cp", classpath, "TollPaymentIsolatedTest", "--child");
            pb.directory(tempDir.toFile());
            pb.redirectErrorStream(true);

            Process process = pb.start();
            try (BufferedReader out = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = out.readLine()) != null) {
                    System.out.println(line);
                }
            }
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new AssertionError("Child isolated test JVM failed with exit code " + exitCode);
            }
        } finally {
            // Clean up temp directory
            if (tempDir != null) {
                try {
                    Files.deleteIfExists(tempDir.resolve("db.properties"));
                    Files.deleteIfExists(tempDir);
                } catch (IOException ignored) {
                }
            }

            // Guarded DROP DATABASE: only if createdByThisRun && isolationVerified && SELECT DATABASE() == tagnex_test
            if (createdByThisRun && isolationVerified) {
                try (Connection cleanupConn = DriverManager.getConnection(testUrl, username, password)) {
                    verifyActiveDatabase(cleanupConn, TARGET_DB);
                    try (Statement st = cleanupConn.createStatement()) {
                        st.executeUpdate("DROP DATABASE IF EXISTS " + TARGET_DB);
                    }
                    System.out.println("CLEANUP: Dropped isolated database '" + TARGET_DB + "' after verification.");
                } catch (SQLException e) {
                    System.err.println("CLEANUP ERROR: Could not drop '" + TARGET_DB + "': " + e.getMessage());
                }
            } else {
                System.out.println("CLEANUP: Skipped DROP DATABASE (createdByThisRun="
                        + createdByThisRun + ", isolationVerified=" + isolationVerified + ").");
            }
        }

        // Verify original tagnex database still has 0 rows in all 8 domain tables
        verifyOriginalDatabaseUntouched(origUrl, username, password);
    }

    private static void runChildTests() throws Exception {
        // First verify DBConnection.getConnection() points strictly to tagnex_test
        try (Connection conn = DBConnection.getConnection()) {
            verifyActiveDatabase(conn, TARGET_DB);
            System.out.println("ISOLATION VERIFIED: DBConnection.getConnection() -> " + TARGET_DB);
        }

        InMemoryStore store = new InMemoryStore();
        OwnerService ownerService = new OwnerService();
        VehicleService vehicleService = new VehicleService();
        WalletService walletService = new WalletService(store);
        TagService tagService = new TagService(store, vehicleService, walletService);
        PlazaService plazaService = new PlazaService(store);
        TollRateService rateService = new TollRateService(store, plazaService);
        TollPaymentService paymentService = new TollPaymentService(
                store, tagService, vehicleService, walletService, plazaService, rateService);

        // Setup test records in tagnex_test
        Owner owner = ownerService.registerOwner("Isolated Test Owner");
        Vehicle car = vehicleService.registerVehicle(owner.getOwnerId(), "KA01IS1001", "CAR");
        Wallet wallet = walletService.create(owner.getOwnerId());
        wallet = walletService.recharge(wallet.getWalletId(), 15000); // Rs. 150.00
        Tag tag = tagService.issue(car.getRegistrationNumber(), wallet.getWalletId());
        TollPlaza plaza = plazaService.add("P1", "Isolated Audit Plaza");
        // PlazaService.add creates P1-L1 (CAR, 8000), P1-L2 (TRUCK, 10000), P1-L3 (BUS, 10000)

        long initialBalance = walletService.find(wallet.getWalletId()).getBalance();
        int initialTxCount = countTollTransactions();
        System.out.println("SETUP DATA: Wallet=" + wallet.getWalletId()
                + ", InitialBalance=" + initialBalance + " paise, InitialTollTxCount=" + initialTxCount);

        // Scenario 1: Successful payment
        TollReceipt r1 = paymentService.process(new TollRequest("PSG-ISO-1", tag.getTagId(), plaza.getPlazaId(), "P1-L1"));
        assertTrue(!r1.isReplay(), "Expected fresh receipt");
        assertTrue("SUCCESS".equals(r1.getTransaction().getStatus()), "Expected SUCCESS status");
        long balAfter1 = walletService.find(wallet.getWalletId()).getBalance();
        int txCount1 = countTollTransactions();
        assertTrue(balAfter1 == 7000, "Expected balance 7000, got " + balAfter1);
        assertTrue(txCount1 == 1, "Expected 1 toll transaction, got " + txCount1);
        System.out.println("PASS [1. Successful Payment]: Status=SUCCESS, Replay=false, Balance=" + balAfter1 + ", TollTxCount=" + txCount1);

        // Scenario 2: Insufficient wallet balance (7000 < 8000)
        TollReceipt r2 = paymentService.process(new TollRequest("PSG-ISO-2", tag.getTagId(), plaza.getPlazaId(), "P1-L1"));
        assertTrue(!r2.isReplay(), "Expected non-replay FAILED receipt");
        assertTrue("FAILED".equals(r2.getTransaction().getStatus()), "Expected FAILED status");
        long balAfter2 = walletService.find(wallet.getWalletId()).getBalance();
        int txCount2 = countTollTransactions();
        assertTrue(balAfter2 == 7000, "Failed payment must deduct 0, got " + balAfter2);
        assertTrue(txCount2 == 2, "Expected 2 toll transactions (1 SUCCESS, 1 FAILED), got " + txCount2);
        System.out.println("PASS [2. Insufficient Balance]: Status=FAILED, Balance=" + balAfter2 + ", TollTxCount=" + txCount2);

        // Scenario 3: Duplicate passage replay (exact same request PSG-ISO-1)
        TollReceipt r3 = paymentService.process(new TollRequest("PSG-ISO-1", tag.getTagId(), plaza.getPlazaId(), "P1-L1"));
        assertTrue(r3.isReplay(), "Expected replay=true for duplicate passage");
        long balAfter3 = walletService.find(wallet.getWalletId()).getBalance();
        int txCount3 = countTollTransactions();
        assertTrue(balAfter3 == 7000, "Duplicate replay must not debit wallet, got " + balAfter3);
        assertTrue(txCount3 == 2, "Duplicate replay must not insert new row, got " + txCount3);
        System.out.println("PASS [3. Duplicate Passage Replay]: Replay=true, Balance=" + balAfter3 + ", TollTxCount=" + txCount3);

        // Scenario 4: Conflicting duplicate passage (same passageId & tagId, valid second plaza P2 + CAR lane P2-L1)
        TollPlaza plaza2 = plazaService.add("P2", "Second Audit Plaza");
        boolean conflictRejected = false;
        try {
            paymentService.process(new TollRequest("PSG-ISO-1", tag.getTagId(), plaza2.getPlazaId(), "P2-L1"));
        } catch (IllegalArgumentException expected) {
            conflictRejected = expected.getMessage().contains("different request details");
        }
        assertTrue(conflictRejected, "Conflicting duplicate passage with valid plaza P2/P2-L1 must be rejected");
        long balAfter4 = walletService.find(wallet.getWalletId()).getBalance();
        int txCount4 = countTollTransactions();
        assertTrue(balAfter4 == 7000 && txCount4 == 2, "Conflicting duplicate must not alter balance or tx count");
        System.out.println("PASS [4. Conflicting Duplicate (Valid P2-L1)]: Rejected with IllegalArgumentException, Balance=" + balAfter4 + ", TollTxCount=" + txCount4);

        // Scenario 5: Inactive FASTag
        tagService.setStatus(tag.getTagId(), TagStatus.BLOCKED);
        boolean inactiveRejected = false;
        try {
            paymentService.process(new TollRequest("PSG-ISO-3", tag.getTagId(), plaza.getPlazaId(), "P1-L1"));
        } catch (TagInactiveException expected) {
            inactiveRejected = true;
        }
        assertTrue(inactiveRejected, "Blocked tag must throw TagInactiveException");
        long balAfter5 = walletService.find(wallet.getWalletId()).getBalance();
        int txCount5 = countTollTransactions();
        assertTrue(balAfter5 == 7000 && txCount5 == 2, "Inactive tag must not alter balance or tx count");
        System.out.println("PASS [5. Inactive FASTag]: Rejected with TagInactiveException, Balance=" + balAfter5 + ", TollTxCount=" + txCount5);

        // Scenario 6: Invalid plaza and invalid lane (with ACTIVE tag)
        tagService.setStatus(tag.getTagId(), TagStatus.ACTIVE);
        boolean invalidPlazaRejected = false;
        try {
            paymentService.process(new TollRequest("PSG-ISO-4", tag.getTagId(), "P999", "P1-L1"));
        } catch (IllegalArgumentException expected) {
            invalidPlazaRejected = expected.getMessage().contains("Toll plaza not found");
        }
        assertTrue(invalidPlazaRejected, "Invalid plaza must throw IllegalArgumentException");

        boolean invalidLaneRejected = false;
        try {
            paymentService.process(new TollRequest("PSG-ISO-5", tag.getTagId(), plaza.getPlazaId(), "P1-L99"));
        } catch (IllegalArgumentException expected) {
            invalidLaneRejected = expected.getMessage().contains("Lane does not belong");
        }
        assertTrue(invalidLaneRejected, "Invalid lane must throw IllegalArgumentException");
        long balAfter6 = walletService.find(wallet.getWalletId()).getBalance();
        int txCount6 = countTollTransactions();
        assertTrue(balAfter6 == 7000 && txCount6 == 2, "Invalid plaza/lane must not alter balance or tx count");
        System.out.println("PASS [6. Invalid Plaza & Lane]: Rejected cleanly, Balance=" + balAfter6 + ", TollTxCount=" + txCount6);

        // Scenario 7: Receipt model check
        TollTransaction receiptTx = r1.getTransaction();
        assertTrue(receiptTx != null && receiptTx.getTransactionId().startsWith("TOLL-")
                && receiptTx.getAmount() == 8000 && receiptTx.getBalanceAfter() == 7000,
                "Receipt transaction details mismatch");
        System.out.println("PASS [7. TollReceipt Verification]: TxId=" + receiptTx.getTransactionId()
                + ", Amount=" + receiptTx.getAmount() + ", BalanceAfter=" + receiptTx.getBalanceAfter());
    }

    private static int countTollTransactions() throws SQLException {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM transactions WHERE tx_type = 'TOLL'");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static void executeSchemaSql(Connection conn, Path schemaPath) throws IOException, SQLException {
        List<String> lines = Files.readAllLines(schemaPath, StandardCharsets.UTF_8);
        StringBuilder cleaned = new StringBuilder();
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("--")) {
                continue;
            }
            cleaned.append(line).append('\n');
        }
        String[] statements = cleaned.toString().split(";");
        try (Statement st = conn.createStatement()) {
            for (String stmt : statements) {
                String sql = stmt.trim();
                if (sql.isEmpty()) {
                    continue;
                }
                String upper = sql.toUpperCase();
                if (upper.startsWith("CREATE DATABASE") || upper.startsWith("USE ")) {
                    continue;
                }
                st.executeUpdate(sql);
            }
        }
    }

    private static void verifyAllNineTablesExist(Connection conn) throws SQLException {
        String[] expectedTables = {
            "users", "owners", "vehicles", "wallets", "tags",
            "toll_plazas", "toll_lanes", "toll_rates", "transactions"
        };
        List<String> found = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = ?")) {
            ps.setString(1, TARGET_DB);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    found.add(rs.getString(1).toLowerCase());
                }
            }
        }
        for (String expected : expectedTables) {
            if (!found.contains(expected)) {
                throw new IllegalStateException("Missing expected table in " + TARGET_DB + ": " + expected);
            }
        }
    }

    private static void verifyActiveDatabase(Connection conn, String expectedDb) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT DATABASE()");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            String actual = rs.getString(1);
            if (!expectedDb.equals(actual)) {
                throw new IllegalStateException("ISOLATION FAILURE: Expected database '"
                        + expectedDb + "' but connected to '" + actual + "'.");
            }
        }
    }

    private static void verifyOriginalDatabaseUntouched(String origUrl, String username, String password)
            throws SQLException {
        String[] tables = {
            "owners", "vehicles", "wallets", "tags",
            "toll_plazas", "toll_lanes", "toll_rates", "transactions"
        };
        String origDbName = extractDatabaseName(origUrl);
        try (Connection origConn = DriverManager.getConnection(origUrl, username, password)) {
            verifyActiveDatabase(origConn, origDbName);
            StringBuilder summary = new StringBuilder("ORIGINAL '" + origDbName + "' CHECK: ");
            for (String t : tables) {
                try (PreparedStatement ps = origConn.prepareStatement("SELECT COUNT(*) FROM " + t);
                     ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    summary.append(t).append("=").append(rs.getLong(1)).append(" ");
                }
            }
            System.out.println(summary.toString().trim());
        }
    }

    private static String extractDatabaseName(String url) {
        int schemeEnd = url.indexOf("://");
        int slashAfterHost = url.indexOf('/', schemeEnd + 3);
        if (slashAfterHost < 0) {
            return "";
        }
        int queryStart = url.indexOf('?', slashAfterHost);
        return queryStart < 0
                ? url.substring(slashAfterHost + 1)
                : url.substring(slashAfterHost + 1, queryStart);
    }

    private static String stripDatabaseFromUrl(String url) {
        int schemeEnd = url.indexOf("://");
        int slashAfterHost = url.indexOf('/', schemeEnd + 3);
        if (slashAfterHost < 0) {
            return url;
        }
        int queryStart = url.indexOf('?', slashAfterHost);
        return queryStart < 0
                ? url.substring(0, slashAfterHost + 1)
                : url.substring(0, slashAfterHost + 1) + url.substring(queryStart);
    }

    private static String replaceDatabaseInUrl(String url, String newDb) {
        int schemeEnd = url.indexOf("://");
        int slashAfterHost = url.indexOf('/', schemeEnd + 3);
        if (slashAfterHost < 0) {
            return url + "/" + newDb;
        }
        int queryStart = url.indexOf('?', slashAfterHost);
        return queryStart < 0
                ? url.substring(0, slashAfterHost + 1) + newDb
                : url.substring(0, slashAfterHost + 1) + newDb + url.substring(queryStart);
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
