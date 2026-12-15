package util;

import java.util.Locale;
import java.util.UUID;

public final class IdGenerator {
    private IdGenerator() {
    }

    public static String nextPassageId() {
        return UUID.randomUUID().toString().toUpperCase(Locale.ROOT);
    }
}
