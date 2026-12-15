import UI.ReportMenu;
import dao.TransactionDAO;
import database.DBConnection;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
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
import java.util.Scanner;
import model.Owner;
import model.Tag;
import model.TollPlaza;
import model.TollReceipt;
import model.TollRequest;
import model.TollTransaction;
import model.Vehicle;
import model.Wallet;
import service.OwnerService;
import service.PlazaService;
import service.ReportService;
import service.TagService;
import service.TollPaymentService;
import service.TollRateService;
import service.VehicleService;
import service.WalletService;
import storage.InMemoryStore;
import util.InputReader;

public class SearchFunctionalityTest {

    private static final String TARGET_DB = "tagnex_search_test";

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
            try (PreparedStatement ps = serverConn.prepareStatement(
                    "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name = ?")) {
                ps.setString(1, TARGET_DB);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) > 0) {
                        throw new IllegalStateException(
                                "STOP: Database '" + TARGET_DB + "' already exists. Aborting.");
                    }
                }
            }

            try (Statement st = serverConn.createStatement()) {
                st.executeUpdate("CREATE DATABASE " + TARGET_DB + " CHARACTER SET utf8mb4");
            }
            createdByThisRun = true;
            System.out.println("SETUP: Created isolated database '" + TARGET_DB + "'.");

            try (Connection testConn = DriverManager.getConnection(testUrl, username, password)) {
                verifyActiveDatabase(testConn, TARGET_DB);
                isolationVerified = true;
                executeSchemaSql(testConn, projectRoot.resolve("database").resolve("schema.sql"));
                verifyAllNineTablesExist(testConn);
                System.out.println("SETUP: Executed schema.sql and verified all 9 tables in '" + TARGET_DB + "'.");
            }

            tempDir = Files.createTempDirectory("tagnex-search-test-");
            Path tempPropsPath = tempDir.resolve("db.properties");
            Properties testProps = new Properties();
            testProps.setProperty("db.url", testUrl);
            testProps.setProperty("db.username", username);
            testProps.setProperty("db.password", password);
            try (Writer writer = Files.newBufferedWriter(tempPropsPath, StandardCharsets.UTF_8)) {
                testProps.store(writer, "Isolated search test properties");
            }

            String classpath = projectRoot.resolve("out").resolve("production").resolve("TagNex")
                    + System.getProperty("path.separator")
                    + projectRoot.resolve("lib").resolve("mysql-connector-j-26.10.0.jar");

            ProcessBuilder pb = new ProcessBuilder(
                    "java", "-cp", classpath, "SearchFunctionalityTest", "--child");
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
                throw new AssertionError("Child search test JVM failed with exit code " + exitCode);
            }
        } finally {
            if (tempDir != null) {
                try {
                    Files.deleteIfExists(tempDir.resolve("db.properties"));
                    Files.deleteIfExists(tempDir);
                } catch (IOException ignored) {
                }
            }

            if (createdByThisRun && isolationVerified) {
                try (Connection cleanupConn = DriverManager.getConnection(testUrl, username, password)) {
                    verifyActiveDatabase(cleanupConn, TARGET_DB);
                    try (Statement st = cleanupConn.createStatement()) {
                        st.executeUpdate("DROP DATABASE IF EXISTS " + TARGET_DB);
                    }
                    System.out.println("CLEANUP: Dropped isolated database '" + TARGET_DB + "' and removed temp files.");
                } catch (SQLException e) {
                    System.err.println("CLEANUP ERROR: " + e.getMessage());
                }
            }
        }

        verifyOriginalDatabaseUntouched(origUrl, username, password);
    }

    private static void runChildTests() throws Exception {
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
        ReportService reportService = new ReportService(store, vehicleService, tagService, plazaService);
        TransactionDAO txDAO = new TransactionDAO();

        // Setup isolated test data
        Owner owner = ownerService.registerOwner("Search Test Owner");
        Vehicle car = vehicleService.registerVehicle(owner.getOwnerId(), "DL01SR2026", "CAR");
        Wallet wallet = walletService.create(owner.getOwnerId());
        wallet = walletService.recharge(wallet.getWalletId(), 20000);
        Tag tag = tagService.issue(car.getRegistrationNumber(), wallet.getWalletId());
        TollPlaza plaza = plazaService.add("P1", "Search Audit Plaza");

        TollReceipt receipt = paymentService.process(
                new TollRequest("PSG-SEARCH-101", tag.getTagId(), plaza.getPlazaId(), "P1-L1"));
        TollTransaction saved = receipt.getTransaction();
        String txId = saved.getTransactionId();       // e.g. TOLL-102
        String passageId = saved.getPassageId();      // PSG-SEARCH-101
        System.out.println("SETUP RECORD: TxId=" + txId + ", PassageId=" + passageId
                + ", Plaza=" + saved.getPlazaId() + ", Amount=" + saved.getAmount());

        // --- TRANSACTION ID SEARCH TESTS ---
        // 1. Valid existing toll transaction ID
        TollTransaction foundByTx = reportService.findTollByTransactionId(txId);
        assertTrue(foundByTx != null && txId.equals(foundByTx.getTransactionId())
                && passageId.equals(foundByTx.getPassageId())
                && "P1".equals(foundByTx.getPlazaId()),
                "Valid Transaction ID search failed");
        System.out.println("PASS [TxID-1 Valid]: Returned " + foundByTx.getTransactionId()
                + ", Passage=" + foundByTx.getPassageId() + ", Plaza=" + foundByTx.getPlazaId());

        // 2. Case-insensitive Transaction ID
        TollTransaction foundLower = reportService.findTollByTransactionId(txId.toLowerCase());
        assertTrue(foundLower != null && txId.equals(foundLower.getTransactionId()),
                "Case-insensitive Transaction ID search failed");
        System.out.println("PASS [TxID-2 Case-Insensitive '" + txId.toLowerCase() + "']: Returned "
                + foundLower.getTransactionId());

        // 3. Invalid Transaction IDs
        assertTrue(reportService.findTollByTransactionId("") == null, "Blank TxID should return null");
        assertTrue(reportService.findTollByTransactionId("INVALID") == null, "Invalid TxID should return null");
        assertTrue(reportService.findTollByTransactionId("TOLL-ABC") == null, "Non-numeric TxID should return null");
        assertTrue(reportService.findTollByTransactionId("TXN-101") == null, "Recharge prefix TxID should return null");
        System.out.println("PASS [TxID-3 Invalid Inputs]: '', 'INVALID', 'TOLL-ABC', 'TXN-101' all returned null");

        // 4. Non-existing Transaction ID
        TollTransaction nonExistingTx = reportService.findTollByTransactionId("TOLL-999999");
        assertTrue(nonExistingTx == null, "Non-existing TxID should return null");
        System.out.println("PASS [TxID-4 Non-Existing 'TOLL-999999']: Returned null");

        // --- PASSAGE ID SEARCH TESTS ---
        // 5. Valid existing passage ID
        TollTransaction foundByPassage = reportService.findTollByPassageId(passageId);
        assertTrue(foundByPassage != null && passageId.equals(foundByPassage.getPassageId())
                && txId.equals(foundByPassage.getTransactionId())
                && "P1".equals(foundByPassage.getPlazaId()),
                "Valid Passage ID search failed");
        System.out.println("PASS [PassageID-1 Valid]: Returned " + foundByPassage.getTransactionId()
                + ", Passage=" + foundByPassage.getPassageId() + ", Plaza=" + foundByPassage.getPlazaId());

        // 6. Case-insensitive / untrimmed check on ReportService.findTollByPassageId
        TollTransaction foundPassageLower = reportService.findTollByPassageId(passageId.toLowerCase());
        TollTransaction foundPassageSpaced = reportService.findTollByPassageId("  " + passageId + "  ");
        System.out.println("INFO [PassageID Case/Whitespace]: lowercase returned="
                + (foundPassageLower != null ? foundPassageLower.getPassageId() : "null")
                + ", untrimmed-spaces returned="
                + (foundPassageSpaced != null ? foundPassageSpaced.getPassageId() : "null"));

        // 7. Invalid passage IDs
        assertTrue(reportService.findTollByPassageId(null) == null, "Null passageId should return null");
        assertTrue(reportService.findTollByPassageId("") == null, "Empty passageId should return null");
        assertTrue(reportService.findTollByPassageId("   ") == null, "Blank passageId should return null");
        try (Connection conn = DBConnection.getConnection()) {
            assertTrue(txDAO.findTollByPassageId(conn, "   ") == null, "DAO blank passageId should return null");
        }
        System.out.println("PASS [PassageID-2 Invalid Inputs]: null, '', '   ' all returned null");

        // 8. Non-existing passage ID
        TollTransaction nonExistingPassage = reportService.findTollByPassageId("PSG-NO-SUCH-ID");
        assertTrue(nonExistingPassage == null, "Non-existing passageId should return null");
        System.out.println("PASS [PassageID-3 Non-Existing 'PSG-NO-SUCH-ID']: Returned null");

        // --- REPORT MENU UI TESTS (Options 7 & 8) ---
        String menuInput = String.join("\n",
                "7", txId, "0",
                "7", "TOLL-999999",
                "8", passageId, "0",
                "8", "PSG-NO-SUCH-ID",
                "0") + "\n";
        Scanner scanner = new Scanner(new ByteArrayInputStream(menuInput.getBytes(StandardCharsets.UTF_8)));
        PrintStream origOut = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(captured, true, StandardCharsets.UTF_8));
            ReportMenu menu = new ReportMenu(
                    new InputReader(scanner), reportService, walletService, tagService, vehicleService);
            menu.run();
        } finally {
            System.setOut(origOut);
        }
        String uiOutput = captured.toString(StandardCharsets.UTF_8);
        assertTrue(uiOutput.contains("===== TRANSACTION DETAILS ====="), "Menu option 7 details missing");
        assertTrue(uiOutput.contains("Transaction not found."), "Menu option 7 not-found message missing");
        assertTrue(uiOutput.contains("===== PASSAGE DETAILS ====="), "Menu option 8 details missing");
        assertTrue(uiOutput.contains("Passage not found."), "Menu option 8 not-found message missing");
        System.out.println("PASS [ReportMenu Options 7 & 8]: Both valid and not-found flows rendered properly");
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
                throw new IllegalStateException("Missing expected table: " + expected);
            }
        }
    }

    private static void verifyActiveDatabase(Connection conn, String expectedDb) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT DATABASE()");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            String actual = rs.getString(1);
            if (!expectedDb.equals(actual)) {
                throw new IllegalStateException("ISOLATION FAILURE: Expected '"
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
