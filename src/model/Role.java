package model;

public enum Role {
    ADMIN, OPERATOR;

    public boolean canOpen(String choice) {
        return switch (choice) {
            case "1", "2", "4" -> true;
            case "3", "5", "6" -> this == ADMIN;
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

    // Options 2 and 3 still show the original plaza configuration.
    public boolean canUseToll(int choice) {
        return choice == 1 || (this == ADMIN && (choice == 2 || choice == 3));
    }
}
