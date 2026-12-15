package model;

public enum Role {
    ADMIN, OPERATOR;

    public boolean canOpen(String choice) {
        return switch (choice) {
            case "1", "2", "4" -> true;
            case "3", "5", "6", "8" -> this == ADMIN;
            default -> false;
        };
    }

    public boolean canUseRegistration(String choice) {
        return switch (choice) {
            case "1", "2", "5" -> true;
            case "3", "4" -> this == ADMIN;
            default -> false;
        };
    }

    public boolean canUseWallet(String choice) {
        return switch (choice) {
            case "1", "2", "4", "7", "8" -> true;
            case "3", "5", "6", "9" -> this == ADMIN;
            default -> false;
        };
    }

    // 4.1 & 4.2 for both roles; 4.3 Receipt Shortcut for OPERATOR; 4.4 & 4.5 ADMIN config/detail.
    public boolean canUseToll(int choice) {
        if (choice == 1 || choice == 2) {
            return true;
        }
        if (choice == 3) {
            return this == OPERATOR;
        }
        return this == ADMIN && (choice == 4 || choice == 5);
    }
}
