package util;

/**
 * Thread-safe centralized ID generator for TagNex domain entities.
 */
public final class IdGenerator {

    private static int ownerCounter = 1;
    private static int walletCounter = 101;
    private static int tagCounter = 101;

    private IdGenerator() {
        // Prevent instantiation
    }

    public static synchronized String nextOwnerId() {
        return "OWN-" + (ownerCounter++);
    }

    public static synchronized String nextWalletId() {
        return "WAL-" + (walletCounter++);
    }

    public static synchronized String nextTagId() {
        return "TAG-" + (tagCounter++);
    }

    public static synchronized String next(String prefix) {
        if (prefix == null) {
            return "ID-" + System.currentTimeMillis();
        }
        return switch (prefix.trim().toUpperCase()) {
            case "OWN" -> nextOwnerId();
            case "WAL" -> nextWalletId();
            case "TAG" -> nextTagId();
            default -> prefix.trim().toUpperCase() + "-" + System.currentTimeMillis();
        };
    }
}
