package util;

import java.util.Locale;
import java.util.UUID;

public final class IdGenerator {
    // Only the Phase 1 plaza menu still needs a local counter.
    private static int plazaCounter = 1;

    private IdGenerator() {
    }

    public static String nextPassageId() {
        return UUID.randomUUID().toString().toUpperCase(Locale.ROOT);
    }

    public static synchronized String nextPlazaId() {
        return "P" + plazaCounter++;
    }
}
