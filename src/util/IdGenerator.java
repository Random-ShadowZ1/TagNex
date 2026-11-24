package util;

/**
 * Thread-safe centralized ID generator
 * for TagNex domain entities.
 *
 * Counters start from their initial values
 * every time a fresh Java application
 * process starts.
 */
public final class IdGenerator {

    private static int ownerCounter = 1;

    private static int walletCounter = 101;

    private static int tagCounter = 101;

    private static int passageCounter = 101;

    private static int plazaCounter = 1;

    private IdGenerator() {
        // Prevent instantiation.
    }

    public static synchronized String
    nextOwnerId() {

        return "OWN-"
                + (ownerCounter++);
    }

    public static synchronized String
    nextWalletId() {

        return "WAL-"
                + (walletCounter++);
    }

    public static synchronized String
    nextTagId() {

        return "TAG-"
                + (tagCounter++);
    }

    public static synchronized String
    nextPassageId() {

        return "PASS-"
                + (passageCounter++);
    }

    public static synchronized String
    nextPlazaId() {

        return "P"
                + (plazaCounter++);
    }

    public static synchronized String
    next(String prefix) {

        if (prefix == null) {

            return "ID-"
                    + System.currentTimeMillis();
        }

        return switch (
                prefix.trim()
                        .toUpperCase()
        ) {

            case "OWN" ->
                    nextOwnerId();

            case "WAL" ->
                    nextWalletId();

            case "TAG" ->
                    nextTagId();

            case "PASS" ->
                    nextPassageId();

            case "P" ->
                    nextPlazaId();

            default ->
                    prefix.trim()
                            .toUpperCase()
                            + "-"
                            + System.currentTimeMillis();
        };
    }
}